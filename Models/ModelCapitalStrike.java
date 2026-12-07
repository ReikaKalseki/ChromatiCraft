package Reika.ChromatiCraft.Models;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraftforge.client.model.ModelFormatException;
import net.minecraftforge.client.model.obj.GroupObject;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.ChromatiCraft.Registry.ChromaShaders;
import Reika.DragonAPI.Base.ObjModelBase;
import Reika.DragonAPI.IO.Shaders.ShaderRegistry;


public class ModelCapitalStrike extends ObjModelBase {

	private final GroupObject[] stator = new GroupObject[2];
	private final GroupObject[] rotor = new GroupObject[3];

	public ModelCapitalStrike(String path) throws ModelFormatException {
		super("CapitalStrike", ChromatiCraft.class.getResourceAsStream(path));

		stator[0] = this.getObject("StatorLeft");
		stator[1] = this.getObject("StatorRight");
		rotor[0] = this.getObject("RotorTop");
		rotor[2] = this.getObject("RotorLeft");
		rotor[1] = this.getObject("RotorRight");
	}

	public void drawStator(float charge, float fold, float lightingFactor, float corruption) {
		ChromaShaders.CAPITALSTRIKE.setIntensity(1);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("charge", charge);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("lightingFactor", lightingFactor);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("corruption", corruption);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("phase", 0);
		ChromaShaders.CAPITALSTRIKE.getShader().setTextureUnit("bgl_LightMapTexture", OpenGlHelper.lightmapTexUnit);
		ShaderRegistry.runShader(ChromaShaders.CAPITALSTRIKE.getShader());
		for (int i = 0; i < stator.length; i++) {
			GL11.glPushMatrix();
			GL11.glRotatef((1-fold)*20*(i == 1 ? -1 : 1), 0, 1, 0);
			stator[i].render();
			GL11.glPopMatrix();
		}
		ShaderRegistry.completeShader();
	}

	public void drawRotors(float charge, double angle) {
		GL11.glPushMatrix();
		GL11.glRotated(angle, 0, 0, 1);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("angle", (float)angle);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("phase", 1);
		ShaderRegistry.runShader(ChromaShaders.CAPITALSTRIKE.getShader());
		double da = 0;
		for (GroupObject g : rotor) {
			GL11.glPushMatrix();
			GL11.glRotated(da, 0, 0, 1);
			GL11.glTranslated(0, Math.max(0, 0.04*(1-Math.max(0, charge-0.75)*4)), 0);
			GL11.glRotated(-da, 0, 0, 1);
			g.render();
			GL11.glPopMatrix();
			da += 120;
		}
		ShaderRegistry.completeShader();
		GL11.glPopMatrix();
	}

	public void drawCore(float charge, float recoil) {
		ChromaShaders.CAPITALSTRIKE.getShader().setField("phase", 2);
		ShaderRegistry.runShader(ChromaShaders.CAPITALSTRIKE.getShader());
		GL11.glPushMatrix();
		GL11.glTranslated(0, 0, -recoil*0.25);
		this.draw("Core", 240, 0xffffff);
		GL11.glPopMatrix();
		ShaderRegistry.completeShader();
	}

}
