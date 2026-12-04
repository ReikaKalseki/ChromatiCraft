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

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.Auxiliary.ChromaAux;
import Reika.ChromatiCraft.Base.ItemProgressGatedTool;
import Reika.ChromatiCraft.Entity.EntityCapitalStrikePulse;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.Magic.ToolChargingSystem;
import Reika.ChromatiCraft.Magic.Interfaces.ChargingPoint;
import Reika.ChromatiCraft.Magic.Interfaces.PoweredItem;
import Reika.ChromatiCraft.Registry.ChromaSounds;
import Reika.ChromatiCraft.Registry.CrystalElement;
import Reika.DragonAPI.Exception.RegistrationException;
import Reika.DragonAPI.Instantiable.Data.Immutable.DecimalPosition;
import Reika.DragonAPI.Libraries.ReikaEnchantmentHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaVectorHelper;
import Reika.DragonAPI.Libraries.World.ReikaWorldHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;


public class ItemCapitalStrike extends ItemProgressGatedTool implements PoweredItem {

	public static final int CHARGE_TIME = 180;
	public static final int MAX_ENERGY = 30000;

	public static final int[] DAMAGE = new int[] {150, 250, 400, 1000, 5000, 720000};
	public static final float[] COST_SCALES = new float[] {1, 0.9F, 0.75F, 0.5F, 0.25F, 0.1F};
	public static final int DAMAGE_FALLOFF_START = 60;

	private static final EnumMap<CrystalElement, EnchantmentEffect> effects = new EnumMap(CrystalElement.class);

	private static final ElementTagCompound baseFireCost = new ElementTagCompound().setTag(CrystalElement.PINK, 6000).setTag(CrystalElement.YELLOW, 3000).setTag(CrystalElement.LIME, 1000);

