/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Entity;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import Reika.ChromatiCraft.Items.Tools.Powered.ItemCapitalStrike;
import Reika.ChromatiCraft.Registry.ChromaIcons;
import Reika.ChromatiCraft.Render.Entity.RenderCapitalStrikePulse;
import Reika.ChromatiCraft.Render.Particle.EntityCCBlurFX;
import Reika.DragonAPI.Libraries.ReikaAABBHelper;
import Reika.DragonAPI.Libraries.Java.ReikaRandomHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class EntityCapitalStrikePulse extends EntityFireball {

	private EntityPlayer firingPlayer;
	private ItemStack firingTool;
	private int chargeLevel;

	private double spawnX;
	private double spawnY;
	private double spawnZ;

	private float damageFactor = 1;

	public EntityCapitalStrikePulse(ItemStack tool, EntityPlayer ep, int charge) {
		super(ep.worldObj);
		firingTool = tool;
		chargeLevel = charge;
		firingPlayer = ep;

		Vec3 vec = ep.getLookVec();
		double v = 5;
		motionX = v*vec.xCoord;
		motionY = v*vec.yCoord;
		motionZ = v*vec.zCoord;

		accelerationX = 0;
		accelerationY = 0;
		accelerationZ = 0;

		this.setSize(0.25F, 0.25F);
	}

	public EntityCapitalStrikePulse(World world) {
		super(world);
	}

	public void setSpawnPosition(double x, double y, double z) {
		this.setLocationAndAngles(x, y, z, 0, 0);
		spawnX = x;
		spawnY = y;
		spawnZ = z;
	}

	@Override
	protected void entityInit() {
		super.entityInit();
	}

	@Override
	public void onUpdate() {
		double mx = motionX;
		double my = motionY;
		double mz = motionZ;
		super.onUpdate();
		motionX = mx;
		motionY = my;
		motionZ = mz;

		if (worldObj.isRemote) {
			this.travelParticles();
		}
		else {
			double distance = ReikaMathLibrary.py3d(posX-spawnX, posY-spawnY, posZ-spawnZ);
			double dd = distance-ItemCapitalStrike.DAMAGE_FALLOFF_START;
			if (dd > 0)
				damageFactor -= dd*0.0005;
			if ((firingPlayer == null || damageFactor <= 0)) {
				this.destroy();
			}
			else {
				AxisAlignedBB box = ReikaAABBHelper.getEntityCenteredAABB(this, 5);
				List<EntityLivingBase> li = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
				li.removeIf(e -> !ItemCapitalStrike.isEntityAttackable(e));
				if (!li.isEmpty()) {
					int idx = rand.nextInt(li.size());
					EntityLivingBase e = li.get(idx);
					this.doAttack(e);
				}
			}
		}
	}

	@SideOnly(Side.CLIENT)
	private void travelParticles() {
		int n = ReikaRandomHelper.getRandomBetween(16, 32);
		for (int i = 0; i < n; i++) {
			double dv = ReikaRandomHelper.getRandomBetween(0D, 1D);
			createParticle(worldObj, posX+motionX*dv, posY+motionY*dv, posZ+motionZ*dv);
		}
	}

	@SideOnly(Side.CLIENT)
	public static void createParticle(World world, double x, double y, double z) {
		double dr = 0.75;
		double rx = ReikaRandomHelper.getRandomPlusMinus(x, dr);
		double ry = ReikaRandomHelper.getRandomPlusMinus(y, dr);
		double rz = ReikaRandomHelper.getRandomPlusMinus(z, dr);
		EntityCCBlurFX fx = new EntityCCBlurFX(world, rx, ry, rz);
		float s = (float)ReikaRandomHelper.getRandomBetween(6D, 18D);
		int l = ReikaRandomHelper.getRandomBetween(20, 50);
		fx.setIcon(ChromaIcons.FADE_CLOUD).setAlphaFading().setRapidExpand();
		fx.setScale(s).setLife(l).setColor(RenderCapitalStrikePulse.COLOR);
		Minecraft.getMinecraft().effectRenderer.addEffect(fx);
	}

	@Override
	protected void onImpact(MovingObjectPosition mov) {
		if (firingPlayer == null && !worldObj.isRemote) {
			this.destroy();
			return;
		}
		if (!worldObj.isRemote) {
			if (mov != null) {
				if (mov.entityHit instanceof EntityLivingBase && ItemCapitalStrike.isEntityAttackable((EntityLivingBase)mov.entityHit))
					this.doAttack((EntityLivingBase)mov.entityHit);
				else
					this.destroy();
			}
		}
	}

	@Override
	public boolean canRenderOnFire() {
		return false;
	}

	private void doAttack(EntityLivingBase e) {
		ItemCapitalStrike.dealDamage(e, firingTool, (int)(chargeLevel*damageFactor), firingPlayer);
	}

	private void destroy() {
		this.setDead();
	}

}
