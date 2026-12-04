package Reika.ChromatiCraft.Magic;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;

import org.lwjgl.input.Keyboard;
import org.lwjgl.opengl.GL11;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.ChunkCoordIntPair;
import net.minecraft.world.World;
import net.minecraftforge.client.IItemRenderer.ItemRenderType;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.Auxiliary.TemporaryCrystalReceiver;
import Reika.ChromatiCraft.Items.Tools.ItemEfficiencyCrystal;
import Reika.ChromatiCraft.Magic.Interfaces.CrystalSource;
import Reika.ChromatiCraft.Magic.Interfaces.PoweredItem;
import Reika.ChromatiCraft.Magic.Network.CrystalNetworker;
import Reika.ChromatiCraft.Magic.Progression.ResearchLevel;
import Reika.ChromatiCraft.Registry.ChromaBlocks;
import Reika.ChromatiCraft.Registry.CrystalElement;
import Reika.ChromatiCraft.TileEntity.AOE.TileEntityAuraPoint;
import Reika.ChromatiCraft.TileEntity.Networking.TileEntityCrystalPylon;
import Reika.DragonAPI.DragonAPIInit;
import Reika.DragonAPI.Auxiliary.ChunkManager;
import Reika.DragonAPI.Instantiable.Data.Immutable.WorldLocation;
import Reika.DragonAPI.Instantiable.Event.Client.RenderItemInSlotEvent;
import Reika.DragonAPI.Instantiable.Rendering.ColorBlendList;
import Reika.DragonAPI.Interfaces.Entity.ChunkLoadingEntity;
import Reika.DragonAPI.Libraries.IO.ReikaPacketHelper;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.Java.ReikaGLHelper.BlendMode;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ToolChargingSystem {

	public static final ToolChargingSystem instance = new ToolChargingSystem();

	private static final int CHARGE_RANGE = 32;

	private ToolChargingSystem() {

	}

	public int getChargeRate(CrystalElement e, ItemStack is) {
		int get = this.getCharge(e, is);
		int base = (int)(5*Math.min(20, 1+100*ReikaMathLibrary.cosInterpolation(0, this.getItem(is).getMaxCharge(), get)));
		return this.getItem(is).getChargeRate(is, base);
	}

	public <I extends Item & PoweredItem> ItemStack getFullyChargedItem(I item) {
		ItemStack is = new ItemStack(item);
		EnumSet<CrystalElement> set = item.isMultiColor() ? EnumSet.allOf(CrystalElement.class) : EnumSet.of(item.getColor(is));
		for (CrystalElement e : set) {
			if (!item.acceptsColor(is, e))
				continue;
			this.addCharge(is, e, item.getMaxCharge());
		}
		return is;
	}

	public int addCharge(ItemStack is, CrystalElement e, int amt) {
		int get = this.getCharge(e, is);
		amt = Math.min(amt, this.getItem(is).getMaxCharge()-get);
		this.setCharge(is, e, get+amt);
		return amt;
	}

	public int removeCharge(ItemStack is, CrystalElement e, int amt, EntityPlayer ep) {
		if (ItemEfficiencyCrystal.isActive(ep))
			amt = Math.max(1, amt/3);
		int get = this.getCharge(e, is);
		amt = Math.min(get, amt);
		this.setCharge(is, e, get-amt);
		return amt;
	}

	private void setCharge(ItemStack is, CrystalElement e, int amt) {
		if (is.stackTagCompound == null)
			is.stackTagCompound = new NBTTagCompound();
		PoweredItem pi = this.getItem(is);
		int max = pi.getMaxCharge();
		int amt2 = MathHelper.clamp_int(amt, 0, max);
		if (pi.isMultiColor()) {
			ElementTagCompound tag = ElementTagCompound.createFromNBT(is.stackTagCompound.getCompoundTag("chargeComplex"));
			tag.setTag(e, amt2);
			tag.writeToNBT("chargeComplex", is.stackTagCompound);
		}
		else {
			is.stackTagCompound.setInteger("charge", amt2);
		}
		if (this.getItem(is).hasChargeStates())
			is.setItemDamage(this.getItem(is).getChargeState(this.getCharge(e, is)/(float)max));
	}
	/*
	public void tryChargeFromPlayer(ItemStack is, EntityPlayer ep) {
		if (is.stackTagCompound == null || !is.stackTagCompound.getBoolean("bufferlinked"))
			return;
		if (this.getCharge(is) >= this.getItem(is).getMaxCharge()/2)
			return;
		float extr = this.getItem(is).getPlayerBufferExtractionValue(is);
		if (extr > 0) {
			CrystalElement ec = this.getItem(is).getColor(is);
			int get = PlayerElementBuffer.instance.getPlayerContent(ep, ec);
			if (get > 0) {
				int add = this.addCharge(is, (int)(get*extr));
				if (add > 0)
					PlayerElementBuffer.instance.removeFromPlayer(ep, ec, Math.max(1, (int)(add/extr)));
			}
		}
	}
	 */
	private PoweredItem getItem(ItemStack is) {
		return (PoweredItem)is.getItem();
	}

	public final int getCharge(CrystalElement e, ItemStack is) {
		if (is.stackTagCompound == null)
			return 0;
		if (is.stackTagCompound.hasKey("chargeComplex"))
			return ElementTagCompound.createFromNBT(is.stackTagCompound.getCompoundTag("chargeComplex")).getValue(e);
		return is.stackTagCompound.getInteger("charge");
	}

	public boolean tickItem(EntityItem ei) {
		ItemStack is = ei.getEntityItem();
		PoweredItem pi = this.getItem(is);
		EnumSet<CrystalElement> set = pi.isMultiColor() ? EnumSet.allOf(CrystalElement.class) : EnumSet.of(pi.getColor(is));
		for (CrystalElement e : set) {
			if (!pi.acceptsColor(is, e))
				continue;
			int charge = this.getCharge(e, is);
			if (!ei.worldObj.isRemote) {
				if (charge < pi.getMaxCharge()) {
					WorldLocation loc = new WorldLocation(ei);
					TemporaryCrystalReceiver r = new TemporaryCrystalReceiver(loc, 0, CHARGE_RANGE, 0.0625, ResearchLevel.ENDGAME);
					r.addColorRestriction(e);
					int amt = this.getChargeRate(e, is);
					//CrystalSource s = CrystalNetworker.instance.findSourceWithX(r, e, amt, range, true);
					CrystalSource s = CrystalNetworker.instance.getNearestTileOfType(r, CrystalSource.class, CHARGE_RANGE);
					if (s != null && s.isConductingElement(e)) {
						float rate = s.getDroppedItemChargeRate(is);
						if (rate > 0) {
							amt *= rate;
							s.drain(e, amt*4);
							amt = this.scaleChargeRate(amt, ei, is, s, loc);
							this.addCharge(is, e, amt);
							ReikaPacketHelper.sendEntitySyncPacket(DragonAPIInit.packetChannel, ei, 32);
							//ReikaJavaLibrary.pConsole(this.getCharge(is)+" (+"+this.getChargeRate(is)+", f="+(this.getCharge(is)/(float)MAX_CHARGE));
						}
					}
					r.destroy();
				}
			}
			else {
				if (charge > 0) {
					pi.doChargeFX(ei, e, charge);
				}
			}
		}
		return false;
	}

	private int scaleChargeRate(int amt, EntityItem ei, ItemStack is, CrystalSource s, WorldLocation loc) {
		if (s instanceof TileEntityCrystalPylon) {
			amt *= 1.25; //25% boost
			if (((TileEntityCrystalPylon)s).isEnhanced())
				amt *= 1.6; //net 2x
		}
		if (loc.getBlock() == ChromaBlocks.CHROMA.getBlockInstance() && loc.getBlockMetadata() == 0)
			amt *= 1.25;
		if (TileEntityAuraPoint.isPointWithin(loc.getWorld(), loc.xCoord, loc.yCoord, loc.zCoord, 256))
			amt *= 2;
		return amt;
	}

	@SideOnly(Side.CLIENT)
	public void renderItemAux(RenderItem ri, ItemStack is, ItemRenderType type) {
		if (type == ItemRenderType.INVENTORY && (GuiScreen.isShiftKeyDown() || RenderItemInSlotEvent.isRenderingStackHovered(is))) {
			ReikaTextureHelper.bindTerrainTexture();
			PoweredItem pi = this.getItem(is);
			EnumSet<CrystalElement> set = pi.isMultiColor() ? EnumSet.allOf(CrystalElement.class) : EnumSet.of(pi.getColor(is));
			set.removeIf(e -> !pi.acceptsColor(is, e));
			ArrayList<CrystalElement> li = new ArrayList(set);
			CrystalElement e = li.get((int)((System.currentTimeMillis()/1000)%li.size()));
			GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
			GL11.glPushMatrix();
			GL11.glColor4f(1, 1, 1, 1);
			GL11.glEnable(GL11.GL_BLEND);
			BlendMode.DEFAULT.apply();
			GL11.glDisable(GL11.GL_LIGHTING);
			double sc = 0.5;
			if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL))
				sc = 1;
			GL11.glScaled(sc, sc, sc);
			GL11.glTranslated(0.5/sc, 0, 0);
			if (Keyboard.isKeyDown(Keyboard.KEY_LCONTROL))
				GL11.glTranslated(0, -0.5, 0);
			ReikaTextureHelper.bindTexture(ChromatiCraft.class, "Textures/infoicons.png");
			double u = 0.0625*6;
			double v = 0;
			double s = 0.0625;
			Tessellator v5 = Tessellator.instance;
			double z = 50;
			//float f = 1+(float)(0.5F*Math.sin(System.currentTimeMillis()/10000D));
			//int c = ReikaColorAPI.getColorWithBrightnessMultiplier(e.getColor(), f);
			int c = e.getColor();
			int c1 = ReikaColorAPI.mixColors(c, 0xffffff, 0.65F);
			int c2 = e == CrystalElement.BLACK ? c1 : ReikaColorAPI.mixColors(c, 0x000000, 0.75F);
			ColorBlendList cbl = new ColorBlendList(10, c, c2, c, c1);
			v5.startDrawingQuads();
			v5.addVertexWithUV(0, 0, z, u, v+s);
			v5.addVertexWithUV(1, 0, z, u+s, v+s);
			v5.addVertexWithUV(1, 1, z, u+s, v);
			v5.addVertexWithUV(0, 1, z, u, v);

			v5.setColorOpaque_I(cbl.getColor(System.currentTimeMillis()/40D));
			v5.addVertexWithUV(0, 0, z, u+s, v+s);
			v5.addVertexWithUV(1, 0, z, u+s*2, v+s);
			v5.addVertexWithUV(1, 1, z, u+s*2, v);
			v5.addVertexWithUV(0, 1, z, u+s, v);
			v5.draw();

			ReikaTextureHelper.bindTerrainTexture();
			IIcon ico = e.getFaceRune();
			u = ico.getMinU();
			double du = ico.getMaxU();
			v = ico.getMinV();
			double dv = ico.getMaxV();
			double x = 0.5/sc;
			v5.startDrawingQuads();
			v5.addVertexWithUV(0-x, 0, z, u, dv);
			v5.addVertexWithUV(1-x, 0, z, du, dv);
			v5.addVertexWithUV(1-x, 1, z, du, v);
			v5.addVertexWithUV(0-x, 1, z, u, v);
			v5.draw();

			GL11.glPopMatrix();
			GL11.glPopAttrib();
		}
	}

	public static class EntityChargingTool extends EntityItem implements ChunkLoadingEntity {

		private boolean needsLoad = true;

		public EntityChargingTool(World world) {
			super(world);
		}

		public EntityChargingTool(World world, EntityItem e, ItemStack is) {
			super(world, e.posX, e.posY, e.posZ, is);
			delayBeforeCanPickup = e.delayBeforeCanPickup;
			motionX = e.motionX;
			motionY = e.motionY;
			motionZ = e.motionZ;
			velocityChanged = true;
		}

		public EntityChargingTool(World world, double posX, double posY, double posZ, ItemStack is) {
			super(world, posX, posY, posZ, is);
		}

		@Override
		public void setAgeToCreativeDespawnTime() {

		}

		@Override
		public void onUpdate() {
			super.onUpdate();
			//ReikaJavaLibrary.pConsole("Ticking age "+age+" for "+this);
			//worldObj.newExplosion(this, posX, posY, posZ, 8, true, true);
			if (needsLoad) {
				ChunkManager.instance.loadChunks(this);
				needsLoad = false;
			}
		}

		@Override
		public boolean isInRangeToRenderDist(double distsq) {
			return true;
		}

		@Override
		public Collection<ChunkCoordIntPair> getChunksToLoad() {
			return ChunkManager.instance.getChunkSquare(MathHelper.floor_double(posX), MathHelper.floor_double(posZ), CHARGE_RANGE/16);
			//return ChunkManager.instance.getChunk(this);
		}

		@Override
		public void setDead() {
			this.onDestroy();
			super.setDead();
		}

		@Override
		public void onDestroy() {
			ChunkManager.instance.unloadChunks(this);
		}

	}

}
