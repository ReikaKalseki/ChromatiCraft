/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Items.Tools.Powered;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.API.Interfaces.EnchantableItem;
import Reika.ChromatiCraft.Auxiliary.ChromaAux;
import Reika.ChromatiCraft.Base.ItemProgressGatedTool;
import Reika.ChromatiCraft.Entity.EntityCapitalStrikePulse;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.Magic.ToolChargingSystem;
import Reika.ChromatiCraft.Magic.Interfaces.ChargingPoint;
import Reika.ChromatiCraft.Magic.Interfaces.PoweredItem;
import Reika.ChromatiCraft.Registry.ChromaItems;
import Reika.ChromatiCraft.Registry.ChromaSounds;
import Reika.ChromatiCraft.Registry.CrystalElement;
import Reika.DragonAPI.ModList;
import Reika.DragonAPI.Exception.RegistrationException;
import Reika.DragonAPI.Instantiable.Data.Immutable.DecimalPosition;
import Reika.DragonAPI.Libraries.ReikaEnchantmentHelper;
import Reika.DragonAPI.Libraries.ReikaEntityHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.MathSci.ReikaVectorHelper;
import Reika.DragonAPI.Libraries.World.ReikaWorldHelper;
import Reika.VoidMonster.API.MonsterAPI;
import Reika.VoidMonster.API.VoidMonsterMob;

import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;


public class ItemCapitalStrike extends ItemProgressGatedTool implements PoweredItem, EnchantableItem {

	private static final int BASE_CHARGE_TIME = 180;
	public static final int MAX_ENERGY = 30000;
	public static final int CORRUPTION_BASE = 120;

	public static final int[] DAMAGE = new int[] {150, 250, 400, 1000, 5000, 720000};
	public static final float[] COST_SCALES = new float[] {1, 0.9F, 0.75F, 0.5F, 0.25F, 0.1F};
	public static final float[] TIME_SCALES = new float[] {1, 0.95F, 0.9F, 0.8F, 0.667F, 0.5F};
	public static final int DAMAGE_FALLOFF_START = 60;

	private static final EnumMap<CrystalElement, EnchantmentEffect> effects = new EnumMap(CrystalElement.class);
	private static final HashMap<Enchantment, EnchantmentEffect> effectsByEnchant = new HashMap();

	private static final ElementTagCompound baseFireCost = new ElementTagCompound().setTag(CrystalElement.PINK, 6000).setTag(CrystalElement.YELLOW, 3000).setTag(CrystalElement.LIME, 1000);

	private static final EnchantmentEffect DAMAGEBOOST = new EnchantmentEffect(CrystalElement.PURPLE, Enchantment.power, 6000, "Substantially increases damage");
	private static final EnchantmentEffect EFFICIENCY = new EnchantmentEffect(CrystalElement.BLACK, Enchantment.unbreaking, 1000, "Reduces energy consumption");
	private static final EnchantmentEffect HITSCAN = new EnchantmentEffect(CrystalElement.LIGHTGRAY, Enchantment.infinity, 15000, "Makes effect instantaneous and infinite range");
	private static final EnchantmentEffect SPEED = new EnchantmentEffect(CrystalElement.LIGHTBLUE, Enchantment.efficiency, 3000, "Increases charging speed");

	public static class EnchantmentEffect {

		public final CrystalElement color;
		public final Enchantment enchantment;
		public final String description;
		public final int costPerLevel;

		private EnchantmentEffect(CrystalElement e, Enchantment en, int cost, String desc) {
			color = e;
			enchantment = en;
			costPerLevel = cost;
			description = desc;
			if (en.getMaxLevel()*costPerLevel > MAX_ENERGY)
				throw new RegistrationException(ChromatiCraft.instance, "Capital Strike enchant effect '"+e+"' cost too expensive to fit max level: "+en.getMaxLevel()+"*"+costPerLevel+" > "+MAX_ENERGY);

			effects.put(e, this);
			effectsByEnchant.put(en, this);
		}

		public int[] getLevel(ItemStack is) {
			int ench = ReikaEnchantmentHelper.getEnchantmentLevel(enchantment, is);
			int energy = ToolChargingSystem.instance.getCharge(color, is);
			return new int[] {ench, Math.min(ench, energy/this.getActualCost(is))};
		}

