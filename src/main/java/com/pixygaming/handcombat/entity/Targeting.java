package com.pixygaming.handcombat.entity;

import com.pixygaming.handcombat.utility.TargetGeometry;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/** Server-side melee target search: in range, inside the attack cone and in line of sight. */
public final class Targeting {
	private Targeting() {
	}

	private record Scored(LivingEntity entity, double score) {
	}

	/** @return up to {@code limit} targets, best first */
	public static List<LivingEntity> find(ServerPlayerEntity attacker, double range, double halfAngle, int limit,
			Predicate<LivingEntity> extra) {
		Box search = attacker.getBoundingBox().expand(range + 1);
		List<Scored> scored = new ArrayList<>();
		for (LivingEntity entity : Entities.world(attacker).getEntitiesByClass(LivingEntity.class, search,
				e -> TargetFilter.canTarget(attacker, e) && extra.test(e))) {
			double score = score(attacker, entity, range, halfAngle);
			if (score >= 0 && attacker.canSee(entity)) {
				scored.add(new Scored(entity, score));
			}
		}
		scored.sort(Comparator.comparingDouble(Scored::score));
		return scored.stream().limit(limit).map(Scored::entity).toList();
	}

	public static List<LivingEntity> find(ServerPlayerEntity attacker, double range, double halfAngle, int limit) {
		return find(attacker, range, halfAngle, limit, e -> true);
	}

	/** Lower is better; -1 means out of reach. */
	private static double score(ServerPlayerEntity attacker, LivingEntity target, double range, double halfAngle) {
		Box box = target.getBoundingBox();
		return TargetGeometry.score(
				Entities.pure(attacker.getEyePos()),
				Entities.pure(attacker.getRotationVector()),
				new com.pixygaming.handcombat.utility.Vec3(box.minX, box.minY, box.minZ),
				new com.pixygaming.handcombat.utility.Vec3(box.maxX, box.maxY, box.maxZ),
				range, halfAngle);
	}
}
