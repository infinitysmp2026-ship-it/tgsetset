package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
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
import com.pixygaming.handcombat.networking.MotionPayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/** Leap at an opponent and hammer them down into the ground. */
public final class SkySlamAction extends CombatAction {
	private static final int DIVE_START = 8;
	private static final double STRIKE_REACH = 4.2;

	private LivingEntity target;

	public SkySlamAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.SKY_SLAM);
	}

	@Override
	public boolean start() {
		List<LivingEntity> found = Targeting.find(player, range(), move.halfAngle(), 6);
		if (found.isEmpty()) {
			player.sendMessage(Text.translatable("message.pixyhandcombat.no_target"), true);
			return false;
		}
		// An opponent already in the air is the natural choice.
		target = found.stream().filter(Entities::airborne).findFirst().orElse(found.get(0));
		super.start();
		fighter.guardFall(player.getY(), combat.now());
		fighter.expectLanding(combat.now(), move.hitTicks()[0] + 2, true);

		Vec3d gap = Entities.feet(target).subtract(Entities.feet(player));
		Vec3d flat = gap.multiply(1, 0, 1);
		double speed = Math.min(0.45, flat.length() / 12);
		Vec3d approach = flat.normalize().multiply(speed);
		double rise = Entities.airborne(player) ? 0.35 : Math.max(0.75, Math.min(1.0, 0.75 + gap.y * 0.08));
		combat.motion(player, MotionPayload.Mode.STOP, new Vec3d(approach.x, rise, approach.z), 1);
		ServerEffects.send(world, EffectType.JUMP_BURST, Entities.feet(player), new Vec3d(0, 1, 0), 1.0f, player, null);
		ServerEffects.sound(world, Entities.feet(player), ModSounds.JUMP, 0.9f, 0.9f);
		return true;
	}

	@Override
	protected boolean onTick(int tick) {
		int hit = move.hitTicks()[0];
		if (tick >= DIVE_START && tick < hit && reachable()) {
			dive(hit - tick);
		}
		if (tick == hit) {
			slam();
			endOfAttack();
		}
		return tick < move.duration();
	}

	private boolean reachable() {
		return TargetFilter.canTarget(player, target) && player.squaredDistanceTo(target) < sq(range() + 5)
				&& player.canSee(target);
	}

	private void dive(int ticksLeft) {
		Vec3d aim = Entities.feet(target).subtract(toward(target).multiply(1.3)).add(0, 0.7, 0);
		Vec3d velocity = aim.subtract(Entities.feet(player)).multiply(1.0 / Math.max(1, ticksLeft));
		if (velocity.length() > 1.2) {
			velocity = velocity.normalize().multiply(1.2);
		}
		// Normal player movement carries this out, so walls and floors stop the dive.
		combat.motion(player, MotionPayload.Mode.GLIDE, velocity, 2);
	}

	private void slam() {
		if (!reachable() || player.squaredDistanceTo(target) > sq(STRIKE_REACH + target.getWidth())) {
			return;
		}
		Vec3d direction = toward(target);
		boolean grounded = !Entities.airborne(target);
		// A grounded target bounces off the floor; an airborne one is driven straight down.
		double vertical = grounded ? 0.45 : -1.5;
		double knockback = tuning().knockback;
		double lift = vertical - Math.min(0.4, 0.18 * knockback);
		if (strike(target, tuning().damage, knockback, lift / Math.max(0.01, knockbackScale()), direction,
				ImpactLevel.HEAVY)) {
			combat.victims().add(target, player, VictimTracker.Kind.SLAMMED);
			ServerEffects.send(world, EffectType.LAUNCH, Entities.center(target), new Vec3d(0, -1, 0), 1.3f, player,
					target);
			combat.motion(player, MotionPayload.Mode.STOP, new Vec3d(0, 0.28, 0), 1);
		}
	}

	@Override
	public void cancel() {
		combat.motion(player, MotionPayload.Mode.STOP, Vec3d.ZERO, 1);
		super.cancel();
	}

	@Override
	public void finish() {
		if (Entities.airborne(player)) {
			combat.animate(player, AnimationIds.AERIAL_IDLE);
		}
	}

	private static double sq(double v) {
		return v * v;
	}
}
