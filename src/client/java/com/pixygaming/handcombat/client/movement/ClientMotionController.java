package com.pixygaming.handcombat.client.movement;

import com.pixygaming.handcombat.client.state.ClientCombatState;
import com.pixygaming.handcombat.networking.MotionPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Carries out movements ordered by the server. Only the velocity is set; the normal player physics
 * does the moving, so walls, floors and ceilings stop every dash, dive and jump.
 */
public final class ClientMotionController {
	private static MotionPayload.Mode mode;
	private static Vec3d velocity = Vec3d.ZERO;
	private static int ticksLeft;
	private static boolean first;

	private ClientMotionController() {
	}

	public static void apply(MinecraftClient client, MotionPayload payload) {
		ClientPlayerEntity player = client.player;
		if (player == null) {
			return;
		}
		Vec3d wanted = new Vec3d(payload.vx(), payload.vy(), payload.vz());
		MotionPayload.Mode requested = MotionPayload.Mode.byId(payload.mode());
		if (requested == MotionPayload.Mode.STOP) {
			clear();
			if (!player.getAbilities().flying) {
				player.setVelocity(wanted);
			}
			return;
		}
		// A hover must not cut short a dash that is already carrying the player.
		if (requested == MotionPayload.Mode.HOVER && ticksLeft > 0 && mode != MotionPayload.Mode.HOVER) {
			return;
		}
		mode = requested;
		velocity = wanted;
		ticksLeft = Math.min(40, Math.max(0, payload.ticks()));
		first = true;
	}

	public static void tick(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		if (ticksLeft <= 0 || player == null || client.isPaused()) {
			return;
		}
		if (!player.isAlive() || player.hasVehicle() || player.getAbilities().flying
				|| ClientCombatState.isGrabbed(player.getId())) {
			clear();
			return;
		}
		Vec3d current = player.getVelocity();
		switch (mode) {
			case DASH -> player.setVelocity(velocity.x, first ? velocity.y : current.y, velocity.z);
			case GLIDE -> player.setVelocity(velocity);
			case HOVER -> player.setVelocity(current.x, Math.max(current.y, -0.02), current.z);
			default -> {
			}
		}
		// Stop pushing once a wall has been reached.
		if (!first && mode != MotionPayload.Mode.HOVER && player.horizontalCollision) {
			clear();
			return;
		}
		first = false;
		ticksLeft--;
		if (ticksLeft == 0 && mode != MotionPayload.Mode.HOVER) {
			Vec3d end = player.getVelocity();
			player.setVelocity(end.x * 0.5, end.y, end.z * 0.5);
		}
	}

	public static void clear() {
		ticksLeft = 0;
		mode = null;
		velocity = Vec3d.ZERO;
	}
}