		private int getActualCost(ItemStack is) {
			int c = costPerLevel;
			if (this != EFFICIENCY) //prevent stackoverflow
				c *= getCostScalar(is);
			return c;
		}

		public void consumeEnergy(ItemStack is, int lvl, float f, EntityPlayer ep) {
			ToolChargingSystem.instance.removeCharge(is, color, (int)(lvl*costPerLevel*f), ep);
		}

		public String getEnchantName() {
			return StatCollector.translateToLocal(enchantment.getName());
		}

	}

	public static Map<CrystalElement, EnchantmentEffect> getEnchantmentEffects() {
		return Collections.unmodifiableMap(effects);
	}

	public static String getEffectsAsString() {
		StringBuilder sb = new StringBuilder();
		for (EnchantmentEffect e : effects.values()) {
			sb.append(e.getEnchantName());
			sb.append(": ");
			sb.append(e.description);
			sb.append(", but adds ");
			sb.append(e.color.displayName);
			sb.append(" requirement\n");
		}
		return sb.toString();
	}

	private static int useTick;
	private static int useTickUnbounded;
	private static long lastUsageTime;
	private static int lastChargeStopLevel;

	public ItemCapitalStrike(int index) {
		super(index, UseResult.PUNISHSEVERE);
	}

	public static int getChargeTime(ItemStack is) {
		return (int)(BASE_CHARGE_TIME*(1F-0.1F*TIME_SCALES[Math.min(TIME_SCALES.length-1, SPEED.getLevel(is)[1])]));
	}

	public static ElementTagCompound getFireCost(boolean includeEnchants) {
		ElementTagCompound ret = baseFireCost.copy();
		if (includeEnchants) {
			for (EnchantmentEffect e : effects.values()) {
				ret.setTag(e.color, e.costPerLevel*e.enchantment.getMaxLevel());
			}
		}
		return ret;
	}

	public static float getCostScalar(ItemStack is) {
		int effLevel = EFFICIENCY.getLevel(is)[1];
		return COST_SCALES[Math.min(COST_SCALES.length-1, effLevel)];
	}

	public static float getCorruptionLevel(ItemStack is) {
		if (is.stackTagCompound == null)
			return 0;
		return Math.min(1, is.stackTagCompound.getInteger("corruption")/(float)CORRUPTION_BASE);
	}

	public static boolean isEntityAttackable(EntityLivingBase e) {
		return e.getMaxHealth() >= 100;
	}

	public static int dealDamage(EntityLivingBase target, ItemStack is, int charge, EntityPlayer ep) {
		int lvl = DAMAGEBOOST.getLevel(is)[1];
		float dmg = (float)(DAMAGE[Math.min(DAMAGE.length-1, lvl)]*Math.pow(charge/(float)getChargeTime(is), 3));
		if (lvl >= 5 || dmg >= target.getHealth()) {
			ChromaAux.doPylonAttack(null, target, dmg, ep);
		}
		else {
			if (target instanceof EntityDragon) {
				EntityDragon ed = (EntityDragon)target;
				ed.attackEntityFromPart(ed.dragonPartHead, DamageSource.causePlayerDamage(ep), dmg);
			}
			else {
				target.attackEntityFrom(DamageSource.causePlayerDamage(ep), dmg);
			}
		}
		if (ModList.VOIDMONSTER.isLoaded() && target instanceof VoidMonsterMob)
			is.stackTagCompound.setInteger("corruption", CORRUPTION_BASE);
		return lvl;
	}

	@SideOnly(Side.CLIENT)
	private static void doFireParticles(EntityPlayer ep, int power, boolean hitscan) {
		if (hitscan) {
			for (float i = 1; i <= 256; i += 0.5) {
				DecimalPosition looks = ReikaVectorHelper.getPlayerLookCoords(ep, i);
				EntityCapitalStrikePulse.createParticle(ep.worldObj, looks.xCoord, looks.yCoord, looks.zCoord);
			}
		}
	}

