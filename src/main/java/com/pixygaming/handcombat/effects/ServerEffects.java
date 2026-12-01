package com.pixygaming.handcombat.effects;

import com.pixygaming.handcombat.networking.EffectPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

/** Broadcasts effects and sounds for combat events that really happened on the server. */
public final class ServerEffects {
	private static final double VIEW_RADIUS = 48;

	private ServerEffects() {
	}

	/**
	 * @param direction direction of travel or of the hit; for trails, the vector to the other end
	 * @param strength  0 to 2, scales particle count and camera shake
	 * @param source    the entity responsible, so clients can tell whether it is the local player
	 * @param target    the entity affected, or {@code null}
	 */
	public static void send(ServerWorld world, EffectType type, Vec3d pos, Vec3d direction, float strength,
			Entity source, Entity target) {
		EffectPayload payload = new EffectPayload(type.ordinal(), pos.x, pos.y, pos.z, (float) direction.x,
				(float) direction.y, (float) direction.z, strength, source == null ? -1 : source.getId(),
				target == null ? -1 : target.getId());
		for (ServerPlayerEntity viewer : PlayerLookup.around(world, pos, VIEW_RADIUS)) {
			if (ServerPlayNetworking.canSend(viewer, EffectPayload.ID)) {
				ServerPlayNetworking.send(viewer, payload);
			}
		}
	}

	public static void sound(ServerWorld world, Vec3d pos, SoundEvent sound, float volume, float pitch) {
		float varied = pitch * (0.92f + world.getRandom().nextFloat() * 0.16f);
		world.playSound(null, pos.x, pos.y, pos.z, sound, SoundCategory.PLAYERS, volume, varied);
	}
}