	private static final EnchantmentEffect DAMAGEBOOST = new EnchantmentEffect(CrystalElement.PURPLE, Enchantment.power, 6000, "Substantially increases damage");
	private static final EnchantmentEffect EFFICIENCY = new EnchantmentEffect(CrystalElement.BLACK, Enchantment.unbreaking, 1000, "Reduces energy consumption");
	private static final EnchantmentEffect HITSCAN = new EnchantmentEffect(CrystalElement.LIGHTBLUE, Enchantment.infinity, 15000, "Makes effect instantaneous and infinite");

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
		}

		public int getLevel(ItemStack is) {
			int ench = ReikaEnchantmentHelper.getEnchantmentLevel(Enchantment.power, is);
			int energy = ToolChargingSystem.instance.getCharge(color, is);
			return Math.min(ench, energy/costPerLevel);
		}

		public void consumeEnergy(ItemStack is, int lvl, float f, EntityPlayer ep) {
			int cost = lvl*costPerLevel;
			ToolChargingSystem.instance.removeCharge(is, color, (int)(cost*f), ep);
		}

	}

	private static void addEffect(CrystalElement e, Enchantment en, int cost, String desc) {
		effects.put(e, new EnchantmentEffect(e, en, cost, desc));
	}

	public static Map<CrystalElement, EnchantmentEffect> getEnchantmentEffects() {
		return Collections.unmodifiableMap(effects);
	}

	public static String getEffectsAsString() {
		StringBuilder sb = new StringBuilder();
		for (EnchantmentEffect e : effects.values()) {
			sb.append(StatCollector.translateToLocal(e.enchantment.getName()));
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

	public ItemCapitalStrike(int index) {
		super(index, UseResult.PUNISH);
	}

	private boolean fire(ItemStack is, EntityPlayer ep, int power) {
		power = power+1;
		int hitscan = HITSCAN.getLevel(is);
		Vec3 look = ep.getLookVec();
		if (hitscan > 0) {
			for (float i = 1; i <= 256; i += 0.5) {
				DecimalPosition looks = ReikaVectorHelper.getPlayerLookCoords(ep, i);
				AxisAlignedBB fov = looks.getAABB(0.5);
				List<EntityLivingBase> li = ep.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, fov);
				for (EntityLivingBase e : li) {
					if (!ep.equals(e)) {
						if (isEntityAttackable(e) && ReikaWorldHelper.lineOfSight(ep.worldObj, ep, e))
							dealDamage(e, is, power);
						i = 999;
						break;
					}
				}
			}
		}
		else {
			EntityCapitalStrikePulse e = new EntityCapitalStrikePulse(is, ep, power);
			Vec3 vec = ep.getLookVec();
			e.setSpawnPosition(ep.posX+vec.xCoord, ep.posY+vec.yCoord+1.5, ep.posZ+vec.zCoord);
			ep.worldObj.spawnEntityInWorld(e);
		}

		ChromaSounds.KILLAURA.playSound(ep, 1, 0.4F+0.6F*power/CHARGE_TIME);
		if (ep.worldObj.isRemote) {
			doFireParticles(ep, power);
		}
		else {
			int effLevel = EFFICIENCY.getLevel(is);
			float f = COST_SCALES[Math.min(COST_SCALES.length, effLevel)];
			for (CrystalElement e : baseFireCost.elementSet())
				ToolChargingSystem.instance.removeCharge(is, e, (int)(baseFireCost.getValue(e)*f), ep);
			for (EnchantmentEffect e : effects.values())
				e.consumeEnergy(is, e.getLevel(is), f, ep);
		}
		return false;
	}

	public static boolean isEntityAttackable(EntityLivingBase e) {
		return e.getMaxHealth() >= 100;
	}

	public static int dealDamage(EntityLivingBase target, ItemStack is, int charge) {
		int lvl = DAMAGEBOOST.getLevel(is);
		float dmg = (float)(DAMAGE[Math.min(DAMAGE.length, lvl)]*Math.pow(charge/(float)CHARGE_TIME, 3));
		if (lvl >= 5) {
			ChromaAux.doPylonAttack(null, target, dmg);
		}
		else {
			target.attackEntityFrom(DamageSource.magic, dmg);
		}
		return lvl;
	}

	@SideOnly(Side.CLIENT)
	private static void doFireParticles(EntityPlayer ep, int power) {

	}

	@Override
	public void onPlayerStoppedUsing(ItemStack is, World world, EntityPlayer ep, int count) {
		count = MathHelper.clamp_int(this.getMaxItemUseDuration(is)-count, 0, CHARGE_TIME);
		//ReikaChatHelper.write(power+"  ->  "+charge);
		if (count > 10)
			this.fire(is, ep, count);
		useTick = 0;
		useTickUnbounded = 0;
		ep.setItemInUse(null, 0);
	}

	@Override
	public ItemStack onEaten(ItemStack is, World world, EntityPlayer ep)
	{
		return is;
	}

	@Override
	public int getMaxItemUseDuration(ItemStack is)
	{
		return 72000;//CHARGE_TIME;
	}

	@Override
	public EnumAction getItemUseAction(ItemStack is)
	{
		return EnumAction.none;
	}

	@Override
	public ItemStack onItemRightClick(ItemStack is, World world, EntityPlayer ep)
	{
		if (!this.handleUseAllowance(ep))
			ep.setItemInUse(is, this.getMaxItemUseDuration(is));
		return is;
	}

	@Override
	public void onUsingTick(ItemStack is, EntityPlayer ep, int count) {
		//ReikaJavaLibrary.pConsole(count);
		count = this.getMaxItemUseDuration(is)-count;
		useTickUnbounded = count;
		count = MathHelper.clamp_int(count, 0, CHARGE_TIME);
		if (ep.worldObj.isRemote) {
			this.doChargingParticles(ep, count);
			useTick = count;
		}
		if (!ep.worldObj.isRemote)
			ChromaSounds.KILLAURA_CHARGE.playSound(ep, 0.25F+2F*count/CHARGE_TIME, MathHelper.clamp_float(0.5F, 2F*count/CHARGE_TIME, 2F));
		/*
		if (count >= CHARGE_TIME-1) {
			useTick = 0;
			this.fire(ep, count);
			ep.setItemInUse(null, 0);
		}
		 */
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
		return 0;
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
		return baseFireCost.contains(e) || effects.containsKey(e);
	}

}
