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

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import Reika.ChromatiCraft.Items.Tools.Powered.ItemCapitalStrike;
import Reika.DragonAPI.Libraries.ReikaAABBHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;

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

		if (!worldObj.isRemote) {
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
				if (!li.isEmpty()) {
					int idx = rand.nextInt(li.size());
					EntityLivingBase e = li.get(idx);
					this.doAttack(e);
				}
			}
		}
	}

	@Override
	protected void onImpact(MovingObjectPosition mov) {
		if (firingPlayer == null && !worldObj.isRemote) {
			this.destroy();
			return;
		}
		if (!worldObj.isRemote) {
			if (mov != null) {
				if (mov.entityHit == firingPlayer)
					this.destroy();
				else if (mov.entityHit instanceof EntityLivingBase)
					this.doAttack((EntityLivingBase)mov.entityHit);
			}
		}
	}

	@Override
	public boolean canRenderOnFire() {
		return false;
	}

	private void doAttack(EntityLivingBase e) {
		ItemCapitalStrike.dealDamage(e, firingTool, (int)(chargeLevel*damageFactor));
	}

	private void destroy() {
		this.setDead();
	}

}
