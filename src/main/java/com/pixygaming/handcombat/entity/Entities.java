package com.pixygaming.handcombat.entity;

import com.pixygaming.handcombat.utility.Vec3;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** Conversions and shortcuts shared by the server combat code. */
public final class Entities {
	private Entities() {
	}

	public static ServerWorld world(Entity entity) {
		return (ServerWorld) entity.getEntityWorld();
	}

	public static Vec3d feet(Entity entity) {
		return new Vec3d(entity.getX(), entity.getY(), entity.getZ());
	}

	public static Vec3d center(Entity entity) {
		return new Vec3d(entity.getX(), entity.getY() + entity.getHeight() * 0.55, entity.getZ());
	}

	public static Vec3d forward(Entity entity) {
		return vec(Vec3.forward(entity.getYaw()));
	}

	public static Vec3 pure(Vec3d v) {
		return new Vec3(v.x, v.y, v.z);
	}

	public static Vec3d vec(Vec3 v) {
		return new Vec3d(v.x(), v.y(), v.z());
	}

	/** The box the entity would occupy with its feet at {@code pos}. */
	public static Box boxAt(Entity entity, Vec3d pos) {
		return entity.getBoundingBox().offset(pos.x - entity.getX(), pos.y - entity.getY(), pos.z - entity.getZ());
	}

	public static boolean airborne(Entity entity) {
		return !entity.isOnGround() && !entity.isTouchingWater() && !entity.isInLava();
	}

	/** Sets a velocity and makes the server send it to every client, including a moved player. */
	public static void push(Entity entity, Vec3d velocity) {
		entity.setVelocity(velocity);
		entity.knockedBack = true;
		entity.velocityDirty = true;
	}
}
