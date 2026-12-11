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

import java.util.Collection;

import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;

import Reika.ChromatiCraft.Auxiliary.RecipeManagers.FabricationRecipes;
import Reika.ChromatiCraft.Auxiliary.RecipeManagers.FabricationRecipes.FabricationRecipe;
import Reika.ChromatiCraft.Registry.ChromaTiles;
import Reika.ChromatiCraft.TileEntity.Acquisition.TileEntityItemFabricator;
import Reika.DragonAPI.Instantiable.Data.KeyedItemStack;

public class FabricatorHandler extends LumenBreakdownHandler {

	private class FabricationRecipeDisplay extends LumenBreakdownRecipe {

		private final FabricationRecipe recipe;

		public FabricationRecipeDisplay(FabricationRecipe r) {
			super(r.getItem(), r.getCost());
			recipe = r;
		}
	}

	@Override
	public String getRecipeName() {
		return ChromaTiles.FABRICATOR.getName();
	}

	@Override
	protected String getRectID() {
		return "ccfabric";
	}

	@Override
	protected void loadAllRecipes(boolean isCraftingType) {
		Collection<KeyedItemStack> li = FabricationRecipes.recipes().getFabricableItems();
		for (KeyedItemStack is : li) {
			FabricationRecipe f = FabricationRecipes.recipes().getItemRecipe(is.getItemStack());
			if (TileEntityItemFabricator.canMake(is.getItemStack()) && f.hasProgress(Minecraft.getMinecraft().thePlayer))
				arecipes.add(new FabricationRecipeDisplay(f));
		}
	}

	@Override
	public void loadCraftingRecipes(ItemStack result) {
		FabricationRecipe tag = FabricationRecipes.recipes().getItemRecipe(result);
		if (tag != null && TileEntityItemFabricator.canMake(result) && tag.hasProgress(Minecraft.getMinecraft().thePlayer)) {
			arecipes.add(new FabricationRecipeDisplay(tag));
		}
	}

	@Override
	public void loadUsageRecipes(ItemStack ingredient) {

	}
	/*
	@Override
	public void drawExtras(int recipe) {
		FontRenderer f = Minecraft.getMinecraft().fontRenderer;
		FabricationRecipeDisplay fr = (FabricationRecipeDisplay)arecipes.get(recipe);
		f.drawString(fr.recipe.getDisplay().getDisplayName(), 22, 9, 0xffffff);
		ItemStack is = fr.recipe.getDisplay();
		GL11.glPushMatrix();
		Proportionality<CrystalElement> p = fr.recipe.getCost().getProportionality();

		double r = 45;
		int dx = 83;
		int dy = 78;
		double zang = (System.identityHashCode(fr)+System.currentTimeMillis()/10D)%3600/10D;
		p.setGeometry(dx, dy, r, zang);
		p.render(CrystalElement.getColorMap());

		ReikaTextureHelper.bindTerrainTexture();
		double ba = zang;
		double ir = r*0.875;
		int si = 8;
		for (CrystalElement e : p.getElements()) {
			double ang = 360D*p.getFraction(e);
			double a = ba+ang/2D;
			double ix = dx+ir*Math.cos(Math.toRadians(a))-si/2;
			double iy = dy+ir*Math.sin(Math.toRadians(a))-si/2;
			if (p.getElements().size() == 1) {
				ix = dx;
				iy = dy;
			}
			//ReikaGuiAPI.instance.drawTexturedModelRectFromIcon(ix-si/2, iy-si/2, e.getOutlineRune(), si, si);
			Tessellator tessellator = Tessellator.instance;
			IIcon ico = e.getOutlineRune();
			tessellator.startDrawingQuads();
			tessellator.addVertexWithUV(ix, iy+si, 0, ico.getMinU(), ico.getMaxV());
			tessellator.addVertexWithUV(ix+si, iy+si, 0, ico.getMaxU(), ico.getMaxV());
			tessellator.addVertexWithUV(ix+si, iy, 0, ico.getMaxU(), ico.getMinV());
			tessellator.addVertexWithUV(ix, iy, 0, ico.getMinU(), ico.getMinV());
			tessellator.draw();
			ba += ang;
		}

		double s = 4;
		GL11.glScaled(s, s, s);
		ReikaGuiAPI.instance.drawItemStack(itemRender, is, (int)(51.875/s), (int)(45.25/s));
		GL11.glPopMatrix();*/
	/*
		for (int i = 0; i < 16; i++) {
			CrystalElement e = CrystalElement.elements[i];
			int dx = 3+(i/8)*84;
			int dy = 28+(i%8)*18;
			IIcon ico = e.getGlowRune();
			GL11.glColor4f(1, 1, 1, 1);
			ReikaTextureHelper.bindTerrainTexture();
			ReikaGuiAPI.instance.drawTexturedModelRectFromIcon(dx, dy, ico, 16, 16);
			int c = ReikaColorAPI.mixColors(e.getColor(), 0xffffff, 0.75F);
			f.drawString(String.valueOf(fr.recipe.getCost().getValue(e)), dx+24, dy+4, c);
		}*/
	/*
		int dy = -2;
		String s = "Progress:";
		f.drawString(s, -f.getStringWidth(s)-8, dy+18, 0xffffff);
		for (ProgressStage p : fr.recipe.getProgress()) {
			dy += 30;
			p.renderIcon(itemRender, Minecraft.getMinecraft().fontRenderer, -25, dy);
		}*//*

	}*/

}
