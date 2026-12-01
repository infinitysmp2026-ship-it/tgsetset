package com.pixygaming.handcombat.client;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.config.ClientSettings;
import com.pixygaming.handcombat.config.JsonConfigFile;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

/** The player's visual settings. */
public final class ClientConfig {
	private static ClientSettings settings = new ClientSettings();

	private ClientConfig() {
	}

	public static ClientSettings get() {
		return settings;
	}

	/** Re-reads the file. @return an error message, or {@code null} */
	public static String reload() {
		JsonConfigFile.Result<ClientSettings> result = JsonConfigFile.load(path(), ClientSettings.class,
				ClientSettings::new, ClientSettings::sanitize);
		settings = result.value();
		if (result.problem() != null) {
			PixyHandCombat.LOGGER.warn(result.problem());
		}
		return result.problem();
	}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve(PixyHandCombat.MOD_ID + "-client.json");
	}
}
