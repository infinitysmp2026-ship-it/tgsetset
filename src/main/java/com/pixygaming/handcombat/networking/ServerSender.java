package com.pixygaming.handcombat.networking;

import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.LinkedHashSet;
import java.util.Set;

/** Small helpers for sending packets only to clients that have the mod. */
public final class ServerSender {
	private ServerSender() {
	}

	public static void toPlayer(ServerPlayerEntity player, CustomPayload payload) {
		if (ServerPlayNetworking.canSend(player, payload.getId().id())) {
			ServerPlayNetworking.send(player, payload);
		}
	}

	/** Everyone tracking {@code entity}, plus the entity itself if it is a player. */
	public static void toTrackers(Entity entity, CustomPayload payload) {
		Set<ServerPlayerEntity> viewers = new LinkedHashSet<>(PlayerLookup.tracking(entity));
		if (entity instanceof ServerPlayerEntity self) {
			viewers.add(self);
		}
		viewers.forEach(viewer -> toPlayer(viewer, payload));
	}
}
