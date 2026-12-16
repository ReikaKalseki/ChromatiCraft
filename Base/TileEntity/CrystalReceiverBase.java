/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Base.TileEntity;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import Reika.ChromatiCraft.Base.TileEntity.TileEntityAdjacencyUpgrade.AdjacencyCheckHandlerImpl;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.Magic.Interfaces.CrystalReceiver;
import Reika.ChromatiCraft.Magic.Interfaces.CrystalSource;
import Reika.ChromatiCraft.Magic.Interfaces.CrystalTransmitter;
import Reika.ChromatiCraft.Magic.Interfaces.LumenConsumer;
import Reika.ChromatiCraft.Magic.Interfaces.LumenRequestingTile;
import Reika.ChromatiCraft.Magic.Network.CrystalNetworker;
import Reika.ChromatiCraft.Magic.Progression.ProgressStage;
import Reika.ChromatiCraft.Registry.CrystalElement;
import Reika.ChromatiCraft.TileEntity.AOE.Effect.TileEntityEfficiencyUpgrade;
import Reika.DragonAPI.DragonAPICore;
import Reika.DragonAPI.Instantiable.StepTimer;
import Reika.DragonAPI.Instantiable.Data.Immutable.DecimalPosition;

public abstract class CrystalReceiverBase extends TileEntityCrystalBase implements CrystalReceiver, LumenConsumer, LumenRequestingTile {

	private static final AdjacencyCheckHandlerImpl adjacency = TileEntityAdjacencyUpgrade.getOrCreateAdjacencyCheckHandler(CrystalElement.BLACK, null);

	protected final ElementTagCompound energy = new ElementTagCompound();
	private int receiveCooldown = this.getCooldownLength();
	protected StepTimer checkTimer = new StepTimer(this.getCooldownLength());

	private long lastRequestDecrTime = -1;

	private int efficiencyBoost;

	public final void onAdjacentUpdate(World world, int x, int y, int z, Block b) {
		this.calcEfficiency();
		this.syncAllData(false);
	}

	public final int getEfficiencyBoost() {
		return efficiencyBoost;
	}

	protected final float getEnergyCostScale() {
		float f = 1;
		int e = this.getEfficiencyBoost();
		if (e > 0)
			f *= TileEntityEfficiencyUpgrade.getCostFactor(e-1);
		return f;
	}

	private void calcEfficiency() {
		efficiencyBoost = adjacency.getAdjacentUpgrade(this);
	}

	@Override
	public void updateEntity(World world, int x, int y, int z, int meta) {
		super.updateEntity(world, x, y, z, meta);
		long time = world.getTotalWorldTime();
		boolean flag = lastRequestDecrTime != time;
		if (flag)
			checkTimer.update();

		if (receiveCooldown > 0) {
			if (flag) {
				receiveCooldown--;
			}
		}
		lastRequestDecrTime = time;

		if (DragonAPICore.debugtest && !world.isRemote) {
			CrystalElement e = CrystalElement.randomElement();
			energy.addValueToColor(e, this.getMaxStorage(e)/4);
			this.clamp(e);
		}
	}

	protected int getCooldownLength() {
		return 40;
	}

	@Override
	protected void onFirstTick(World world, int x, int y, int z) {
		super.onFirstTick(world, x, y, z);
		checkTimer.setTick(rand.nextInt(1+checkTimer.getCap()));
	}

	protected final int getCooldown() {
		return receiveCooldown;
	}

	public abstract int getMaxStorage(CrystalElement e);

	public final int getEnergyScaled(CrystalElement e, int a) {
		return a * this.getEnergy(e) / this.getMaxStorage(e);
	}

	protected final boolean requestEnergy(CrystalElement e, int amount) {
		if (worldObj.isRemote)
			return false;
		int amt = Math.min(amount, this.getRemainingSpace(e));
		boolean flag = false;
		if (amt > 0) {
			flag = CrystalNetworker.instance.makeRequest(this, e, amount, this.getReceiveRange());
		}
		if (flag) {
			EntityPlayer ep = this.getPlacer();
			if (ep != null)
				ProgressStage.USEENERGY.stepPlayerTo(ep);
		}
		return flag;
	}

	protected final boolean requestEnergy(ElementTagCompound tag) {
		return this.requestEnergy(tag, false);
	}

