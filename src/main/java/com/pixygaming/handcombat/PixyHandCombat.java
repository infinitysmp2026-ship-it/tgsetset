package com.pixygaming.handcombat;

import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.config.JsonConfigFile;
import com.pixygaming.handcombat.config.PixyCommands;
import com.pixygaming.handcombat.effects.ModParticles;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.networking.ModNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Common entry point: registers content, networking and the server-side combat engine. */
public final class PixyHandCombat implements ModInitializer {
	public static final String MOD_ID = "pixyhandcombat";
	public static final Logger LOGGER = LoggerFactory.getLogger("Pixy Hand Combat");

	private static volatile CombatConfig config = CombatConfig.createDefault();

	@Override
	public void onInitialize() {
		reloadConfig();
		ModSounds.register();
		ModParticles.register();
		ModNetworking.registerPayloads();
		CombatManager.register();
		PixyCommands.register();
		LOGGER.info("Pixy Hand Combat ready");
	}

	public static Identifier id(String path) {
		return Identifier.of(MOD_ID, path);
	}

	/** The active server settings. */
	public static CombatConfig config() {
		return config;
	}

	/** Re-reads {@code config/pixyhandcombat.json}. @return an error message, or {@code null} */
	public static String reloadConfig() {
		JsonConfigFile.Result<CombatConfig> result = JsonConfigFile.load(
				FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"),
				CombatConfig.class, CombatConfig::new, CombatConfig::sanitize);
		config = result.value();
		if (result.problem() != null) {
			LOGGER.warn(result.problem());
		}
		return result.problem();
	}
}
