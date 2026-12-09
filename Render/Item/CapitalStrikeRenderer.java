package Reika.ChromatiCraft.Render.Item;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.IItemRenderer;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.Items.Tools.Powered.ItemCapitalStrike;
import Reika.ChromatiCraft.Magic.ToolChargingSystem;
import Reika.ChromatiCraft.Models.ModelCapitalStrike;
import Reika.DragonAPI.Auxiliary.ReikaSpriteSheets;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.Rendering.ReikaGuiAPI;
import Reika.DragonAPI.Libraries.Rendering.ReikaRenderHelper;

public class CapitalStrikeRenderer implements IItemRenderer {

	private final ModelCapitalStrike model = new ModelCapitalStrike("TCN/CapitalStrike.obj");

	private static final double ROTOR_ACCEL = 0.5;
	private static final double ROTOR_MAX_SPEED = 90;
	private static final double ROTOR_DECEL_TICKS = 40;

	public boolean handleRenderType(ItemStack item, IItemRenderer.ItemRenderType type) {
		return true;
	}

	public boolean shouldUseRenderHelper(IItemRenderer.ItemRenderType type, ItemStack item, IItemRenderer.ItemRendererHelper helper) {
		return helper != IItemRenderer.ItemRendererHelper.BLOCK_3D;
	}

	public void renderItem(IItemRenderer.ItemRenderType type, ItemStack is, Object... data) {
		ItemCapitalStrike item = (ItemCapitalStrike)is.getItem();
		ItemRenderer ir = RenderManager.instance.itemRenderer;
		EntityLivingBase holder = null;
		if (type == IItemRenderer.ItemRenderType.EQUIPPED || type == IItemRenderer.ItemRenderType.EQUIPPED_FIRST_PERSON)
			holder = (EntityLivingBase)data[1];
		GL11.glPushMatrix();
		boolean fakeOn = type == IItemRenderer.ItemRenderType.ENTITY;// || type == IItemRenderer.ItemRenderType.INVENTORY;
		float t = 0;
		EntityPlayer ep = null;
		float ptick = ReikaRenderHelper.getPartialTickTime();
		if (holder instanceof EntityPlayer) {
			ep = (EntityPlayer)holder;
			if (ep.getItemInUse() != null)
				t = ep.getItemInUseDuration() + ptick;
		}
		float lighting = 1;
		switch(type) {
			case ENTITY:
				GL11.glTranslated(0, 1, -0.25);
				break;
			case EQUIPPED:
				GL11.glRotated(60, 0, 1, 0);
				GL11.glRotated(15, 1, 0, 0);
				GL11.glRotated(-10, 0, 0, 1);
				GL11.glTranslated(-1, 0.25, 0.5);
				GL11.glScaled(2, 2, 2);
				break;
			case EQUIPPED_FIRST_PERSON:
				GL11.glRotated(140, 0, 1, 0);
				GL11.glRotated(-10, 1, 0, 0);
				GL11.glTranslated(0.57, 1.875, -1.11);
				GL11.glScaled(0.5, 0.5, 0.5);
				break;
			case INVENTORY:
				lighting = 0;
				GL11.glTranslated(0.4, 0.4, 0);
				GL11.glScaled(2, 2, 2);
				break;
			default:
				break;
		}
		float recoil = 0;
		int chargeTime = item.getChargeTime(is);
		float tf = Math.min(1, t/chargeTime);
		float fold = type == IItemRenderer.ItemRenderType.INVENTORY ? 1 : Math.min(1, tf*2);
		float cor = item.getCorruptionLevel(is);
		if (ep != null && tf <= 0) {
			int dt = item.getTicksSinceLastUsed();
			if (dt > 0 && cor < 0.5) {
				float maxFrac = item.getChargeLevelAtLastStop()/(float)chargeTime;
				if (dt > 0 && dt < 25 && maxFrac >= 0.5)
					recoil = maxFrac*(dt <= 4 ? (dt-1)/4F : (float)ReikaMathLibrary.linterpolate(dt, 4, 25, 1, 0, true));
				if (dt > 0 && dt < 4) {
					float maxfold = Math.min(1, maxFrac*2);
					fold = Math.max(fold, maxfold*(1-dt/4F));
				}
			}
		}
		ReikaTextureHelper.bindTexture(ChromatiCraft.class, "Textures/Items/CapitalStrike.png");
		model.drawStator(fakeOn ? 1 : tf, fakeOn ? 1 : fold, lighting, cor);

		double ang = getBarrelRotation(t, item.getChargeLevelAtLastStop(), item.getTicksSinceLastUsed());

		model.drawRotors(tf, fakeOn ? /*(System.currentTimeMillis()*0.2)%360D*/1 : ang);
		model.drawCore(fakeOn ? 0 : tf, recoil);
		if (type == ItemRenderType.INVENTORY) {
			if (is.stackTagCompound == null || !is.stackTagCompound.getBoolean("tooltip")) {
				ReikaSpriteSheets.prepareInvRender();
				double s = 0.5;
				GL11.glScaled(s, s, s);
				GL11.glTranslated(0.3125, 0.375, 0);
				ToolChargingSystem.instance.renderItemAux(ReikaGuiAPI.itemRenderer, is, type);
			}
		}
		GL11.glPopMatrix();
	}

	public static double getNetRotation(EntityPlayer ep) {
		return getBarrelRotation(ep.getItemInUseDuration() + ReikaRenderHelper.getPartialTickTime(), ItemCapitalStrike.getChargeLevelAtLastStop(), ItemCapitalStrike.getTicksSinceLastUsed());
	}

	private static double getNetRotation(double t, double da, double max) {
		if (t <= 0)
			return 0;
		double tmax = max / da;
		double half = 0.5*da;
		return t <= tmax ? half * t * t : half * tmax * tmax + (max * (t - tmax));
	}

	private static double getBarrelRotation(double chargeTicks, int peakChargeTicks, int ticksSinceLastUse) {
		if (chargeTicks > 0)
			return getNetRotation(chargeTicks, ROTOR_ACCEL, ROTOR_MAX_SPEED);

		if (peakChargeTicks <= 0)
			return 0;

		double startAngle = getNetRotation(peakChargeTicks, ROTOR_ACCEL, ROTOR_MAX_SPEED);
		double v0 = Math.min(ROTOR_ACCEL * peakChargeTicks, ROTOR_MAX_SPEED);
		double c1 = v0 * ROTOR_DECEL_TICKS;

		double minMonotonicTarget = Math.ceil((startAngle + c1 / 3) / 360) * 360;
		double next360 = (Math.floor(startAngle / 360) + 1) * 360;
		double naturalEnd = startAngle + 0.5 * v0 * ROTOR_DECEL_TICKS;

		double targetAngle = Math.max(Math.max(next360, minMonotonicTarget), Math.round(naturalEnd / 360) * 360);

		double u = Math.max(0, ticksSinceLastUse);
		if (u >= ROTOR_DECEL_TICKS)
			return targetAngle;

		double deltaTheta = targetAngle - startAngle;
		double s = u / ROTOR_DECEL_TICKS;

		double c2 = 3 * deltaTheta - 2 * c1;
		double c3 = c1 - 2 * deltaTheta;

		return startAngle + (c1 * s) + (c2 * s * s) + (c3 * s * s * s);
	}
}