package com.pixygaming.handcombat.entity;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.DamageService;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.networking.AnimationPayload;
import com.pixygaming.handcombat.networking.ServerSender;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Follows opponents who were thrown, launched or slammed until they land, so the landing can be shown
 * and aerial follow-ups can keep them up.
 */
public final class VictimTracker {
	/** How an opponent got into the air. */
	public enum Kind {
		THROWN, LAUNCHED, SLAMMED
	}

	private static final int TIMEOUT_TICKS = 80;
	private static final int MAX_JUGGLES = 6;

	private static final class Victim {
		final LivingEntity entity;
		final ServerPlayerEntity attacker;
		final ServerWorld world;
		Kind kind;
		int age;
		int juggles;

		Victim(LivingEntity entity, ServerPlayerEntity attacker, Kind kind) {
			this.entity = entity;
			this.attacker = attacker;
			this.world = Entities.world(entity);
			this.kind = kind;
		}
	}

	private final Map<UUID, Victim> victims = new HashMap<>();

	public void add(LivingEntity target, ServerPlayerEntity attacker, Kind kind) {
		if (!target.isAlive()) {
			return;
		}
		victims.put(target.getUuid(), new Victim(target, attacker, kind));
		String animation = switch (kind) {
			case THROWN -> AnimationIds.THROWN;
			case LAUNCHED -> AnimationIds.LAUNCHED;
			case SLAMMED -> AnimationIds.SLAMMED;
		};
		ServerSender.toTrackers(target, new AnimationPayload(target.getId(), animation, 1));
	}

	/**
	 * Uses up one juggle if {@code target} is still airborne from a launch.
	 *
	 * @return whether the hit should keep the target in the air
	 */
	public boolean juggle(LivingEntity target) {
		Victim victim = victims.get(target.getUuid());
		if (victim == null || victim.kind != Kind.LAUNCHED || !Entities.airborne(target)
				|| victim.juggles >= MAX_JUGGLES) {
			return false;
		}
		victim.juggles++;
		victim.age = Math.min(victim.age, 4);
		return true;
	}

	public void remove(UUID id) {
		victims.remove(id);
	}

	public void clear() {
		victims.clear();
	}

	public void tick() {
		// Landing damage can trigger events that change the map, so walk a snapshot.
		for (Victim victim : List.copyOf(victims.values())) {
			LivingEntity target = victim.entity;
			if (victims.get(target.getUuid()) != victim) {
				continue;
			}
			if (!target.isAlive() || target.isRemoved() || target.getEntityWorld() != victim.world) {
				victims.remove(target.getUuid());
				if (!target.isRemoved()) {
					ServerSender.toTrackers(target, new AnimationPayload(target.getId(), AnimationIds.STOP, 1));
				}
				continue;
			}
			victim.age++;
			if (PixyHandCombat.config().protectAerialFallDamage) {
				target.fallDistance = 0;
			}
			boolean hitWall = victim.kind == Kind.THROWN && target.horizontalCollision;
			if (victim.age > 3 && (!Entities.airborne(target) || hitWall)) {
				victims.remove(target.getUuid());
				land(victim);
			} else if (victim.age > TIMEOUT_TICKS) {
				victims.remove(target.getUuid());
				ServerSender.toTrackers(target, new AnimationPayload(target.getId(), AnimationIds.STOP, 1));
			}
		}
	}

	private void land(Victim victim) {
		LivingEntity target = victim.entity;
		CombatConfig config = PixyHandCombat.config();
		Vec3d feet = Entities.feet(target);
		float strength = victim.kind == Kind.SLAMMED ? 1.5f : 1.0f;
		ServerEffects.send(victim.world, EffectType.GROUND_IMPACT, feet, Vec3d.ZERO, strength, victim.attacker, target);
		ServerEffects.sound(victim.world, feet, ModSounds.GROUND_IMPACT, 1.0f, 0.9f);
		ServerSender.toTrackers(target, new AnimationPayload(target.getId(), AnimationIds.KNOCKDOWN, 1));
		target.fallDistance = 0;

		ServerPlayerEntity attacker = victim.attacker;
		boolean attackerPresent = attacker.isAlive() && !attacker.isRemoved() && attacker.getEntityWorld() == victim.world;
		if (!attackerPresent) {
			return;
		}
		if (victim.kind == Kind.THROWN && config.throwLandingDamage > 0) {
			DamageService.damageOnly(attacker, target, (float) (config.throwLandingDamage * config.damageMultiplier));
		}
		if (victim.kind == Kind.SLAMMED && config.slamShockwaveDamage > 0) {
			for (LivingEntity other : victim.world.getEntitiesByClass(LivingEntity.class,
					target.getBoundingBox().expand(2.5, 1.0, 2.5),
					e -> e != target && TargetFilter.canTarget(attacker, e))) {
				if (other.canSee(target)) {
					Vec3d away = Entities.feet(other).subtract(feet).multiply(1, 0, 1).normalize().multiply(0.5);
					DamageService.hit(attacker, other, (float) (config.slamShockwaveDamage * config.damageMultiplier),
							new Vec3d(away.x, 0.3, away.z));
				}
			}
		}
	}
}
