/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Magic.Lore;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Random;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.Tessellator;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.DragonAPI.IO.ReikaImageLoader;
import Reika.DragonAPI.Libraries.IO.ReikaTextureHelper;
import Reika.DragonAPI.Libraries.Java.ReikaGLHelper.BlendMode;
import Reika.DragonAPI.Libraries.Rendering.ReikaColorAPI;
import Reika.DragonAPI.Libraries.Rendering.ReikaGuiAPI;
import Reika.DragonAPI.Libraries.Rendering.ReikaRenderHelper;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class LoreScriptRenderer {

	public static final LoreScriptRenderer instance = new LoreScriptRenderer();

	public static final int CHAR_WIDTH = 10;
	public static final int CHAR_SPACING = -2;

	private final String texture = "Textures/precursorgrid.png";
	private final BufferedImage fontData;
	private final HashMap<Character, Integer> characters = new HashMap();

	private int textColor;
	private int spaceColor;
	private int lineColor;

	private LoreScriptRenderer() {
		int k = 0;
		for (int i = 0; i < 26; i++) {
			char c = (char)('a'+i);
			characters.put(c, k);
			k++;
		}
		for (int i = 0; i < 5; i++) {
			char c = (char)('0'+i);
			characters.put(c, k);
			k++;
		}
		characters.put('.', k+1);
		for (int i = 0; i < 26; i++) {
			char c = (char)('A'+i);
			characters.put(c, k);
			k++;
		}
		for (int i = 5; i < 10; i++) {
			char c = (char)('0'+i);
			characters.put(c, k);
			k++;
		}
		characters.put('?', k+2);

		BufferedImage raw = ReikaImageLoader.readImage(ChromatiCraft.class, texture, null);
		int[] offsets = new int[] {0, 8, 16};
		int w = raw.getWidth();
		int h = raw.getHeight();
		Random rand = new Random();
		long seed = 0;
		for (int i = 0; i < 64; i++) {
			int rgb = raw.getRGB(i, 0);
			int c = 0;
			if (ReikaColorAPI.getRed(rgb) > 127)
				c++;
			if (ReikaColorAPI.getGreen(rgb) > 127)
				c++;
			if (ReikaColorAPI.getBlue(rgb) > 127)
				c++;
			if (c%2 == 1) {
				seed |= (1L << i);
			}
		}
		int w2 = w;
		int h2 = (h-1)*2;
		boolean[] flags = new boolean[w2*h2];
		rand.setSeed(seed);
		rand.nextBoolean();
		rand.nextBoolean();
		for (int di = 1; di < h; di++) {
			int i = di-1;
			for (k = 0; k < w; k++) {
				int rgb = raw.getRGB(k, di);
				int[] parts = new int[] {ReikaColorAPI.getBlue(rgb), ReikaColorAPI.getGreen(rgb), ReikaColorAPI.getRed(rgb)};
				int idx = (i*w2+k)*2;
				int offsetCycle = Math.abs(rand.nextInt());
				flags[idx] = parts[(offsetCycle)%3] > 127;
				flags[idx+1] = parts[(offsetCycle+1)%3] > 127;
			}
		}
		fontData = new BufferedImage(w2, h2, BufferedImage.TYPE_INT_ARGB);
		for (int i = 0; i < h2; i++) {
			for (k = 0; k < w2; k++) {
				fontData.setRGB(k, i, flags[i*w2+k] ? 0xffffffff : 0x0);
			}
		}
	}

	public void startRendering(boolean additive, int color) {
		ReikaTextureHelper.bindBufferedImageTexture(fontData);
		GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
		GL11.glDisable(GL11.GL_LIGHTING);
		ReikaRenderHelper.disableEntityLighting();
		GL11.glEnable(GL11.GL_BLEND);
		if (additive)
			BlendMode.ADDITIVEDARK.apply();
		else
			BlendMode.DEFAULT.apply();
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GL11.glEnable(GL11.GL_ALPHA_TEST);
		GL11.glAlphaFunc(GL11.GL_GREATER, 1/255F);
		int alpha = ReikaColorAPI.getAlpha(color);
		if (alpha <= 0)
			alpha = 255;
		Tessellator.instance.startDrawingQuads();
		Tessellator.instance.setColorRGBA_I(color, alpha);
		textColor = color;
		spaceColor = additive ? ((alpha << 24) | ReikaColorAPI.getColorWithBrightnessMultiplier(color, 0.375F)) : ReikaColorAPI.getColorWithAlpha(color, 0.375F*alpha);
		lineColor = additive ? ((alpha << 24) | ReikaColorAPI.getColorWithBrightnessMultiplier(color, 0.5F)) : ReikaColorAPI.getColorWithAlpha(color, 0.5F*alpha);
		Tessellator.instance.setBrightness(240);
	}

	public void stopRendering() {
		Tessellator.instance.draw();
		GL11.glPopAttrib();
	}

	/** Does not call start or stop rendering! */
	public void renderCharacter(char c, double x, double y, boolean flipVertical) {
		if (c == ' ')
			return;
		if (!characters.containsKey(c)) {
			throw new IllegalArgumentException("Cannot render char '"+c+"'!");
		}
		int idx = characters.get(c);
		double u = (idx%8)/8D;
		double v = (idx/8)/8D;
		double du = u+1/8D;
		double dv = v+1/8D;
		if (flipVertical) {
			y += 1.1;
		}
		double y1 = flipVertical ? y+CHAR_WIDTH : y;
		double y2 = flipVertical ? y : y+CHAR_WIDTH;

		Tessellator.instance.addVertexWithUV(x,				y2,	0, u, dv);
		Tessellator.instance.addVertexWithUV(x+CHAR_WIDTH,	y2,	0, du, dv);
		Tessellator.instance.addVertexWithUV(x+CHAR_WIDTH,	y1,	0, du, v);
		Tessellator.instance.addVertexWithUV(x,				y1,	0, u, v);
	}

	public void renderLine(String s, double x, double y, double width, boolean flipVertical) {
		String[] parts = s.split(" ");
		if (parts.length <= 1) {
			this.renderString(s, x, y, flipVertical);
		}
		else {
			double dx = x;
			int chars = 0;
			for (int i = 0; i < parts.length; i++) {
				chars += parts[i].length();
			}
			double sp = (width-chars*(CHAR_WIDTH+CHAR_SPACING))/(parts.length-1);
			for (int i = 0; i < parts.length; i++) {
				this.renderString(parts[i], dx, y, flipVertical);
				double dxp = dx;
				dx -= (CHAR_WIDTH+CHAR_SPACING)*parts[i].length();
				dx -= sp;
				if (i != parts.length-1) {
					float f = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
					GL11.glLineWidth(4/*5*4/5*//*12*/);
					//ReikaGuiAPI.instance.drawRectFrame((int)dx+CHAR_WIDTH+1, (int)y+2, (int)sp-1, CHAR_WIDTH-3, 0xff000000);
					double dx2 = dx+CHAR_WIDTH+0.5;
					double dy2 = y+4;
					int h = CHAR_WIDTH-3;
					GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
					/*
					for (int dw = 0; dw < sp-2; dw += 4) {
						ReikaGuiAPI.instance.drawLine(dx2+dw, dy2, dx2+dw, dy2+h, 0xff000000);
					}
					 */
					ReikaGuiAPI.instance.drawLine(dx2, dy2-1, dx2+sp-2, dy2-1, spaceColor);
					ReikaGuiAPI.instance.drawLine(dx2, dy2+h/2+1+0.225, dx2+sp-2, dy2+h/2+1+0.225, spaceColor);
					//ReikaGuiAPI.instance.drawLine_Double(dx2, dy2+h/4+0.5, dx2+sp-2, dy2+h/4+0.5, c);
					GL11.glPopAttrib();
					GL11.glLineWidth(f);
				}
			}
		}
		float f = GL11.glGetFloat(GL11.GL_LINE_WIDTH);
		GL11.glLineWidth(2);
		ReikaGuiAPI.instance.drawLine(x+CHAR_WIDTH, y+1.5, x-width+CHAR_WIDTH-0.5, y+1.5, lineColor);
		ReikaGuiAPI.instance.drawLine(x+CHAR_WIDTH, y-0.5+CHAR_WIDTH, x-width+CHAR_WIDTH-0.5, y-0.5+CHAR_WIDTH, lineColor);
		GL11.glLineWidth(f);
	}

	public void renderString(String s, double x, double y, boolean flipVertical) {
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			this.renderCharacter(c, x-(CHAR_WIDTH+CHAR_SPACING)*i, y, flipVertical);
		}
	}

}
