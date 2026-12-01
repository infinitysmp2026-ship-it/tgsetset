package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.utility.TeleportCandidates;
import com.pixygaming.handcombat.utility.Vec3;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** The teleport behind an opponent, shared by Teleport Strike and the grab from behind. */
final class Blink {
	private Blink() {
	}

	/** The best free spot behind the target, or {@code null}. Never in or through blocks. */
	static Vec3d behind(ServerWorld world, ServerPlayerEntity player, LivingEntity target) {
		float facing = target instanceof PlayerEntity ? target.getYaw() : target.bodyYaw;
		double combined = (target.getWidth() + player.getWidth()) / 2;
		boolean needsGround = !Entities.airborne(target);
		for (Vec3 candidate : TeleportCandidates.behind(Entities.pure(Entities.feet(target)), facing, combined)) {
			Vec3d pos = Entities.vec(candidate);
			if (isSafe(world, player, target, pos, needsGround)) {
				return pos;
			}
		}
		return null;
	}

	/** Moves the player to {@code destination}, facing the target, with the trail effects. */
	static void go(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter, LivingEntity target,
			Vec3d destination) {
		ServerWorld world = Entities.world(player);
		Vec3d origin = Entities.center(player);
		Vec3 aim = Entities.pure(Entities.center(target).subtract(destination.add(0, player.getStandingEyeHeight(), 0)));
		player.stopRiding();
		player.networkHandler.requestTeleport(destination.x, destination.y, destination.z, aim.yaw(), aim.pitch());
		Entities.push(player, Vec3d.ZERO);
		player.fallDistance = 0;
		fighter.guardFall(destination.y, combat.now());

		Vec3d arrived = destination.add(0, player.getHeight() * 0.55, 0);
		ServerEffects.send(world, EffectType.TELEPORT_TRAIL, arrived, origin.subtract(arrived), 1.0f, player, target);
		ServerEffects.send(world, EffectType.TELEPORT_APPEAR, arrived, Vec3d.ZERO, 1.0f, player, target);
		ServerEffects.sound(world, arrived, ModSounds.TELEPORT, 0.9f, 1.1f);
	}

	private static boolean isSafe(ServerWorld world, ServerPlayerEntity player, LivingEntity target, Vec3d pos,
			boolean needsGround) {
		Box box = Entities.boxAt(player, pos);
		BlockPos block = BlockPos.ofFloored(pos.x, pos.y, pos.z);
		if (!world.isChunkLoaded(block) || !world.getWorldBorder().contains(box)) {
			return false;
		}
		if (box.minY < world.getBottomY() || box.maxY > world.getTopYInclusive() + 1) {
			return false;
		}
		if (!world.isSpaceEmpty(player, box) || world.containsFluid(box)) {
			return false;
		}
		// The spot must be visible from the target, so nobody ends up behind a wall.
		if (blocked(world, player, Entities.center(target), pos.add(0, player.getHeight() * 0.55, 0))) {
			return false;
		}
		// Do not drop the attacker into a ravine or the void.
		return !needsGround || blocked(world, player, pos.add(0, 0.1, 0), pos.add(0, -3.0, 0));
	}

	private static boolean blocked(ServerWorld world, ServerPlayerEntity player, Vec3d from, Vec3d to) {
		return world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, player)).getType() != HitResult.Type.MISS;
	}
}
