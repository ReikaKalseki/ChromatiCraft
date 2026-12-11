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

import net.minecraft.item.ItemStack;

import Reika.ChromatiCraft.Auxiliary.RecipeManagers.FabricationRecipes;
import Reika.ChromatiCraft.Magic.ElementTagCompound;
import Reika.ChromatiCraft.TileEntity.Processing.TileEntityGlowFire;
import Reika.DragonAPI.Instantiable.Data.KeyedItemStack;

public class GlowFireHandler extends LumenBreakdownHandler {

	private class GlowFireRecipe extends LumenBreakdownRecipe {

		private final boolean output;

		public GlowFireRecipe(ItemStack out, ElementTagCompound tag, boolean output) {
			super(out, tag);
			this.output = output;
		}

		@Override
		public int getInnerColor() {
			return !output ? 0xffffff : 0x202020;
		}

		@Override
		public int getOuterColor() {
			return output ? 0xffffff : 0x6a6a6a;
		}
	}

	@Override
	public String getRecipeName() {
		return "Lumen Transmutation";
	}

	@Override
	protected String getRectID() {
		return "ccglowfire";
	}

	@Override
	protected void loadAllRecipes(boolean costs) {
		Collection<KeyedItemStack> li = costs ? FabricationRecipes.recipes().getFabricableItems() : FabricationRecipes.recipes().getConsumableItems();
		for (KeyedItemStack is : li) {
			ElementTagCompound tag = costs ? TileEntityGlowFire.getCost(is.getItemStack()) : TileEntityGlowFire.getDecompositionValue(is.getItemStack());
			if (tag != null)
				arecipes.add(new GlowFireRecipe(is.getItemStack(), tag, true));
		}
	}

	@Override
	public void loadCraftingRecipes(ItemStack result) {
		ElementTagCompound tag = TileEntityGlowFire.getCost(result);
		if (tag != null) {
			arecipes.add(new GlowFireRecipe(result, tag, false));
		}
	}

	@Override
	public void loadUsageRecipes(ItemStack ingredient) {
		ElementTagCompound tag = TileEntityGlowFire.getDecompositionValue(ingredient);
		if (tag != null) {
			arecipes.add(new GlowFireRecipe(ingredient, tag, true));
		}
	}

}
