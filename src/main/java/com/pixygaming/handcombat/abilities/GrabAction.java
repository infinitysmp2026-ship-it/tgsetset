package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.DamageService;
import com.pixygaming.handcombat.combat.ImpactLevel;
import com.pixygaming.handcombat.combat.MoveId;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.TargetFilter;
import com.pixygaming.handcombat.entity.Targeting;
import com.pixygaming.handcombat.entity.VictimTracker;
import net.minecraft.entity.EntityPosition;
import net.minecraft.entity.LivingEntity;
import net.minecraft.network.packet.s2c.play.PositionFlag;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.List;
import java.util.Set;

/**
 * Grab and throw: reach, catch, lift overhead and hurl. While held, the server places the victim every
 * tick; every way out of this action releases them.
 */
public final class GrabAction extends CombatAction {
	private static final int CATCH_TICK = 4;
	private static final int THROW_ANIMATION_TICK = 14;
	private static final int LIFT_TICKS = 9;
	/** Initial damage of the catch; it also tests whether the hit is allowed at all. */
	private static final float CATCH_DAMAGE = 1.0f;

	private LivingEntity victim;
	private Vec3d lastSafe;
	private int missedAt;

	public GrabAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.GRAB);
	}

	@Override
	protected boolean onTick(int tick) {
		if (missedAt > 0) {
			return tick < missedAt + 10;
		}
		if (tick == CATCH_TICK) {
			tryCatch();
		} else if (victim != null) {
			if (!stillHolding()) {
				release();
				combat.animate(player, AnimationIds.STOP);
				return false;
			}
			if (tick == THROW_ANIMATION_TICK) {
				combat.animate(player, AnimationIds.THROW);
			}
			if (tick >= move.hitTicks()[0]) {
				throwVictim();
			} else {
				hold(tick);
			}
		}
		return tick < move.duration();
	}

	private void tryCatch() {
		List<LivingEntity> found = Targeting.find(player, range(), move.halfAngle(), 1,
				e -> TargetFilter.canGrab(player, e) && !combat.isGrabbed(e) && !combat.isGrabbing(e));
		if (found.isEmpty() || !DamageService.damageOnly(player, found.get(0),
				(float) (CATCH_DAMAGE * damageScale()))) {
			missedAt = CATCH_TICK;
			combat.animate(player, AnimationIds.GRAB_MISS);
			combat.setCooldown(player, fighter, move.key(), combat.config().cooldownTicks(tuning().cooldownTicks) / 4);
			fighter.combo.reset();
			return;
		}
		LivingEntity target = found.get(0);
		if (!target.isAlive()) {
			return;
		}
		victim = target;
		victim.stopRiding();
		lastSafe = Entities.feet(victim);
		combat.beginGrab(victim, this, move.duration());
		combat.animate(player, AnimationIds.GRAB_LIFT);
		combat.animate(victim, AnimationIds.GRABBED);
		ServerEffects.send(world, EffectType.GRAB_CATCH, Entities.center(victim), Vec3d.ZERO, 0.7f, player, victim);
		ServerEffects.sound(world, Entities.center(victim), ModSounds.GRAB, 0.9f, 1.0f);
	}

	private boolean stillHolding() {
		return victim.isAlive() && !victim.isRemoved() && victim.getEntityWorld() == world && !victim.hasVehicle()
				&& victim.squaredDistanceTo(player) < 36 && !victim.isSpectator();
	}

	private void hold(int tick) {
		double progress = Math.min(1.0, (tick - CATCH_TICK) / (double) LIFT_TICKS);
		double eased = progress * progress * (3 - 2 * progress);
		double ahead = 1.0 + (0.15 - 1.0) * eased + victim.getWidth() / 2;
		double up = 0.15 + (2.1 - 0.15) * eased;
		Vec3d forward = Entities.forward(player);
		Vec3d wanted = Entities.feet(player).add(forward.x * ahead, up, forward.z * ahead);
		// Never push the victim into blocks: stay at the last free spot under a low ceiling or by a wall.
		if (world.isSpaceEmpty(victim, Entities.boxAt(victim, wanted))) {
			lastSafe = wanted;
		}
		place(lastSafe);
	}

	private void place(Vec3d pos) {
		victim.setVelocity(Vec3d.ZERO);
		victim.fallDistance = 0;
		if (victim instanceof ServerPlayerEntity other) {
			// Rotation flags are relative with a zero delta, so the victim can still look around.
			other.networkHandler.requestTeleport(new EntityPosition(pos, Vec3d.ZERO, 0, 0),
					Set.of(PositionFlag.Y_ROT, PositionFlag.X_ROT));
		} else {
			victim.requestTeleport(pos.x, pos.y, pos.z);
		}
	}

	private void throwVictim() {
		LivingEntity target = victim;
		release();
		Vec3d look = player.getRotationVector();
		Vec3d forward = Entities.forward(player);
		double power = tuning().knockback;
		double upward = Math.max(0.15, Math.min(0.9, look.y * 0.8 + move.lift()));
		// strike() derives velocity from knockback and lift; pass the aimed arc through both.
		if (strike(target, tuning().damage, power, upward - Math.min(0.4, 0.18 * power), forward, ImpactLevel.HEAVY)) {
			combat.victims().add(target, player, VictimTracker.Kind.THROWN);
		} else {
			combat.animate(target, AnimationIds.STOP);
		}
		ServerEffects.send(world, EffectType.THROW_RELEASE, Entities.center(target), forward, 1.0f, player, target);
		ServerEffects.sound(world, Entities.center(target), ModSounds.THROW, 1.0f, 0.9f);
		endOfAttack();
	}

	/** Lets go without throwing, moving the victim somewhere free if necessary. */
	private void release() {
		if (victim == null) {
			return;
		}
		LivingEntity held = victim;
		if (!held.isRemoved() && held.getEntityWorld() == world && player.getEntityWorld() == world
				&& !world.isSpaceEmpty(held)) {
			place(Entities.feet(player));
		}
		victim = null;
		combat.endGrab(held);
	}

	/** The entity currently held, or {@code null}. */
	public LivingEntity victim() {
		return victim;
	}

	@Override
	public void cancel() {
		if (victim != null) {
			combat.animate(victim, AnimationIds.STOP);
			release();
		}
		super.cancel();
	}

	@Override
	public void finish() {
		release();
	}
}