	protected final boolean requestEnergy(ElementTagCompound tag, boolean requireAll) {
		if (worldObj.isRemote)
			return false;
		boolean flag = false;
		if (requireAll) {
			for (CrystalElement e : tag.elementSet()) {
				if (!CrystalNetworker.instance.checkConnectivity(e, this)) {
					return false;
				}
			}
		}
		for (CrystalElement e : tag.elementSet()) {
			flag &= this.requestEnergy(e, tag.getValue(e));
		}
		return flag;
	}

	protected final boolean requestEnergyDifference(ElementTagCompound tag) {
		return this.requestEnergyDifference(tag, false);
	}

	protected final boolean requestEnergyDifference(ElementTagCompound tag, boolean requireAll) {
		tag.subtract(energy);
		return this.requestEnergy(tag, requireAll);
	}

	public final int getRemainingSpace(CrystalElement e) {
		return this.getMaxStorage(e)-this.getEnergy(e);
	}

	public final float getFillFraction(CrystalElement e) {
		return (float)energy.getValue(e)/this.getMaxStorage(e);
	}

	@Override
	protected void readSyncTag(NBTTagCompound NBT) {
		super.readSyncTag(NBT);

		energy.readFromNBT("energy", NBT);

		efficiencyBoost = NBT.getInteger("eff");
	}

	@Override
	protected void writeSyncTag(NBTTagCompound NBT) {
		super.writeSyncTag(NBT);

		energy.writeToNBT("energy", NBT);

		NBT.setInteger("eff", efficiencyBoost);
	}

	@Override
	public final int receiveElement(CrystalSource src, CrystalElement e, int amt) {
		int add = Math.min(amt, this.getMaxStorage(e)-amt);
		energy.addValueToColor(e, amt);
		this.clamp(e);
		receiveCooldown = this.getCooldownLength();
		this.onReceiveEnergy(e, amt);
		return add;
	}

	protected void onReceiveEnergy(CrystalElement e, int amt) {

	}

	public final int getEnergy(CrystalElement e) {
		return energy.getValue(e);
	}

	protected final void drainEnergy(CrystalElement e, int amt) {
		if (this.allowsEfficiencyBoost())
			amt = (int)Math.max(1, amt*this.getEnergyCostScale());
		energy.subtract(e, amt);
	}

	protected final void drainEnergy(ElementTagCompound tag) {
		if (this.allowsEfficiencyBoost()) {
			tag = tag.copy();
			tag.scale(this.getEnergyCostScale());
		}
		energy.subtract(tag);
	}

	public boolean allowsEfficiencyBoost() {
		return true;
	}

	protected final void clamp(CrystalElement e) {
		int max = this.getMaxStorage(e);
		if (this.getEnergy(e) > max)
			energy.setTag(e, max);
	}

	public final void setEnergy(CrystalElement e, int lvl) {
		energy.setTag(e, lvl);
	}

	@Override
	public DecimalPosition getTargetRenderOffset(CrystalElement e) {
		return null;
	}

	public final ElementTagCompound getEnergy() {
		return energy.copy();
	}

	public ElementTagCompound getRequestedTotal() {
		return this.getCapacity();
	}

	protected final ElementTagCompound getCapacity() {
		ElementTagCompound tag = new ElementTagCompound();
		for (int i = 0; i < CrystalElement.elements.length; i++) {
			CrystalElement e = CrystalElement.elements[i];
			if (this.isConductingElement(e))
				tag.setTag(e, this.getMaxStorage(e));
		}
		return tag;
	}

	protected final ElementTagCompound getDifference() {
		ElementTagCompound tag = new ElementTagCompound();
		for (int i = 0; i < CrystalElement.elements.length; i++) {
			CrystalElement e = CrystalElement.elements[i];
			tag.setTag(e, this.getMaxStorage(e)-this.getEnergy(e));
		}
		return tag;
	}

	@Override
	public void getTagsToWriteToStack(NBTTagCompound NBT) {
		this.writeOwnerData(NBT);
		energy.writeToNBT("energy", NBT);
	}

	@Override
	public void setDataFromItemStackTag(ItemStack is) {
		this.readOwnerData(is);
		if (is.stackTagCompound == null)
			return;
		energy.readFromNBT("energy", is.stackTagCompound);
	}

	@Override
	public boolean canReceiveFrom(CrystalTransmitter r) {
		return true;
	}

	@Override
	public boolean needsLineOfSightFromTransmitter(CrystalTransmitter r) {
		return true;
	}

	@Override
	public boolean canBeSuppliedBy(CrystalSource te, CrystalElement e) {
		return true;
	}

	@Override
	public void addTooltipInfo(List li, boolean shift) {

	}

}
