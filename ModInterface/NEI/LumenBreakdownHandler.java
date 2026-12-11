/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.ModInterface.NEI;

import java.awt.Rectangle;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.Auxiliary.ChromaStacks;
import Reika.ChromatiCraft.GUI.Tile.Inventory.GuiItemFabricator;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.ModInterface.NEI.NEIChromaConfig.ElementTagRecipe;
import Reika.ChromatiCraft.Registry.CrystalElement;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.Java.ReikaGLHelper.BlendMode;
import Reika.DragonAPI.Libraries.MathSci.ReikaEngLibrary;
import Reika.DragonAPI.Libraries.MathSci.ReikaMathLibrary;
import Reika.DragonAPI.Libraries.Registry.ReikaItemHelper;
import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;
import Reika.DragonAPI.Libraries.Rendering.ReikaGuiAPI;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

public abstract class LumenBreakdownHandler extends TemplateRecipeHandler {

	protected class LumenBreakdownRecipe extends CachedRecipe implements ElementTagRecipe {

		private final ItemStack item;
		private final ElementTagCompound cost;

		public LumenBreakdownRecipe(ItemStack out, ElementTagCompound tag) {
			item = ReikaItemHelper.getSizedItemStack(out, 1);
			cost = tag;
		}

		@Override
		public final PositionedStack getResult() {
			return new PositionedStack(item, 73, 59);
		}

		@Override
		public final PositionedStack getIngredient() {
			return null;//new PositionedStack(this.getInputShard(), 74, 6);
		}

		@Override
		public final List<PositionedStack> getOtherStacks() {
			ArrayList<PositionedStack> stacks = new ArrayList<PositionedStack>();
			return stacks;
		}

		@Override
		public final ItemStack getItem() {
			return item.copy();
		}

		@Override
		public final ElementTagCompound getTag() {
			return cost.copy();
		}

		protected int getInnerColor() {
			return 0xffffff;
		}

		public int getOuterColor() {
			return 0x6a6a6a;
		}
	}

	@Override
	public final String getGuiTexture() {
		return "/Reika/ChromatiCraft/Textures/GUIs/itemvalue.png";
	}

	@Override
	public final void drawBackground(int recipe) {
		GL11.glColor4f(1, 1, 1, 1);
		ReikaTextureHelper.bindTexture(ChromatiCraft.class, this.getGuiTexture());
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		//ReikaGuiAPI.instance.drawTexturedModalRectWithDepth(0, 0, 5, 11, 166, 172, ReikaGuiAPI.NEI_DEPTH);
		this.drawExtras(recipe);
	}

	@Override
	public final void drawForeground(int recipe) {
		GL11.glColor4f(1, 1, 1, 1);
		GL11.glDisable(GL11.GL_LIGHTING);
		ReikaTextureHelper.bindTexture(ChromatiCraft.class, this.getGuiTexture());
	}

	@Override
	public final void loadTransferRects() {
		transferRects.add(new RecipeTransferRect(new Rectangle(32, -12, 105, 10), this.getRectID())); //put over title bar because will conflict with the main UI
	}

	protected abstract String getRectID();

	protected abstract void loadAllRecipes(boolean isCraftingType);

	@Override
	public final void loadCraftingRecipes(String outputId, Object... results) {
		if (outputId != null && outputId.equals(this.getRectID())) {
			this.loadAllRecipes(true);
			Collections.sort(arecipes, NEIChromaConfig.elementRecipeSorter);
		}
		super.loadCraftingRecipes(outputId, results);
	}

	@Override
	public final void loadUsageRecipes(String inputId, Object... ingredients) {
		if (inputId != null && inputId.equals(this.getRectID())) {
			this.loadAllRecipes(false);
			Collections.sort(arecipes, NEIChromaConfig.elementRecipeSorter);
		}
		super.loadUsageRecipes(inputId, ingredients);
	}

	@Override
	public final Class<? extends GuiContainer> getGuiClass()
	{
		return GuiItemFabricator.class; //pairing to a specific class would be invalid, and also breaks the ability to actually *use* the fab UI
	}

	@Override
	public final int recipiesPerPage() {
		return 1;
	}

	@Override
	public final void drawExtras(int recipe) {
		LumenBreakdownRecipe fr = (LumenBreakdownRecipe)arecipes.get(recipe);
		if (fr == null)
			return;
		if (fr.cost == null) {
			throw new IllegalStateException(this.getRecipeName()+" recipe "+fr.item+" has null cost?!");
		}
		ElementTagCompound tag = fr.cost;
		if (ReikaItemHelper.matchStacks(fr.item, ChromaStacks.glowcavedust)) {
			int lim = tag.getMaximumValue()*30;
			tag = new ElementTagCompound();
			for (CrystalElement e : fr.cost.elementSet()) {
				int amt = (int)(lim/2+(lim/2+1)*Math.sin(System.identityHashCode(e)*System.identityHashCode(fr)+System.currentTimeMillis()/1800D));
				tag.addTag(e, amt);
			}
		}
		double r = 60-6;
		double ox = 81;
		double oy = 70-2;
		double ir = 12;
		double o = 2;
		double max = Math.log(tag.getMaximumValue()+o);

		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glShadeModel(GL11.GL_SMOOTH);
		GL11.glEnable(GL11.GL_BLEND);
		GL11.glEnable(GL11.GL_LINE_SMOOTH);

		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);

