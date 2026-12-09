/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Items.Tools;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import Reika.ChromatiCraft.Base.ItemProgressGatedTool;
import Reika.ChromatiCraft.Registry.ChromaEnchants;
import Reika.ChromatiCraft.Registry.ChromaIcons;
import Reika.ChromatiCraft.Registry.ChromaSounds;
import Reika.ChromatiCraft.Render.Particle.EntityCCFloatingSeedsFX;
import Reika.DragonAPI.Instantiable.Effects.EntityFloatingSeedsFX;
import Reika.DragonAPI.Libraries.ReikaAABBHelper;
import Reika.DragonAPI.Libraries.ReikaEnchantmentHelper;
import Reika.DragonAPI.Libraries.ReikaEntityHelper;
import Reika.DragonAPI.Libraries.Java.ReikaRandomHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.MathSci.ReikaPhysicsHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;


public class ItemKillAuraGun extends ItemProgressGatedTool {

	public static final int BASE_DAMAGE = 12;
	public static final int MAX_DAMAGE = 18;
	public static final int RANGE = 12;

	public static final float RANGE_FALLOFF = BASE_DAMAGE/2F/RANGE;
	public static final float ANGLE_FALLOFF = BASE_DAMAGE*0.875F/180F;

	public ItemKillAuraGun(int index) {
		super(index, UseResult.PUNISH);
	}

	private static boolean fire(ItemStack is, EntityPlayer ep) {
		AxisAlignedBB box = ReikaAABBHelper.getEntityCenteredAABB(ep, RANGE);
		List<EntityLivingBase> li = ep.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
		for (Entity e : li) {
			if (e != ep) {
				float dmg = getWallAttackDamage(is, ep, e);
				if (dmg > 0) {
					e.attackEntityFrom(new ReikaEntityHelper.WrappedDamageSource(DamageSource.magic, ep), dmg);
				}
			}
		}
		ChromaSounds.MONUMENTRAY.playSound(ep, 1, 1);
		if (ep.worldObj.isRemote) {
			doFireParticles(ep);
		}
		return false;
	}

	private static float getFalloffFactor(ItemStack is) {
		return 1-ReikaEnchantmentHelper.getEnchantmentLevel(ChromaEnchants.WEAPONAOE.getEnchantment(), is)/10F;
	}

	private static float getRawDamage(ItemStack is) {
		float f = (MAX_DAMAGE-BASE_DAMAGE)/10F;
		return BASE_DAMAGE+ReikaEnchantmentHelper.getEnchantmentLevel(Enchantment.power, is)*f;
	}

	@SideOnly(Side.CLIENT)
	private static void doFireParticles(EntityPlayer ep) {
		int n = (128+itemRand.nextInt(128));
		Vec3 vec = ep.getLookVec();
		double r = 0.5;
		double lx = ep.posX+(vec.xCoord)*r;
		double ly = ep.posY+(vec.yCoord)*r;
		double lz = ep.posZ+(vec.zCoord)*r;
		for (int i = 0; i < n; i++) {
			double phi = itemRand.nextDouble()*360;
			double theta = itemRand.nextDouble()*360;
			boolean flag = false;
			int d = itemRand.nextInt(4);
			if (d > 0) {
				double b = d%2 == 0 ? 10 : 5;
				phi = ReikaRandomHelper.getRandomPlusMinus(90+ep.rotationYawHead, b);
				theta = ReikaRandomHelper.getRandomPlusMinus(-ep.rotationPitch, b);
				flag = true;
			}
			float s = (float)ReikaRandomHelper.getRandomPlusMinus(2D, 1D);
			if (!flag)
				s *= 2;
			ChromaIcons ico = ChromaIcons.FLARE;
			switch(itemRand.nextInt(3)) {
				case 0:
					ico = ChromaIcons.CENTER;
					break;
				case 1:
					ico = ChromaIcons.NODE2;
					break;
			}
			EntityFloatingSeedsFX fx = (EntityFloatingSeedsFX)new EntityCCFloatingSeedsFX(ep.worldObj, lx, ly, lz, phi, theta, ico).setColor(0xffffff).setNoSlowdown().setScale(s);
			fx.particleVelocity *= 2*ReikaRandomHelper.getRandomPlusMinus(4D, 1.5D);
			fx.freedom *= ReikaRandomHelper.getRandomPlusMinus(1.5D, 0.5D);
			fx.angleVelocity *= ReikaRandomHelper.getRandomPlusMinus(1D, 0.75D);
			Minecraft.getMinecraft().effectRenderer.addEffect(fx);
		}
	}

	private static float getWallAttackDamage(ItemStack is, EntityPlayer ep, Entity e) {
		double d = e.getDistanceToEntity(ep);
		if (d <= RANGE) {
			double[] angs = ReikaPhysicsHelper.cartesianToPolar(e.posX-ep.posX, e.posY-ep.posY, e.posZ-ep.posZ);
			angs[1] = angs[1]-90-ep.rotationPitch;
			angs[2] = 180-angs[2]-ep.rotationYawHead;
			angs[1] = Math.abs(MathHelper.wrapAngleTo180_double(angs[1]));
			angs[2] = Math.abs(MathHelper.wrapAngleTo180_double(angs[2]));
			//ReikaJavaLibrary.pConsole(ep.rotationYawHead+":"+ep.rotationPitch+":"+Arrays.toString(angs), Side.SERVER);
			double da = ReikaMathLibrary.py3d(angs[2], 0, angs[1]);
			//ReikaJavaLibrary.pConsole(power+":"+((CHARGE_TIME-power)*CHARGE_FALLOFF));
			float f = getFalloffFactor(is);
			double dmg = getRawDamage(is)-RANGE_FALLOFF*f*Math.max(0, (d-2))-ANGLE_FALLOFF*f*da;
			return (float)Math.max(1F, dmg);
		}
		else {
			return 0;
		}
	}

	@Override
	public ItemStack onItemRightClick(ItemStack is, World world, EntityPlayer ep) {
		if (!world.isRemote) {
			if (this.handleUseAllowance(ep))
				return is;
			this.fire(is, ep);
		}
		return is;
	}

	@Override
	public int getItemEnchantability(ItemStack is) {
		return Items.stone_pickaxe.getItemEnchantability(is);
	}

}
