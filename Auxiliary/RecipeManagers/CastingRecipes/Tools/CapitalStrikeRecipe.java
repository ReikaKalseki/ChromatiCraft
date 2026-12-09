/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Auxiliary.RecipeManagers.CastingRecipes.Tools;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;

import Reika.ChromatiCraft.Auxiliary.ChromaStacks;
import Reika.ChromatiCraft.Auxiliary.RecipeManagers.CastingRecipe.PylonCastingRecipe;
import Reika.ChromatiCraft.Block.Worldgen.BlockStructureShield.BlockType;
import Reika.ChromatiCraft.Items.Tools.Powered.ItemCapitalStrike;
import Reika.ChromatiCraft.Registry.ChromaBlocks;
import Reika.ChromatiCraft.Registry.CrystalElement;


public class CapitalStrikeRecipe extends PylonCastingRecipe {

	public CapitalStrikeRecipe(ItemStack out, ItemStack main) {
		super(out, main);

		this.addAuxItem(ChromaStacks.focusDust, 0, -2);
		this.addAuxItem(ChromaStacks.focusDust, -2, 2);
		this.addAuxItem(ChromaStacks.focusDust, 2, 2);

		this.addAuxItem(ChromaStacks.chromaIngot, 0, -4);
		this.addAuxItem(ChromaStacks.chromaIngot, 0, 4);

		this.addAuxItem(ChromaBlocks.STRUCTSHIELD.getStackOfMetadata(BlockType.STONE.ordinal()), -2, -2);
		this.addAuxItem(ChromaBlocks.STRUCTSHIELD.getStackOfMetadata(BlockType.STONE.ordinal()), 2, -2);
		this.addAuxItem(ChromaBlocks.STRUCTSHIELD.getStackOfMetadata(BlockType.STONE.ordinal()), 0, 2);

		this.addAuxItem(ChromaStacks.resocrystal, 2, 0);
		this.addAuxItem(ChromaStacks.resocrystal, -2, 0);

		this.addAuxItem(ChromaStacks.conductiveIngot, 4, 0);
		this.addAuxItem(ChromaStacks.conductiveIngot, -4, 0);
		this.addAuxItem(ChromaStacks.iridChunk, -4, -2);
		this.addAuxItem(ChromaStacks.iridChunk, -4, 2);
		this.addAuxItem(ChromaStacks.iridChunk, 4, -2);
		this.addAuxItem(ChromaStacks.iridChunk, 4, 2);
		this.addAuxItem(ChromaStacks.iridChunk, -2, -4);
		this.addAuxItem(ChromaStacks.iridChunk, -2, 4);
		this.addAuxItem(ChromaStacks.iridChunk, 2, -4);
		this.addAuxItem(ChromaStacks.iridChunk, 2, 4);
		this.addAuxItem(Blocks.obsidian, 4, -4);
		this.addAuxItem(Blocks.obsidian, -4, -4);
		this.addAuxItem(Blocks.obsidian, 4, 4);
		this.addAuxItem(Blocks.obsidian, -4, 4);

		this.addAuraRequirement(ItemCapitalStrike.getFireCost(false).scale(20));
		this.addAuraRequirement(CrystalElement.BLACK, 40000);
	}

}
