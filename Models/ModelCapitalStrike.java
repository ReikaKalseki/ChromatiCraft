package Reika.ChromatiCraft.Models;

import org.lwjgl.opengl.GL11;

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
		rotor[1] = this.getObject("RotorLeft");
		rotor[2] = this.getObject("RotorRight");
	}

	public void drawStator(double fold) {
		for (int i = 0; i < stator.length; i++) {
			GL11.glPushMatrix();
			GL11.glRotated((1-fold)*20*(i == 1 ? -1 : 1), 0, 1, 0);
			stator[i].render();
			GL11.glPopMatrix();
		}
	}

	public void drawRotors(double angle) {
		GL11.glPushMatrix();
		GL11.glRotated(angle, 0, 0, 1);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("angle", (float)angle);
		for (GroupObject g : rotor)
			g.render();
		GL11.glPopMatrix();
	}

	public void drawCore(float charge) {
		ChromaShaders.CAPITALSTRIKE.setIntensity(1);
		ChromaShaders.CAPITALSTRIKE.getShader().setField("charge", charge);
		ShaderRegistry.runShader(ChromaShaders.CAPITALSTRIKE.getShader());
		this.draw("Core", 240, 0xffffff);
		ShaderRegistry.completeShader();
	}

}