	private boolean fire(ItemStack is, EntityPlayer ep, int power) {
		int actualPower = (int)((power+1)*(1-getCorruptionLevel(is)));
		boolean hitscan = HITSCAN.getLevel(is)[1] > 0;
		Vec3 look = ep.getLookVec();
		if (!ep.worldObj.isRemote) {
			if (hitscan) {
				for (float i = 1; i <= 256; i += 0.5) {
					DecimalPosition looks = ReikaVectorHelper.getPlayerLookCoords(ep, i);
					AxisAlignedBB fov = looks.getAABB(0.5);
					List<EntityLivingBase> li = ep.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, fov);
					for (EntityLivingBase e : li) {
						if (!ep.equals(e)) {
							if (isEntityAttackable(e) && ReikaWorldHelper.lineOfSight(ep.worldObj, ep, e))
								dealDamage(e, is, actualPower, ep);
							i = 999;
							break;
						}
					}
				}
			}
			else {
				EntityCapitalStrikePulse e = new EntityCapitalStrikePulse(is, ep, actualPower);
				Vec3 vec = ep.getLookVec();
				e.setSpawnPosition(ep.posX+vec.xCoord, ep.posY+vec.yCoord+1.5, ep.posZ+vec.zCoord);
				ep.worldObj.spawnEntityInWorld(e);
			}
		}

