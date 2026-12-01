package com.pixygaming.handcombat.client;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.client.animation.AnimationLibrary;
import com.pixygaming.handcombat.client.animation.ClientAnimations;
import com.pixygaming.handcombat.client.effects.CameraShake;
import com.pixygaming.handcombat.client.effects.ClientEffects;
import com.pixygaming.handcombat.client.effects.particle.CombatParticles;
import com.pixygaming.handcombat.client.hud.CombatHud;
import com.pixygaming.handcombat.client.input.CombatControls;
import com.pixygaming.handcombat.client.input.ModKeys;
import com.pixygaming.handcombat.client.movement.ClientMotionController;
import com.pixygaming.handcombat.client.network.ClientNetworking;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourceType;

/** Client entry point: controls, animation playback, effects and HUD. */
public final class PixyHandCombatClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		ClientConfig.reload();
		ModKeys.register();
		CombatParticles.register();
		ClientNetworking.register();
		ResourceLoader.get(ResourceType.CLIENT_RESOURCES)
				.registerReloader(PixyHandCombat.id("animations"), new AnimationLibrary());
		HudElementRegistry.addLast(PixyHandCombat.id("combat_hud"), CombatHud::render);

		ClientTickEvents.START_CLIENT_TICK.register(CombatControls::startTick);
		// Movement is applied before the player's physics step so collision is handled the same tick.
		ClientTickEvents.START_CLIENT_TICK.register(ClientMotionController::tick);
		ClientTickEvents.END_CLIENT_TICK.register(PixyHandCombatClient::endTick);
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> reset(client)));
	}

	private static void endTick(MinecraftClient client) {
		if (client.world == null || client.player == null) {
			return;
		}
		CombatControls.tick(client);
		if (client.isPaused()) {
			return;
		}
		ClientCombatState.tick(client);
		ClientAnimations.tick(client);
		ClientEffects.tick(client);
		CameraShake.tick();
	}

	/** Forgets everything tied to the server just left. */
	private static void reset(MinecraftClient client) {
		ClientAnimations.clear(client);
		ClientCombatState.clear();
		ClientMotionController.clear();
		CombatControls.clear();
		CameraShake.clear();
		ClientEffects.clear();
	}
}
