/*******************************************************************************
 *@author Reika Kalseki
 *
 *Copyright 2017
 *
 *All rights reserved.
 *Distribution of the software in any form is only allowed with
 *explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.TileEntity.Processing;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

import org.apache.commons.lang3.tuple.ImmutablePair;
import org.lwjgl.opengl.GL11;

import com.google.common.base.Strings;

import net.minecraft.block.BlockEnchantmentTable;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.API.Interfaces.EnchantableItem;
import Reika.ChromatiCraft.Auxiliary.Interfaces.ChromaExtractable;
import Reika.ChromatiCraft.Auxiliary.Interfaces.ChromaPowered;
import Reika.ChromatiCraft.Auxiliary.Interfaces.OperationInterval;
import Reika.ChromatiCraft.Auxiliary.Interfaces.VariableTexture;
import Reika.ChromatiCraft.Base.ChromaticEnchantment;
import Reika.ChromatiCraft.Base.ItemChromaTool;
import Reika.ChromatiCraft.Base.TileEntity.FluidReceiverInventoryBase;
import Reika.ChromatiCraft.Registry.ChromaEnchants;
import Reika.ChromatiCraft.Registry.ChromaItems;
import Reika.ChromatiCraft.Registry.ChromaPackets;
import Reika.ChromatiCraft.Registry.ChromaSounds;
import Reika.ChromatiCraft.Registry.ChromaTiles;
import Reika.ChromatiCraft.World.Dimension.Structure.Water.WaterPath;
import Reika.DragonAPI.ModList;
import Reika.DragonAPI.Instantiable.StepTimer;
import Reika.DragonAPI.Instantiable.IO.PacketTarget;
import Reika.DragonAPI.Libraries.ReikaDirectionHelper;
import Reika.DragonAPI.Libraries.ReikaEnchantmentHelper;
import Reika.DragonAPI.Libraries.ReikaNBTHelper.NBTTypes;
import Reika.DragonAPI.Libraries.ReikaRegistryHelper;
import Reika.DragonAPI.Libraries.IO.ReikaPacketHelper;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.Java.ReikaRandomHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;
import Reika.DragonAPI.Libraries.Rendering.ReikaGuiAPI;
import Reika.DragonAPI.ModInteract.ItemHandlers.InfusionEnchantmentHandler;
import Reika.DragonAPI.ModInteract.ItemHandlers.ThaumItemHelper;
import Reika.DragonAPI.ModInteract.ItemHandlers.TinkerToolHandler;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.Event.Result;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class TileEntityAutoEnchanter extends FluidReceiverInventoryBase implements ChromaPowered, ChromaExtractable, OperationInterval, VariableTexture/*, NBTTile*/ {

	private HashMap<Enchantment, Integer> selected = new HashMap();

	public static final int CHROMA_PER_LEVEL_BASE = 500;
	private static final HashMap<Enchantment, EnchantmentTier> tiers = new HashMap();
	private static final HashMap<Enchantment, Integer> boostedLevels = new HashMap();
	private static final HashSet<Enchantment> blacklist = new HashSet();
	private static final HashSet<ImmutablePair<Enchantment, Enchantment>> allowedPairs = new HashSet();

	public static final double CHANNEL_PROGRESS_FRACTION = 0.667;

	static {
		tiers.put(Enchantment.baneOfArthropods, EnchantmentTier.WORTHLESS);
		tiers.put(Enchantment.smite, EnchantmentTier.WORTHLESS);

		tiers.put(Enchantment.knockback, EnchantmentTier.BASIC);
		tiers.put(Enchantment.punch, EnchantmentTier.BASIC);
		tiers.put(Enchantment.field_151369_A, EnchantmentTier.BASIC);
		tiers.put(ChromaEnchants.FASTSINK.getEnchantment(), EnchantmentTier.BASIC);

		tiers.put(Enchantment.fortune, EnchantmentTier.VALUABLE);
		tiers.put(Enchantment.sharpness, EnchantmentTier.VALUABLE);
		tiers.put(Enchantment.looting, EnchantmentTier.VALUABLE);
		tiers.put(Enchantment.power, EnchantmentTier.VALUABLE);
		tiers.put(Enchantment.protection, EnchantmentTier.VALUABLE);
		tiers.put(ChromaEnchants.USEREPAIR.getEnchantment(), EnchantmentTier.VALUABLE);
		tiers.put(ChromaEnchants.ENDERLOCK.getEnchantment(), EnchantmentTier.VALUABLE);
		tiers.put(ChromaEnchants.AGGROMASK.getEnchantment(), EnchantmentTier.VALUABLE);

		tiers.put(Enchantment.silkTouch, EnchantmentTier.RARE);
		tiers.put(Enchantment.infinity, EnchantmentTier.RARE);
		tiers.put(ChromaEnchants.RARELOOT.getEnchantment(), EnchantmentTier.RARE);
		tiers.put(ChromaEnchants.WEAPONAOE.getEnchantment(), EnchantmentTier.RARE);
		tiers.put(ChromaEnchants.HARVESTLEVEL.getEnchantment(), EnchantmentTier.RARE);
		tiers.put(ChromaEnchants.PHASING.getEnchantment(), EnchantmentTier.RARE);
		//tiers.put(ChromaEnchants.BOSSKILL.getEnchantment(), EnchantmentTier.RARE);

		Enchantment multishot = ReikaEnchantmentHelper.getEnchantmentByName("Multishot");
		if (multishot != null)
			tiers.put(multishot, EnchantmentTier.RARE);
		Enchantment soulbound = ReikaEnchantmentHelper.getEnchantmentByName("Soulbound");
		if (soulbound != null)
			tiers.put(soulbound, EnchantmentTier.RARE);

		boostedLevels.put(Enchantment.fortune, 5);
		boostedLevels.put(Enchantment.looting, 5);
		boostedLevels.put(Enchantment.respiration, 5);
		boostedLevels.put(Enchantment.field_151370_z, 5); //luck of sea
		boostedLevels.put(Enchantment.power, 10);
		boostedLevels.put(Enchantment.sharpness, 10);
		boostedLevels.put(Enchantment.protection, 5);

		allowedPairs.add(new ImmutablePair(Enchantment.fortune, Enchantment.silkTouch));
		allowedPairs.add(new ImmutablePair(Enchantment.sharpness, Enchantment.baneOfArthropods));
		allowedPairs.add(new ImmutablePair(Enchantment.sharpness, Enchantment.smite));
	}

	private StepTimer progress = new StepTimer(40);
	public int progressTimer;
	public int progressTimerCap;
	public int chromaConsumption;
	private EnchantmentPuzzle puzzle;
	private boolean canWork;

	//private final HashMap<EnchantmentSelectionSet, EnchantmentPuzzle> previousPuzzles = new HashMap();

	public static Map<Enchantment, Integer> getBoostedLevels() {
		return Collections.unmodifiableMap(boostedLevels);
	}

	@Override
	public ChromaTiles getTile() {
		return ChromaTiles.ENCHANTER;
	}

	@Override
	public void updateEntity(World world, int x, int y, int z, int meta) {
		if (puzzle == null)
			this.updatePuzzle();
		if (this.canProgress()) {
			progress.update();
			if (progress.checkCap()) {
				if (!world.isRemote)
					this.applyEnchants();
			}
		}
		else {
			progress.reset();
		}
		if (!world.isRemote) {
			progressTimer = progress.getTick();
			progressTimerCap = progress.getCap();
		}
	}

	public int getProgressScaled(int a) {
		return progressTimerCap <= 0 ? 0 : a*progressTimer / progressTimerCap;
	}

	private boolean canProgress() {
		return canWork && this.isValid(inv[0]) && this.hasSufficientChroma() && this.enchanting();
	}

	private boolean hasSufficientChroma() {
		return this.getChromaLevel() >= chromaConsumption;
	}

	private boolean enchanting() {
		if (selected.isEmpty())
			return false;
		for (Enchantment e : selected.keySet()) {
			int level = selected.get(e);
			if (level > 0)
				return true;
		}
		return false;
	}

	public int getChromaLevel() {
		return tank.getLevel();
	}

	public boolean addChroma(int amt) {
		if (tank.canTakeIn(amt)) {
			tank.addLiquid(amt, FluidRegistry.getFluid("chroma"));
			return true;
		}
		return false;
	}

	private boolean isValid(ItemStack is) {
		return is != null && this.isItemEnchantable(is) && this.areEnchantsValid(is);
	}

	private boolean isItemEnchantable(ItemStack is) {
		if (is.getItem() == Items.book || is.getItem() == Items.enchanted_book)
			return true;
		if (is.getItem() instanceof EnchantableItem)
			return true;
		if (ChromaItems.BEEFRAME.matchWith(is))
			return true;
		if (this.isSoulboundable(is, is.getItem()))
			return true;
		return is.getItem().getItemEnchantability(is) > 0;
	}

	private boolean areEnchantsValid(ItemStack is) {
		Item i = is.getItem();
		Collection<Enchantment> has = ReikaEnchantmentHelper.getEnchantments(is).keySet();
		for (Enchantment e : selected.keySet()) {
			if (!this.isEnchantValid(e, is, i, true))
				return false;
			if (!this.isCompatible(has, e))
				return false;
		}
		return true;
	}

	public static enum EnchantValidity {
		VALID("Valid"),
		WRONGITEM("Invalid for Item"),
		INCOMPATIBLEWITHEXISTING("Incompatible with Existing"),
		INCOMPATIBLEWITHSELF("Incompatible with Selected"),
		;

		public final String desc;

		private EnchantValidity(String s) {
			desc = s;
		}

		public int getTextColor() {
			switch(this) {
				case VALID:
					return 0xffffff;
				case WRONGITEM:
					return 0xfff740;
				case INCOMPATIBLEWITHEXISTING:
					return 0xffc740;
				case INCOMPATIBLEWITHSELF:
					return 0xff9090;
			}
			return 0;
		}
	}

	public EnchantValidity isCompatible(Enchantment e) {
		if (!this.isCompatible(selected.keySet(), e))
			return EnchantValidity.INCOMPATIBLEWITHSELF;
		if (inv[0] != null) {
			if (!this.isCompatible(ReikaEnchantmentHelper.getEnchantments(inv[0]).keySet(), e))
				return EnchantValidity.INCOMPATIBLEWITHEXISTING;
			if (!this.isEnchantValid(e, inv[0], inv[0].getItem(), false))
				return EnchantValidity.WRONGITEM;
		}
		return EnchantValidity.VALID;
	}

	private boolean isCompatible(Collection<Enchantment> c, Enchantment e) {
		for (Enchantment e2 : c) {
			if (!this.isCompatible(e, e2))
				return false;
		}
		return true;
	}

	private boolean isCompatible(Enchantment e, Enchantment e2) {
		return e == e2 || allowedPairs.contains(new ImmutablePair(e, e2)) || allowedPairs.contains(new ImmutablePair(e2, e)) || ReikaEnchantmentHelper.areEnchantsCompatible(e, e2);
	}

	public boolean isEnchantValid(Enchantment e, ItemStack is, Item i, boolean checkLevels) {
		if (i == Items.book || i == Items.enchanted_book) {
			if (!e.isAllowedOnBooks()) {
				return false;
			}
		}

		if (checkLevels && ReikaEnchantmentHelper.getEnchantmentLevel(e, is) >= selected.get(e))
			return false;

		if (i instanceof EnchantableItem) {
			Result res = ((EnchantableItem)i).getEnchantValidity(e, is);
			switch(res) {
				case ALLOW:
					return true;
				case DEFAULT:
					break;
				case DENY:
					return false;
			}
		}

		if (ChromaItems.BEEFRAME.matchWith(is))
			if (e != Enchantment.unbreaking)
				return false;

		boolean soulbound = e.getName().toLowerCase(Locale.ENGLISH).contains("soulbound");

		if (soulbound && this.isSoulboundable(is, i))
			return true;

		if (i instanceof ItemShears)
			return e.type == EnumEnchantmentType.digger || e.type == EnumEnchantmentType.breakable || e.type == EnumEnchantmentType.all;

		if (ModList.TINKERER.isLoaded() && TinkerToolHandler.getInstance().isTool(is)) {
			return e instanceof ChromaticEnchantment && (e.type == EnumEnchantmentType.all || e.type == EnumEnchantmentType.digger);
		}
		else if (ModList.TINKERER.isLoaded() && TinkerToolHandler.getInstance().isWeapon(is)) {
			return e instanceof ChromaticEnchantment && (e.type == EnumEnchantmentType.all || e.type == EnumEnchantmentType.weapon);
		}

		return i == Items.book || i == Items.enchanted_book ? true : e.canApply(is);
	}

	private boolean isSoulboundable(ItemStack is, Item i) {
		if (ChromaItems.HELP.matchWith(is))
			return true;
		if (Loader.isModLoaded("Backpack") && i.getClass().getName().toLowerCase(Locale.ENGLISH).contains("backpack"))
			return true;
		if (Loader.isModLoaded("EnderStorage") && i.getClass().getName().toLowerCase(Locale.ENGLISH).contains("enderpouch"))
			return true;
		if (ModList.THAUMCRAFT.isLoaded() && i.getClass().getName().toLowerCase(Locale.ENGLISH).contains("focuspouch"))
			return true;
		if (ModList.THAUMCRAFT.isLoaded() && i == ThaumItemHelper.ItemEntry.WAND.getItem().getItem())
			return true;
		if (ModList.THAUMICTINKER.isLoaded() && i.getClass().getName().toLowerCase(Locale.ENGLISH).contains("ichorpouch"))
			return true;
		if (i instanceof ItemChromaTool || i instanceof ItemTool || i instanceof ItemSword || i instanceof ItemShears || i instanceof ItemArmor)
			return true;
		if (ModList.TINKERER.isLoaded() && (TinkerToolHandler.getInstance().isTool(is) || TinkerToolHandler.getInstance().isWeapon(is)))
			return true;
		return false;
	}

	private void applyEnchants() {
		if (inv[0].getItem() == Items.book)
			inv[0] = new ItemStack(Items.enchanted_book);
		ReikaEnchantmentHelper.removeEnchantments(inv[0], selected.keySet());
		if (inv[1] != null) {
			ReikaEnchantmentHelper.removeEnchantments(inv[1], selected.keySet());
			int dmg = 0;
			for (Entry<Enchantment, Integer> e : selected.entrySet())
				dmg += e.getValue()*ReikaRandomHelper.getRandomBetween(4D, 15D)*this.getCostFactor(e.getKey());
			inv[1].damageItem(dmg, this.getPlacer());
		}
		ReikaEnchantmentHelper.applyEnchantments(inv[0], selected);
		tank.removeLiquid(chromaConsumption);
		this.syncAllData(true);
	}

	private float getCostFactor(Enchantment e) {
		EnchantmentTier t = tiers.get(e);
		if (t == null)
			t = EnchantmentTier.NORMAL;
		return t.costFactor;
	}

	public boolean setEnchantment(Enchantment e, int level) {
		this.onEnchantChanged(e);
		level = Math.min(this.getMaxEnchantmentLevel(e), level);
		if (level <= 0) {
			this.removeEnchantment(e);
			this.updatePuzzle();
			return true;
		}
		else {
			selected.put(e, level);
			this.updatePuzzle();
			return true;
		}
	}

	private void onEnchantChanged(Enchantment e) {
	}

	public static int getMaxEnchantmentLevel(Enchantment e) {
		if (e == Enchantment.fortune)
			return 5;
		if (e == Enchantment.looting)
			return 5;
		if (e == Enchantment.respiration)
			return 5;
		if (e == Enchantment.field_151370_z) //luck of sea
			return 5;
		if (e == Enchantment.power)
			return 10;
		if (e == Enchantment.sharpness)
			return 10;
		if (e == Enchantment.unbreaking)
			return 5;
		return e.getMaxLevel();
	}

	public void removeEnchantment(Enchantment e) {
		selected.remove(e);
		this.onEnchantChanged(e);
	}

	public boolean incrementEnchantment(Enchantment e, boolean toMax, EntityPlayer ep) {
		int level = this.getEnchantment(e);
		int max = this.getAvailableEnchantmentLevel(e, ep);
		int newlevel = Math.min(max, toMax ? this.getMaxEnchantmentLevel(e) : level+1);
		return this.setEnchantment(e, newlevel);
	}

	public void decrementEnchantment(Enchantment e, boolean toZero) {
		int level = this.getEnchantment(e);
		int newlevel = toZero ? 0 : Math.max(level-1, 0);
		this.setEnchantment(e, newlevel);
	}

	public void clearEnchantments() {
		selected.clear();
		this.updatePuzzle();
	}

	public int getEnchantment(Enchantment e) {
		return selected.containsKey(e) ? selected.get(e) : 0;
	}

	public Map<Enchantment, Integer> getEnchantments() {
		return Collections.unmodifiableMap(selected);
	}

	@Override
	protected void animateWithTick(World world, int x, int y, int z) {

	}

	@Override
	public int getSizeInventory() {
		return 2;
	}

	@Override
	public boolean isItemValidForSlot(int i, ItemStack itemstack) {
		return this.isValid(itemstack);
	}

	@Override
	public boolean canExtractItem(int i, ItemStack itemstack, int j) {
		return ReikaEnchantmentHelper.hasEnchantments(itemstack);
	}

	@Override
	public int getInventoryStackLimit() {
		return 1;
	}

	@Override
	protected void writeSyncTag(NBTTagCompound NBT) {
		super.writeSyncTag(NBT);

		for (int i = 0; i < Enchantment.enchantmentsList.length; i++) {
			if (Enchantment.enchantmentsList[i] != null) {
				int lvl = this.getEnchantment(Enchantment.enchantmentsList[i]);
				NBT.setInteger(Enchantment.enchantmentsList[i].getName(), lvl);
			}
		}

		if (puzzle == null)
			this.updatePuzzle();
		NBT.setTag("puzzle", puzzle.writeToNBT());
	}

	@Override
	protected void readSyncTag(NBTTagCompound NBT) {
		super.readSyncTag(NBT);

		selected = new HashMap();
		for (int i = 0; i < Enchantment.enchantmentsList.length; i++) {
			if (Enchantment.enchantmentsList[i] != null) {
				int lvl = NBT.getInteger(Enchantment.enchantmentsList[i].getName());
				if (lvl > 0)
					selected.put(Enchantment.enchantmentsList[i], lvl);
			}
		}
		if (puzzle == null)
			puzzle = new EnchantmentPuzzle();
		puzzle.readFromNBT(NBT.getCompoundTag("puzzle"));
	}

	public EnchantmentPuzzle getPuzzle() {
		return puzzle;
	}

	public void updatePuzzle(NBTTagCompound client) {
		puzzle.readFromNBT(client);
		//this.writeSyncTag(client);
		this.validatePuzzle(true);
	}

	public void validatePuzzle(boolean sound) {
		puzzle.recomputePath();
		canWork = puzzle.isComplete();
		if (canWork && sound)
			ChromaSounds.CAST.playSoundAtBlock(this);
	}

	@Override
	public int getCapacity() {
		return 12000;//6000;
	}

	@Override
	public Fluid getInputFluid() {
		return FluidRegistry.getFluid("chroma");
	}

	@Override
	public boolean canReceiveFrom(ForgeDirection from) {
		return true;
	}

	@Override
	public float getOperationFraction() {
		return !this.canProgress() ? 0 : progress.getFraction();
	}

	@Override
	public OperationState getState() {
		return this.isValid(inv[0]) && this.enchanting() ? (this.hasSufficientChroma() ? OperationState.RUNNING : OperationState.PENDING) : OperationState.INVALID;
	}

	private static enum EnchantmentTier {
		WORTHLESS(0.25F),
		BASIC(0.75F),
		NORMAL(1F),
		VALUABLE(1.5F),
		RARE(2);

		public final float costFactor;

		private EnchantmentTier(float f) {
			costFactor = f;
		}
	}

	public static boolean isBlacklisted(Enchantment e) {
		if (e.getName().toLowerCase(Locale.ENGLISH).startsWith("enchantment.molecule")) //Minechem
			return true;
		if (ModList.THAUMCRAFT.isLoaded() && InfusionEnchantmentHandler.instance.isInfusionEnchantment(e))
			return true;
		return blacklist.contains(e);
	}

	public static void blacklistEnchantment(Enchantment e) {
		if (ReikaEnchantmentHelper.isVanillaEnchant(e)) {
			ChromatiCraft.logger.logError("You cannot blacklist vanilla enchantments!");
		}
		else if (e instanceof ChromaticEnchantment) {
			ChromatiCraft.logger.logError("You cannot blacklist ChromatiCraft enchantments!");
		}
		else {
			blacklist.add(e);
			ChromatiCraft.logger.log("Received request to blacklist enchantment "+e.getName()+" from "+ReikaRegistryHelper.getActiveLoadingMod());
		}
	}

	public static int getAvailableEnchantmentLevel(Enchantment e, EntityPlayer ep) {
		return e instanceof ChromaticEnchantment ? getMaxEnchantment(ep, (ChromaticEnchantment)e) : getMaxEnchantmentLevel(e);
	}

	private static int getMaxEnchantment(EntityPlayer ep, ChromaticEnchantment e) {
		for (int i = 1; i <= e.getMaxLevel(); i++) {
			if (!e.isVisibleToPlayer(ep, i)) {
				return i-1;
			}
		}
		return e.getMaxLevel();
	}

	public boolean isAssisted() {
		return worldObj.getBlock(xCoord, yCoord+1, zCoord) instanceof BlockEnchantmentTable;
	}

	private float getAssistPower() {
		float ret = 0;
		float max = 0;

		int y = yCoord+1;
		for (int dz = -1; dz <= 1; dz++) {
			for (int dx = -1; dx <= 1; dx++) {
				if ((dz != 0 || dx != 0) && worldObj.isAirBlock(xCoord+dx, y, zCoord+dz) && worldObj.isAirBlock(xCoord+dx, y+1, zCoord+dz)) {
					ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx*2, y, zCoord+dz*2);
					ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx*2, y+1, zCoord+dz*2);
					max += 2;

					if (dx != 0 && dz != 0) {
						ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx*2, y, zCoord+dz);
						ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx*2, y+1, zCoord+dz);
						ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx, y, zCoord+dz*2);
						ret += ForgeHooks.getEnchantPower(worldObj, xCoord+dx, y+1, zCoord+dz*2);
						max += 4;
					}
				}
			}
		}
		return ret/max;
	}

	@Override
	public int getIconState(int side) {
		return side > 1 && this.isAssisted() ? 1 : 0;
	}

	@Override
	public void removeLiquid(int amt) {
		tank.removeLiquid(amt);
	}

	@Override
	public boolean hasWork() {
		return this.getState() == OperationState.RUNNING;
	}

	@Override
	protected void onSetSlot(int slot, ItemStack is) {
		if (slot == 1)
			this.updatePuzzle();
	}

	private void updatePuzzle() {
		if (puzzle == null)
			puzzle = new EnchantmentPuzzle();
		if (!worldObj.isRemote) {
			progress.reset();
			double d0 = this.computePuzzleDifficulty();
			double d = MathHelper.clamp_double(d0, 0, 1);
			progress.setCap(computeOperationTime(d0));
			chromaConsumption = computeChromaCost(d0);
			//ReikaJavaLibrary.pConsole(d+" > "+progress.getCap()+" & "+chromaConsumption);
			progressTimer = 0;
			puzzle.generate(d);
			//cachePuzzle(selected, inv[1], assistFactor, d0, puzzle);
			this.syncAllData(false);
		}
	}

	private static int computeOperationTime(double d) {
		return (int)ReikaMathLibrary.linterpolate(d, 0, 1, 50, 20*30, true);
	}

	private static int computeChromaCost(double d0) {
		if (d0 <= 0)
			return 0;
		double sinhTerm = ReikaMathLibrary.powReal(Math.sinh((d0 - 0.925) * 3), 1.8) * 120;
		double linearTerm = 5500 + Math.max(0, (d0 - 0.5) * 750);
		return ReikaMathLibrary.roundToNearestX(250, (int)Math.max(0, sinhTerm + linearTerm));
	}

	private double computePuzzleDifficulty() {
		float assistFactor = this.isAssisted() ? Math.min(2.5F, 1+this.getAssistPower()) : 1;
		float ret = 0;
		for (Enchantment e : selected.keySet()) {
			float level = selected.get(e);
			float ce = this.getCostFactor(e);
			if (inv[1] != null)
				level = Math.max(0.4F, level-0.75F*ReikaEnchantmentHelper.getEnchantmentLevel(e, inv[1]));
			float f = 0.25F*level/this.getMaxEnchantmentLevel(e)*ce;
			f /= assistFactor;
			f = Math.max(f, 0.02F*level*ce);
			ret += f;
		}
		return ReikaMathLibrary.roundToNearestFraction(ret, 0.025);
	}
	/*
	public static class EnchantmentSelectionSet {

		private final Map<Enchantment, Integer> enchantments;
		private final double computedDifficulty;

		private EnchantmentSelectionSet(TileEntityAutoEnchanter te) {
			enchantments = Collections.unmodifiableMap(te.selected);
			computedDifficulty = te.computePuzzleDifficulty();
		}

		@Override
		public int hashCode() {
			return enchantments.hashCode() ^ Double.hashCode(computedDifficulty);
		}

		@Override
		public boolean equals(Object o) {
			if (o instanceof EnchantmentSelectionSet) {
				EnchantmentSelectionSet ees = (EnchantmentSelectionSet)o;
				return enchantments.equals(ees.enchantments) && Math.abs(computedDifficulty-ees.computedDifficulty) < 0.001;
			}
			return false;
		}

		@Override
		public String toString() {
			return computedDifficulty+": "+enchantments.toString();
		}

	}
	 */
	public static class EnchantmentPuzzle {

		private static final Random rand = new Random();

		public static final int SIZE = 6;
		public static final int TILE_COUNT = SIZE*SIZE;

		public static final int START_ROW = SIZE-1;
		public static final int START_COL = 0;
		public static final int END_ROW = 0;
		public static final int END_COL = SIZE-1;

		private double difficultyFactor;
		private final UUID[][] solutionGrid = new UUID[SIZE][SIZE];
		private final UUID[][] currentGrid = new UUID[SIZE][SIZE];
		private final HashMap<UUID, Tile> allTiles = new HashMap();

		private int lengthA;
		private int lengthB;
		private boolean completeA;
		private boolean completeB;

		public void generate(double f) {
			//ChromatiCraft.logger.log("Generating an enchanting puzzle of "+(100*f)+"% difficulty level");
			allTiles.clear();
			difficultyFactor = f;
			WaterPath pathA = new WaterPath(START_COL, START_ROW, END_COL, END_ROW, SIZE, false);
			WaterPath pathB = new WaterPath(START_COL, START_ROW, END_COL, END_ROW, SIZE, false);
			pathA.genPath(rand, f);
			pathB.genPath(rand, f);
			lengthA = pathA.getSolution().size();
			lengthB = pathB.getSolution().size();
			for (int k = 0; k < SIZE; k++) {
				for (int i = 0; i < SIZE; i++) {
					currentGrid[i][k] = null;
					ArrayList<ForgeDirection> s1 = new ArrayList(pathA.getConnections(i, k));
					ArrayList<ForgeDirection> s2 = new ArrayList(pathB.getConnections(i, k));
					if (i == START_COL && k == START_ROW) {
						s1.add(ForgeDirection.WEST);
						s2.add(ForgeDirection.WEST);
					}
					else if (i == END_COL && k == END_ROW) {
						s1.add(ForgeDirection.EAST);
						s2.add(ForgeDirection.EAST);
					}
					if (!s1.isEmpty() || !s2.isEmpty()) {
						Tile t = new Tile(s1, s2);
						allTiles.put(t.id, t);
						solutionGrid[i][k] = t.id;
					}
				}
			}
			this.recomputePath();
		}

		public void recomputePath() {
			completeA = false;
			completeB = false;
			for (Tile t : allTiles.values()) {
				t.isPlaced = false;
				t.flowIndexA = -1;
				t.flowIndexB = -1;
			}
			this.computeFrom(false);
			this.computeFrom(true);
			for (int k = 0; k < SIZE; k++) {
				for (int i = 0; i < SIZE; i++) {
					Tile t = this.getTile(currentGrid[i][k]);
					if (t != null)
						t.isPlaced = true;
				}
			}
		}

		public boolean isComplete() {
			return completeA && completeB && this.getUnconnectedTiles().isEmpty();
		}

		private void computeFrom(boolean second) {
			this.computeFrom(START_COL, START_ROW, ForgeDirection.WEST, second, 0);
		}

		private void computeFrom(int x, int z, ForgeDirection from, boolean second, int i) {
			Tile t = allTiles.get(currentGrid[x][z]);
			if (t != null) {
				t.isPlaced = true;
				if (second && t.flowIndexB < 0) {
					t.flowIndexB = i;
				}
				else if (t.flowIndexA < 0) {
					t.flowIndexA = i;
				}
				ForgeDirection dir = t.getOutput(from, second);
				if (dir == ForgeDirection.UNKNOWN) {
					//end path
				}
				else if (x == END_COL && z == END_ROW) {
					boolean flag = dir == ForgeDirection.EAST;
					if (second)
						completeB = flag;
					else
						completeA = flag;
				}
				else {
					this.computeFrom(x+dir.offsetX, z+dir.offsetZ, dir.getOpposite(), second, i+1);
				}
			}
		}

		public Tile getCurrentTile(int x, int z) {
			return allTiles.get(currentGrid[x][z]);
		}

		public void removeTile(TileEntityAutoEnchanter te, int x, int z) {
			currentGrid[x][z] = null;
			this.updateContent(te);
		}

		public void placeTile(TileEntityAutoEnchanter te, UUID uid, int x, int z) {
			Tile t = this.getTile(uid);
			if (t != null)
				currentGrid[x][z] = uid;
			this.updateContent(te);
		}

		public Tile getTile(UUID uid) {
			return uid == null ? null : allTiles.get(uid);
		}

		private void updateContent(TileEntityAutoEnchanter te) {
			this.recomputePath();
			if (FMLCommonHandler.instance().getEffectiveSide() == Side.CLIENT) {
				NBTTagCompound nbt = this.writeToNBT();
				nbt.setInteger("tileX", te.xCoord);
				nbt.setInteger("tileY", te.yCoord);
				nbt.setInteger("tileZ", te.zCoord);
				ReikaPacketHelper.sendNBTPacket(ChromatiCraft.packetChannel, ChromaPackets.ENCHANTERPUZZLESYNC.ordinal(), nbt, PacketTarget.server);
			}
		}

		public List<Tile> getUnusedTiles() {
			return allTiles.values().stream().filter(t -> !t.isPlaced).collect(Collectors.toCollection(ArrayList::new));
		}

		public List<Tile> getUnconnectedTiles() {
			return allTiles.values().stream().filter(t -> !t.isConnected()).collect(Collectors.toCollection(ArrayList::new));
		}

		public Collection<Tile> getTiles() {
			return Collections.unmodifiableCollection(allTiles.values());
		}

		public int getLengthA() {
			return lengthA;
		}

		public int getLengthB() {
			return lengthB;
		}

		public Tile getSolutionTile(int x, int z) {
			return this.getTile(solutionGrid[x][z]);
		}

		@Override
		public String toString() {
			return allTiles.toString();
		}

		public NBTTagCompound writeToNBT() {
			NBTTagCompound tag = new NBTTagCompound();
			NBTTagList li = new NBTTagList();
			for (Tile t : allTiles.values()) {
				li.appendTag(t.writeToNBT());
			}
			tag.setTag("list", li);
			for (int i = 0; i < SIZE; i++) {
				for (int k = 0; k < SIZE; k++) {
					if (currentGrid[i][k] != null)
						tag.setString("id_"+i+"_"+k, currentGrid[i][k].toString());
					if (solutionGrid[i][k] != null)
						tag.setString("gen_"+i+"_"+k, solutionGrid[i][k].toString());
				}
			}
			tag.setDouble("difficulty", difficultyFactor);
			tag.setInteger("len1", lengthA);
			tag.setInteger("len2", lengthB);
			return tag;
		}

		public void readFromNBT(NBTTagCompound tag) {
			allTiles.clear();
			for (int i = 0; i < SIZE; i++) {
				for (int k = 0; k < SIZE; k++) {
					currentGrid[i][k] = null;
				}
			}
			NBTTagList li = tag.getTagList("list", NBTTypes.COMPOUND.ID);
			for (Object o : li.tagList) {
				NBTTagCompound inner = (NBTTagCompound)o;
				Tile t = this.tileFromNBT(inner);
				t.id = UUID.fromString(inner.getString("uid"));
				allTiles.put(t.id, t);
			}
			for (int i = 0; i < SIZE; i++) {
				for (int k = 0; k < SIZE; k++) {
					String id = tag.getString("id_"+i+"_"+k);
					if (!Strings.isNullOrEmpty(id))
						currentGrid[i][k] = UUID.fromString(id);
					id = tag.getString("gen_"+i+"_"+k);
					if (!Strings.isNullOrEmpty(id))
						solutionGrid[i][k] = UUID.fromString(id);
				}
			}
			lengthA = tag.getInteger("len1");
			lengthB = tag.getInteger("len2");
			if (allTiles.isEmpty())
				this.generate(tag.getDouble("difficulty"));
			else
				;//this.recomputePath();
		}

		private Tile tileFromNBT(NBTTagCompound tag) {
			NBTTagList li1 = tag.getTagList("ca", NBTTypes.INT.ID);
			NBTTagList li2 = tag.getTagList("cb", NBTTypes.INT.ID);
			ForgeDirection[] arr1 = new ForgeDirection[li1.tagList.size()];
			ForgeDirection[] arr2 = new ForgeDirection[li2.tagList.size()];
			for (int i = 0; i < arr1.length; i++) {
				arr1[i] = ForgeDirection.VALID_DIRECTIONS[((NBTTagInt)li1.tagList.get(i)).func_150287_d()];
			}
			for (int i = 0; i < arr2.length; i++) {
				arr2[i] = ForgeDirection.VALID_DIRECTIONS[((NBTTagInt)li2.tagList.get(i)).func_150287_d()];
			}
			Tile t = new Tile(arr1, arr2);
			t.flowIndexA = tag.getInteger("f1");
			t.flowIndexB = tag.getInteger("f2");
			t.isPlaced = tag.getBoolean("placed");
			return t;
		}

		public class Tile {

			private UUID id = UUID.randomUUID();

			private final ForgeDirection[] connectionsA;
			private final ForgeDirection[] connectionsB;

			private int flowIndexA = -1;
			private int flowIndexB = -1;
			private boolean isPlaced = false;

			private Tile(ForgeDirection[] s1, ForgeDirection[] s2) {
				if (s1.length != 0 && s1.length != 2)
					throw new IllegalStateException("Invalid s1 connection count for tile: "+Arrays.toString(s1));
				if (s2.length != 0 && s2.length != 2)
					throw new IllegalStateException("Invalid s2 connection count for tile: "+Arrays.toString(s2));
				connectionsA = s1;
				connectionsB = s2;
			}

			public boolean isConnected() {
				if (!isPlaced)
					return false;
				if (flowIndexA < 0 && connectionsA.length > 0)
					return false;
				if (flowIndexB < 0 && connectionsB.length > 0)
					return false;
				return true;
			}

			private Tile(Collection<ForgeDirection> s1, Collection<ForgeDirection> s2) {
				this(s1.toArray(new ForgeDirection[s1.size()]), s2.toArray(new ForgeDirection[s2.size()]));
			}

			public ForgeDirection getOutput(ForgeDirection input, boolean second) {
				ForgeDirection[] arr = second ? connectionsB : connectionsA;
				for (int i = 0; i < arr.length; i++) {
					if (arr[i] == input)
						return arr[1-i];
				}
				return ForgeDirection.UNKNOWN;
			}

			@Override
			public String toString() {
				return String.format("%s & %s: %b %d/%d", Arrays.toString(connectionsA), Arrays.toString(connectionsB), isPlaced, flowIndexA, flowIndexB);
			}

			public UUID getID() {
				return id;
			}

			public NBTTagCompound writeToNBT() {
				NBTTagCompound tag = new NBTTagCompound();
				NBTTagList li1 = new NBTTagList();
				NBTTagList li2 = new NBTTagList();
				for (int i = 0; i < connectionsA.length; i++) {
					li1.appendTag(new NBTTagInt(connectionsA[i].ordinal()));
				}
				for (int i = 0; i < connectionsB.length; i++) {
					li2.appendTag(new NBTTagInt(connectionsB[i].ordinal()));
				}
				tag.setTag("ca", li1);
				tag.setTag("cb", li2);
				tag.setString("uid", id.toString());
				tag.setBoolean("placed", isPlaced);
				tag.setInteger("f1", flowIndexA);
				tag.setInteger("f2", flowIndexB);
				return tag;
			}

			@SideOnly(Side.CLIENT)
			public double[] getFlowProgress(double frac, int len1, int len2) {
				if (!isPlaced)
					return new double[] {0, 0};
				if (frac > CHANNEL_PROGRESS_FRACTION)
					return new double[] {1, 1};
				frac = ReikaMathLibrary.linterpolate(frac, 0, CHANNEL_PROGRESS_FRACTION, 0, 1);
				return new double[] {this.getFractionalFlowProgress(frac, flowIndexA, len1), this.getFractionalFlowProgress(frac, flowIndexB, len2)};
			}

			private double getFractionalFlowProgress(double frac, int idx, int len) {
				if (idx < 0 || len <= 0)
					return 0;
				double perTile = 1D/len;
				int tileIndex = (int)(frac*len);
				if (tileIndex > idx)
					return 1;
				else if (tileIndex < idx)
					return 0;
				else
					return ReikaMathLibrary.linterpolate(frac, perTile*tileIndex, perTile*(tileIndex+1), 0, 1, true);
			}

			@SideOnly(Side.CLIENT)
			public boolean render(double x, double y, double size, double flowFractionA, double flowFractionB) {
				ReikaGuiAPI.instance.drawRect(x, y, size, size, 0x141414, false);
				boolean flag = false;
				flag |= this.drawSections(x, y, size, flowFractionB, true, connectionsB);
				flag |= this.drawSections(x, y, size, flowFractionA, false, connectionsA);
				return flag;
			}

			@SideOnly(Side.CLIENT)
			private boolean drawSections(double x, double y, double size, double flowFraction, boolean second, ForgeDirection[] dirs) {
				if (dirs.length == 0)
					return false;
				double x0 = x+size*0.5;
				double y0 = y+size*0.5;
				double dd = size*0.25*(second ? 1 : -1);
				x0 += dd;
				y0 += dd;
				GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
				GL11.glDisable(GL11.GL_CULL_FACE);
				GL11.glEnable(GL11.GL_BLEND);

				for (int i = 0; i < dirs.length; i++) {
					ForgeDirection r90a = ReikaDirectionHelper.getRightBy90(dirs[i]);
					double x1e = x0;
					double y1e = y0;
					switch(dirs[i]) {
						case WEST:
							x1e = x;
							break;
						case EAST:
							x1e = x+size;
							break;
						case NORTH:
							y1e = y;
							break;
						case SOUTH:
							y1e = y+size;
							break;
						default:
							break;
					}
					GL11.glDisable(GL11.GL_TEXTURE_2D);
					double LINE_WIDTH = size*0.125;
					double x1a = x0+r90a.offsetX*LINE_WIDTH;
					double x1b = x1e-r90a.offsetX*LINE_WIDTH;
					double y1a = y0+r90a.offsetZ*LINE_WIDTH;
					double y1b = y1e-r90a.offsetZ*LINE_WIDTH;

					boolean unconnected = isPlaced && (second ? flowIndexB : flowIndexA) < 0;
					int c = second ? 0x606060 : 0xa0a0a0;
					if (unconnected)
						c = ReikaColorAPI.getColorWithBrightnessMultiplier(c, 0.5F);
					Tessellator v5 = Tessellator.instance;
					v5.startDrawingQuads();
					v5.setBrightness(240);
					v5.setColorOpaque_I(c);
					v5.addVertex(x1a, y1a, 0);
					v5.addVertex(x1a, y1b, 0);
					v5.addVertex(x1b, y1b, 0);
					v5.addVertex(x1b, y1a, 0);
					v5.draw();
					if (flowFraction > 0 && !unconnected) {
						GL11.glEnable(GL11.GL_TEXTURE_2D);
						ReikaTextureHelper.bindTerrainTexture();
						IIcon ico = ChromatiCraft.chroma.getStillIcon();
						float u = ico.getMinU();
						float du = ico.getMaxU();
						float v = ico.getMinV();
						float dv = ico.getMaxV();
						v5.startDrawingQuads();
						v5.setBrightness(240);
						v5.setColorRGBA_I(second ? 0xc0c0c0 : 0xffffff, (int)(flowFraction*255));
						v5.addVertexWithUV(x1a, y1a, 0, u, v);
						v5.addVertexWithUV(x1a, y1b, 0, u, dv);
						v5.addVertexWithUV(x1b, y1b, 0, du, dv);
						v5.addVertexWithUV(x1b, y1a, 0, du, v);
						v5.draw();
					}
				}
				GL11.glPopAttrib();
				return true;
			}

		}

	}

}
