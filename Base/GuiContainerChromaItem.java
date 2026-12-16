package Reika.ChromatiCraft.Base;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;

import Reika.ChromatiCraft.Registry.ChromaSounds;
import Reika.DragonAPI.Instantiable.GUI.CustomSoundGuiButton.CustomSoundGui;
import Reika.DragonAPI.Libraries.IO.ReikaSoundHelper;
import Reika.DragonAPI.Libraries.Rendering.ReikaRenderHelper;


public abstract class GuiContainerChromaItem extends GuiContainer implements CustomSoundGui {

	protected final EntityPlayer player;

	protected GuiContainerChromaItem(EntityPlayer ep, Container c) {
		super(c);
		player = ep;
	}

	@Override
	protected void func_146977_a(Slot slot) {
		super.func_146977_a(slot);
		ReikaRenderHelper.renderSlotDebug(slot);
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	public final void playButtonSound(GuiButton b) {
		ReikaSoundHelper.playClientSound(ChromaSounds.GUICLICK, player, 0.5F, 1);
	}

	public final void playHoverSound(GuiButton b) {
		ReikaSoundHelper.playClientSound(ChromaSounds.GUISEL, player, 0.8F, 1);
	}
}
