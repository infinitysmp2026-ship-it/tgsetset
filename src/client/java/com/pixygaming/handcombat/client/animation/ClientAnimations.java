package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.animation.Animation;
import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.animation.AnimationPlayer;
import com.pixygaming.handcombat.animation.Pose;
import com.pixygaming.handcombat.client.ClientConfig;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import com.pixygaming.handcombat.networking.AnimationPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Plays animations on entities, keyed by network id. */
public final class ClientAnimations {
	/** Looping poses are dropped after this long even if no stop message arrives. */
	private static final int LOOP_LIMIT_TICKS = 300;

	private static final class Playing {
		final AnimationPlayer player = new AnimationPlayer();
		long started;
	}

	private static final Map<Integer, Playing> PLAYING = new HashMap<>();
	/** The perspective to restore after an automatic third person shot, or {@code null}. */
	private static Perspective restorePerspective;

	private ClientAnimations() {
	}

	public static void apply(MinecraftClient client, AnimationPayload payload) {
		float now = now(client);
		Playing playing = PLAYING.get(payload.entityId());
		if (payload.animation().equals(AnimationIds.STOP)) {
			if (playing != null) {
				playing.player.stop(now);
			}
			return;
		}
		Animation animation = AnimationLibrary.get(payload.animation());
		if (animation == null) {
			return;
		}
		if (playing == null) {
			playing = new Playing();
			PLAYING.put(payload.entityId(), playing);
		}
		playing.started = ClientCombatState.clock();
		playing.player.play(animation, now, payload.speed(), (float) ClientConfig.get().blendScale);
		if (client.player != null && payload.entityId() == client.player.getId() && animation.cinematic()
				&& ClientConfig.get().autoThirdPerson && client.options.getPerspective() == Perspective.FIRST_PERSON) {
			restorePerspective = Perspective.FIRST_PERSON;
			client.options.setPerspective(Perspective.THIRD_PERSON_BACK);
		}
	}

	/** The current pose of an entity, or {@code null} to leave the vanilla animation alone. */
	public static Pose pose(int entityId, float tickProgress) {
		if (!ClientConfig.get().animations) {
			return null;
		}
		Playing playing = PLAYING.get(entityId);
		return playing == null ? null : playing.player.sample(ClientCombatState.clock() + tickProgress);
	}

	public static void tick(MinecraftClient client) {
		float now = now(client);
		PLAYING.entrySet().removeIf(entry -> {
			Playing playing = entry.getValue();
			Entity entity = client.world.getEntityById(entry.getKey());
			if (entity != null && !entity.isAlive()) {
				return true;
			}
			Animation current = playing.player.current();
			if (current != null && current.loop() && ClientCombatState.clock() - playing.started > LOOP_LIMIT_TICKS) {
				playing.player.stop(now);
			}
			// Sampling also retires finished animations of entities that are not being rendered.
			return playing.player.sample(now) == null;
		});
		restorePerspective(client);
	}

	private static void restorePerspective(MinecraftClient client) {
		if (restorePerspective == null || client.player == null) {
			return;
		}
		Playing own = PLAYING.get(client.player.getId());
		boolean cinematic = own != null && own.player.current() != null && own.player.current().cinematic();
		if (!cinematic) {
			// Respect the player if they changed the view themselves in the meantime.
			if (client.options.getPerspective() == Perspective.THIRD_PERSON_BACK) {
				client.options.setPerspective(restorePerspective);
			}
			restorePerspective = null;
		}
	}

	private static float now(MinecraftClient client) {
		return ClientCombatState.clock() + client.getRenderTickCounter().getTickProgress(false);
	}

	public static void clear(MinecraftClient client) {
		PLAYING.clear();
		if (restorePerspective != null) {
			client.options.setPerspective(restorePerspective);
			restorePerspective = null;
		}
	}
}