		ChromaSounds.KILLAURA.playSound(ep, 1, 0.4F+0.6F*power/this.getChargeTime(is));
		if (ep.worldObj.isRemote) {
			doFireParticles(ep, power, hitscan);
		}
		else {
			if (!ep.capabilities.isCreativeMode) {
				float f = getCostScalar(is);
				for (CrystalElement e : baseFireCost.elementSet())
					ToolChargingSystem.instance.removeCharge(is, e, (int)(baseFireCost.getValue(e)*f), ep);
				for (EnchantmentEffect e : effects.values())
					e.consumeEnergy(is, e.getLevel(is)[1], f, ep);
			}
		}
		return false;
	}

	@Override
	public void onPlayerStoppedUsing(ItemStack is, World world, EntityPlayer ep, int count) {
		count = MathHelper.clamp_int(this.getMaxItemUseDuration(is)-count, 0, this.getChargeTime(is));
		//ReikaChatHelper.write(power+"  ->  "+charge);
		if (count > 10) {
			if (getCorruptionLevel(is) < 0.8)
				this.fire(is, ep, count);
			else
				ChromaSounds.POWERDOWN.playSound(ep);
		}
		if (world.isRemote) {
			lastChargeStopLevel = count;
			useTick = 0;
			useTickUnbounded = 0;
		}
		ep.setItemInUse(null, 0);
	}

	@Override
	public ItemStack onEaten(ItemStack is, World world, EntityPlayer ep) {
		return is;
	}

	@Override
	public int getMaxItemUseDuration(ItemStack is) {
		return 72000;//CHARGE_TIME;
	}

	@Override
	public EnumAction getItemUseAction(ItemStack is) {
		return EnumAction.none;
	}

	@Override
	public ItemStack onItemRightClick(ItemStack is, World world, EntityPlayer ep) {
		if (!this.handleUseAllowance(ep)) {
			boolean flag = is.stackTagCompound != null && !is.stackTagCompound.getBoolean("corrupted");
			if (flag && !ep.capabilities.isCreativeMode) {
				for (CrystalElement e : baseFireCost.elementSet()) {
					if (ToolChargingSystem.instance.getCharge(e, is) < baseFireCost.getValue(e)) {
						flag = false;
						break;
					}
				}
			}
			if (flag)
				ep.setItemInUse(is, this.getMaxItemUseDuration(is));
			else
				ChromaSounds.ERROR.playSound(ep);
		}
		return is;
	}

	@Override
	public void onUsingTick(ItemStack is, EntityPlayer ep, int count) {
		//ReikaJavaLibrary.pConsole(count);
		count = this.getMaxItemUseDuration(is)-count;
		if (ep.worldObj.isRemote)
			useTickUnbounded = count;
		int chargeTime = getChargeTime(is);
		count = MathHelper.clamp_int(count, 0, chargeTime);
		if (ep.worldObj.isRemote)
			lastUsageTime = ep.worldObj.getTotalWorldTime();
		if (ep.worldObj.isRemote) {
			this.doChargingParticles(ep, count);
			useTick = count;
		}
		ChromaSounds.KILLAURA_CHARGE.playSound(ep, 0.25F+2F*count/chargeTime, MathHelper.clamp_float(0.5F, 2F*count/chargeTime, 2F));
		if (ModList.VOIDMONSTER.isLoaded() && is.stackTagCompound != null && ep.worldObj.getTotalWorldTime()-is.stackTagCompound.getLong("voidmonsterTime") <= 1) {
			float f = count/(float)chargeTime;
			int put = Math.min((int)(is.stackTagCompound.getInteger("corruption")+1*(1+4*f)), CORRUPTION_BASE);
			if (!ep.worldObj.isRemote) {
				is.stackTagCompound.setInteger("corruption", put);
				if (put >= CORRUPTION_BASE)
					is.stackTagCompound.setBoolean("corrupted", true);
			}
			if (put >= CORRUPTION_BASE)
				ep.stopUsingItem();
		}
		/*
		if (count >= CHARGE_TIME-1) {
			useTick = 0;
			this.fire(ep, count);
			ep.setItemInUse(null, 0);
		}
		 */
	}

	@Override
	public void onUpdate(ItemStack is, World world, Entity e, int slot, boolean held) {
		if (held && !world.isRemote && ModList.VOIDMONSTER.isLoaded() && e instanceof EntityPlayer) {
			EntityLiving ev = MonsterAPI.getNearestMonster(world, e.posX, e.posY, e.posZ);
			if (ev != null && (ReikaEntityHelper.isLookingAt((EntityPlayer)e, ev) || ReikaMathLibrary.py3d(ev.posX-e.posX, ev.posY-e.posY, ev.posZ-e.posZ) < 32)) {
				if (is.stackTagCompound == null)
					is.stackTagCompound = new NBTTagCompound();
				is.stackTagCompound.setLong("voidmonsterTime", world.getTotalWorldTime());
			}
			else if (is.stackTagCompound != null) {
				is.stackTagCompound.setLong("voidmonsterTime", -1);
				if (world.getTotalWorldTime()%2 == 0) {
					int put = Math.max(0, is.stackTagCompound.getInteger("corruption")-1);
					is.stackTagCompound.setInteger("corruption", put);
					if (put == 0)
						is.stackTagCompound.setBoolean("corrupted", false);
				}
			}
		}
	}

	@Override
	public final void getSubItems(Item i, CreativeTabs c, List li) {
		li.add(ChromaItems.getEntryByID(i).getStackOf());
		ItemStack is = ToolChargingSystem.instance.getFullyChargedItem(this);
		li.add(is.copy());
		for (EnchantmentEffect eff : effects.values()) {
			ReikaEnchantmentHelper.applyEnchantment(is, eff.enchantment, eff.enchantment.getMaxLevel());
			ToolChargingSystem.instance.addCharge(is, eff.color, this.getMaxCharge());
		}
		li.add(is.copy());
	}

	@Override
	public void addInformation(ItemStack is, EntityPlayer ep, List li, boolean vb) {
		super.addInformation(is, ep, li, vb);
		ElementTagCompound has = new ElementTagCompound();
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[i];
			if (this.acceptsColor(is, e)) {
				int amt = ToolChargingSystem.instance.getCharge(e, is);
				li.add(String.format("%s%s: %.2f%s", e.getChatColorString(true), e.displayName, 100F*amt/this.getMaxCharge(), "%"));
				has.setTag(e, amt);
			}
		}
		li.add(String.format("Has enough charge for %d shots", (int)(has.divide(baseFireCost)/getCostScalar(is))));
		ArrayList<String> li2 = new ArrayList();
		for (EnchantmentEffect eff : effects.values()) {
			int[] lvl = eff.getLevel(is);
			if (lvl[0] > 0) {
				if (lvl[1] > 0) {
					li2.add(String.format("  %s%s: (%d shots of charge)", eff.color.getChatColorString(true), eff.enchantment.getTranslatedName(lvl[1]), has.getValue(eff.color)/(lvl[1]*eff.getActualCost(is))));
				}
				else {
					li2.add(String.format("  %s%s: (insufficient charge)", eff.color.getChatColorString(true), eff.enchantment.getTranslatedName(lvl[0])));
				}
			}
		}
		if (!li2.isEmpty()) {
			li.add("Effects:");
			li.addAll(li2);
		}
		li.add("--------");
	}

	@SideOnly(Side.CLIENT)
	public static int getUseTick() {
		return useTick;
	}

	@SideOnly(Side.CLIENT)
	public static int getUnboundedUseTick() {
		return useTickUnbounded;
	}

	@SideOnly(Side.CLIENT)
	public static int getTicksSinceLastUsed() {
		return (int)Math.max(0, Minecraft.getMinecraft().theWorld.getTotalWorldTime()-lastUsageTime);
	}

	@SideOnly(Side.CLIENT)
	public static int getChargeLevelAtLastStop() {
		return lastChargeStopLevel;
	}

	@SideOnly(Side.CLIENT)
	private void doChargingParticles(EntityPlayer ep, int power) {
		/*
		double f = Math.pow(0.125F+2F*power/CHARGE_TIME, 2);
		int n = (int)f;
		if (ReikaRandomHelper.doWithChance(f-n))
			n++;
		Vec3 vec = ep.getLookVec();


		for (int i = 0; i < n; i++) {
			float sc = (float)ReikaRandomHelper.getRandomBetween(0.5D, 1D);
			ChromaIcons ico = ChromaIcons.FLARE;
			switch(itemRand.nextInt(3)) {
				case 0:
					ico = ChromaIcons.CENTER;
					break;
				case 1:
					ico = ChromaIcons.NODE2;
					break;
			}
			/*
			EntityFloatingSeedsFX fx = (EntityFloatingSeedsFX)new EntityCCFloatingSeedsFX(ep.worldObj, pfx, pfy, pfz, phi, theta, ico).setColor(0xffffff).setNoSlowdown().setScale(s);
			fx.particleVelocity *= 2*ReikaRandomHelper.getRandomPlusMinus(4D, 1.5D);
			fx.freedom *= ReikaRandomHelper.getRandomPlusMinus(1.5D, 0.5D);
			fx.angleVelocity *= ReikaRandomHelper.getRandomPlusMinus(1D, 0.75D);
		 *//*
			int l = ReikaRandomHelper.getRandomBetween(5, 15);
			EntityBlurFX fx = new EntityCCBlurFX(ep.worldObj, pfx, pfy, pfz).setColor(0xffffff).setNoSlowdown().setScale(sc).setLife(l);
			Minecraft.getMinecraft().effectRenderer.addEffect(fx);
		}*/
	}

	@Override
	public int getItemEnchantability(ItemStack is) {
		return Items.stone_pickaxe.getItemEnchantability(is);
	}

	@Override
	public boolean onRender(RenderItem ri, ItemStack is, ItemRenderType type) {
		return false;
	}

	@Override
	public boolean doPreGLTransforms(ItemStack is, ItemRenderType type) {
		return false;
	}

	@Override
	public String getNotes(int subpage) {
		return "";
	}

	@Override
	public int getMaxSubpage() {
		return 1;
	}

	@Override
	public boolean replaceOriginalBookEntry() {
		return false;
	}

	@Override
	public CrystalElement getColor(ItemStack is) {
		return null;
	}

	@Override
	public int getMaxCharge() {
		return MAX_ENERGY;
	}

	@Override
	public int getChargeStates() {
		return 0;
	}

	@Override
	public int getChargeConsumptionRate(EntityPlayer e, World world, ItemStack is) {
		return 0; //no tick cost
	}

	@Override
	public int getChargeRate(ItemStack is, int base) {
		return base;
	}

	@Override
	public boolean hasChargeStates() {
		return false;
	}

	@Override
	public int getChargeState(float frac) {
		return 0;
	}

	@Override
	public float getPlayerChargeCoefficient(EntityPlayer ep, ChargingPoint te, ItemStack is) {
		return 0.1F;
	}

	@Override
	public void doChargeFX(EntityItem ei, CrystalElement e, int charge) {
		// TODO Auto-generated method stub

	}

	@Override
	public boolean isMultiColor() {
		return true;
	}

	@Override
	public boolean acceptsColor(ItemStack in, CrystalElement e) {
		if (baseFireCost.contains(e))
			return true;
		EnchantmentEffect ee = effects.get(e);
		return ee != null && ee.getLevel(in)[0] > 0;
	}

	@Override
	public EnumEnchantmentType getEnchantingCategory() {
		return EnumEnchantmentType.all;
	}

	@Override
	public Result getEnchantValidity(Enchantment e, ItemStack is) {
		return effectsByEnchant.containsKey(e) ? Result.ALLOW : Result.DENY;
	}

}
