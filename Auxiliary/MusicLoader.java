/*******************************************************************************
 * @author Reika Kalseki
 *
 * Copyright 2017
 *
 * All rights reserved.
 * Distribution of the software in any form is only allowed with
 * explicit, prior permission from the owner.
 ******************************************************************************/
package Reika.ChromatiCraft.Auxiliary;

import java.io.File;
import java.util.Collection;

import org.apache.commons.lang3.text.WordUtils;

import com.google.gson.JsonObject;

import Reika.ChromatiCraft.ChromatiCraft;
import Reika.DragonAPI.DragonAPICore;
import Reika.DragonAPI.Auxiliary.Trackers.RemoteAssetLoader;
import Reika.DragonAPI.Auxiliary.Trackers.RemoteAssetLoader.GithubReleaseAsset;
import Reika.DragonAPI.Auxiliary.Trackers.RemoteAssetLoader.GithubReleaseAssetRepository;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class MusicLoader {

	public static final MusicLoader instance = new MusicLoader();

	private static final File mcDir = DragonAPICore.getMinecraftDirectory();

	private static final String releaseURL = "https://api.github.com/repos/ReikaKalseki/ChromatiCraft/releases/tags/runtime-ost";

	public static final File musicPath = new File(mcDir, "mods/Reika/ChromatiCraft/Music");

	private final MusicFolder folder = new MusicFolder();

	private MusicLoader() {

	}

	public void registerAssets() {
		RemoteAssetLoader.instance.registerAssets(folder);
	}

	private static class MusicFolder extends GithubReleaseAssetRepository<CCMusicAsset> {

		private MusicFolder() {
			super(ChromatiCraft.instance, null);
		}

		@Override
		public String getRepositoryURL() {
			return releaseURL;
		}

		@Override
		public String getDisplayName() {
			return "ChromatiCraft Dimension Music";
		}

		@Override
		public File getLocalStorageFolder() {
			return musicPath;
		}

		@Override
		protected CCMusicAsset parseAsset(JsonObject obj) {
			String full = obj.get("name").getAsString();
			int idx = full.lastIndexOf('.');
			String name = idx >= 0 ? full.substring(0, idx) : full;
			String ext = idx >= 0 ? full.substring(idx+1) : "";
			return new CCMusicAsset(name, ext);
		}

		@Override
		protected void postLoadAssets(JsonObject root) {
			String bodyText = root.get("body").getAsString();
			String[] lines = bodyText.split("\\n");
			boolean flag = false;
			for (int i = 0; i < lines.length; i++) {
				String s = lines[i];
				if (flag) {
					CCMusicAsset cc = assets.get(s.replace("<!--", "").replace("-->", "").trim());
					if (cc != null)
						cc.isCompletionGated = true;
				}
				else if (s.contains("completionGateMarker")) {
					flag = true;
				}
			}
		}
	}

	public static class CCMusicAsset extends GithubReleaseAsset {

		private boolean isCompletionGated;

		protected CCMusicAsset(String n, String ext) {
			super(ChromatiCraft.instance, instance.folder, n, ext, null);
		}

		@Override
		public String getDisplayName() {
			return "Music Track '"+WordUtils.capitalizeFully(filename.replace('-', ' '))+"'";
		}

		public boolean isCompletionGated() {
			return isCompletionGated;
		}
	}

	public Collection<CCMusicAsset> getMusicFiles() {
		return folder.getAvailableResources();
	}

}
