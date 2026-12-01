package com.pixygaming.handcombat.config;

import com.pixygaming.handcombat.PixyHandCombat;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;

/** {@code /pixycombat reload} for operators. */
public final class PixyCommands {
	private PixyCommands() {
	}

	public static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
				CommandManager.literal("pixycombat")
						.requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
						.then(CommandManager.literal("reload").executes(context -> {
							String problem = PixyHandCombat.reloadConfig();
							if (problem != null) {
								context.getSource().sendError(Text.literal(problem));
								return 0;
							}
							context.getSource().sendFeedback(
									() -> Text.translatable("commands.pixyhandcombat.reloaded"), true);
							return 1;
						}))));
	}
}