		GL11.glDisable(GL11.GL_TEXTURE_2D);

		Tessellator.instance.startDrawingQuads();
		Tessellator.instance.setColorOpaque_I(0x202020);
		Tessellator.instance.addVertex(-2, 133, 0);
		Tessellator.instance.addVertex(168, 133, 0);
		Tessellator.instance.addVertex(168, 0, 0);
		Tessellator.instance.addVertex(-2, 0, 0);
		Tessellator.instance.draw();

		GL11.glLineWidth(1.33F);
		Tessellator.instance.startDrawing(GL11.GL_LINES);
		Tessellator.instance.setColorOpaque_I(/*!fr.output ? */0x535353/* : 0x303030*/);
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[i];
			double a = Math.toRadians(e.ordinal()*22.5-90);
			double dx = ox+(r*Math.cos(a));
			double dy = oy+(r*Math.sin(a));
			double dx2 = ox+(r*Math.cos(a+Math.toRadians(22.5)));
			double dy2 = oy+(r*Math.sin(a+Math.toRadians(22.5)));
			Tessellator.instance.addVertex(ox, oy, 0);
			Tessellator.instance.addVertex(dx, dy, 0);

			Tessellator.instance.addVertex(dx, dy, 0);
			Tessellator.instance.addVertex(dx2, dy2, 0);
		}
		Tessellator.instance.draw();

		GL11.glColor4f(1, 1, 1, 1);
		double er2 = Math.max(ir, (r*Math.log(tag.getValue(CrystalElement.BLACK)+o)/max));
		Tessellator.instance.startDrawing(GL11.GL_TRIANGLE_FAN);
		Tessellator.instance.setColorOpaque_I(fr.getInnerColor());
		Tessellator.instance.addVertex(ox, oy, 0);
		Tessellator.instance.setColorOpaque_I(fr.getOuterColor());
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[15-i];
			double val = Math.log(tag.getValue(e)+o);
			double a = Math.toRadians(e.ordinal()*22.5-90);
			double er = Math.max(ir, r*val/max);
			double dx = ox+er*Math.cos(a);
			double dy = oy+er*Math.sin(a);
			Tessellator.instance.setBrightness(240);
			if (i == 0) {
				Tessellator.instance.addVertex(ox, oy-er2, 0);
			}
			Tessellator.instance.addVertex(dx, dy, 0);
		}
		Tessellator.instance.draw();

		GL11.glLineWidth(2.5F);
		Tessellator.instance.startDrawing(GL11.GL_LINE_LOOP);
		Tessellator.instance.setColorOpaque_I(0);
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[i];
			double val = Math.log(tag.getValue(e)+o);
			double a = Math.toRadians(e.ordinal()*22.5-90);
			double er = Math.max(ir, r*val/max);
			double dx = ox+er*Math.cos(a);
			double dy = oy+er*Math.sin(a);
			Tessellator.instance.setColorOpaque_I(e.getColor());
			Tessellator.instance.addVertex(dx, dy, 0);
		}
		Tessellator.instance.draw();

		GL11.glPopAttrib();

		int s = 8;
		double r2 = r+0.75*s;
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[i];
			double val = Math.log(tag.getValue(e)+o);
			double a = Math.toRadians(e.ordinal()*22.5-90);
			int dx = (int)(ox+r2*Math.cos(a))-s/2;
			int dy = (int)(oy+r2*Math.sin(a))-s/2;
			Tessellator.instance.setColorOpaque_I(e.getColor());
			Tessellator.instance.addVertex(dx, dy, 0);
			IIcon ico = e.getGlowRune();
			GL11.glColor4f(1, 1, 1, 1);
			ReikaTextureHelper.bindTerrainTexture();
			BlendMode.ADDITIVEDARK.apply();
			ReikaGuiAPI.instance.drawTexturedModelRectFromIcon(dx, dy, ico, s, s);
			BlendMode.DEFAULT.apply();

			FontRenderer fnr = Minecraft.getMinecraft().fontRenderer;
			if (tag.getValue(e) > 0) {
				int c = ReikaColorAPI.mixColors(e.getColor(), 0xffffff, 0.5F);
				int amt = tag.getValue(e);
				double sc = 0.5;
				String sg = String.format("%s%s", new DecimalFormat("0.###").format(ReikaMathLibrary.getThousandBase(amt)), ReikaEngLibrary.getSIPrefix(amt));
				double tx = dx > ox ? dx+9 : dx-fnr.getStringWidth(sg)*sc;
				double ty = dy+1D+(1D-1D/fnr.FONT_HEIGHT)*(fnr.FONT_HEIGHT*0.125);
				GL11.glPushMatrix();
				GL11.glScaled(sc, sc, sc);
				fnr.drawString(sg, (int)(tx/sc), (int)(ty/sc), c);
				GL11.glPopMatrix();
			}
		}
		GL11.glPopAttrib();
	}

}
