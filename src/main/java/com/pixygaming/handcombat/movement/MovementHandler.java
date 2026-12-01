package com.pixygaming.handcombat.movement;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.InputFlags;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.networking.MotionPayload;
import com.pixygaming.handcombat.utility.Vec3;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Dashes, dodges and combat jumps. The server checks cooldowns and airtime; the player's own client
 * then moves with ordinary collision, so none of these can pass through blocks.
 */
public final class MovementHandler {
	public static final String DASH_KEY = "dash";
	public static final String DODGE_KEY = "dodge";
	public static final String JUMP_KEY = "jump";

	private MovementHandler() {
	}

	/** @return whether a movement happened */
	public static boolean dash(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input) {
		if (input.sneak()) {
			return dodge(combat, player, fighter, input);
		}
		CombatConfig.Movement settings = combat.config().movement;
		boolean airborne = Entities.airborne(player);
		if ((airborne ? !settings.airDash : !settings.dash) || !fighter.cooldowns.isReady(DASH_KEY, combat.now())) {
			return false;
		}
		MovementMath.Direction direction = MovementMath.direction(input, MovementMath.Direction.FORWARD);
		Vec3 vector = MovementMath.vector(input, player.getYaw(), MovementMath.Direction.FORWARD);
		Vec3d heading = Entities.vec(vector);
		if (airborne) {
			if (!fighter.useAirDash()) {
				return false;
			}
			double speed = settings.dashSpeed * 0.9;
			combat.motion(player, MotionPayload.Mode.GLIDE, new Vec3d(heading.x * speed, 0.02, heading.z * speed), 5);
			combat.animate(player, AnimationIds.AIR_DASH);
			fighter.guardFall(player.getY(), combat.now());
			fighter.expectLanding(combat.now(), 6, false);
			effects(player, EffectType.AIR_DASH, heading);
		} else {
			double factor = switch (direction) {
				case FORWARD -> 1.0;
				case BACKWARD -> 0.85;
				case LEFT, RIGHT -> 0.9;
			};
			double speed = settings.dashSpeed * factor;
			combat.motion(player, MotionPayload.Mode.DASH, new Vec3d(heading.x * speed, 0.05, heading.z * speed), 5);
			combat.animate(player, switch (direction) {
				case FORWARD -> AnimationIds.DASH_FORWARD;
				case BACKWARD -> AnimationIds.DASH_BACK;
				case LEFT -> AnimationIds.DASH_LEFT;
				case RIGHT -> AnimationIds.DASH_RIGHT;
			});
			effects(player, EffectType.DASH, heading);
		}
		combat.setCooldown(player, fighter, DASH_KEY, combat.config().cooldownTicks(settings.dashCooldownTicks));
		return true;
	}

	/** A short hop away with a few ticks of protection from attacks. Ground only. */
	public static boolean dodge(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input) {
		CombatConfig.Movement settings = combat.config().movement;
		if (!settings.dodge || Entities.airborne(player) || !fighter.cooldowns.isReady(DODGE_KEY, combat.now())) {
			return false;
		}
		Vec3d heading = Entities.vec(MovementMath.vector(input, player.getYaw(), MovementMath.Direction.BACKWARD));
		combat.motion(player, MotionPayload.Mode.DASH, new Vec3d(heading.x * 0.75, 0.05, heading.z * 0.75), 4);
		combat.animate(player, AnimationIds.DODGE);
		fighter.setInvulnerableUntil(combat.now() + settings.dodgeInvulnerableTicks);
		effects(player, EffectType.DASH, heading);
		combat.setCooldown(player, fighter, DODGE_KEY, combat.config().cooldownTicks(settings.dodgeCooldownTicks));
		return true;
	}

	/** A high jump from the ground, or one extra jump in mid-air. */
	public static boolean jump(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input) {
		CombatConfig.Movement settings = combat.config().movement;
		if (!settings.combatJump || !fighter.cooldowns.isReady(JUMP_KEY, combat.now())) {
			return false;
		}
		boolean airborne = Entities.airborne(player);
		if (airborne && !fighter.useAirJump()) {
			return false;
		}
		double ahead = (input.forward() || input.back() || input.strafing()) ? 0.42 : 0;
		Vec3d heading = Entities.vec(MovementMath.vector(input, player.getYaw(), MovementMath.Direction.FORWARD));
		double up = airborne ? 0.62 : 0.74;
		combat.motion(player, MotionPayload.Mode.STOP, new Vec3d(heading.x * ahead, up, heading.z * ahead), 1);
		combat.animate(player, airborne ? AnimationIds.AIR_JUMP : AnimationIds.COMBAT_JUMP);
		fighter.guardFall(player.getY(), combat.now());
		fighter.expectLanding(combat.now(), 6, false);
		ServerEffects.send(Entities.world(player), EffectType.JUMP_BURST, Entities.feet(player), new Vec3d(0, 1, 0),
				0.8f, player, null);
		ServerEffects.sound(Entities.world(player), Entities.feet(player), ModSounds.JUMP, 0.7f, airborne ? 1.3f : 1.0f);
		combat.setCooldown(player, fighter, JUMP_KEY, combat.config().cooldownTicks(settings.jumpCooldownTicks));
		return true;
	}

	private static void effects(ServerPlayerEntity player, EffectType type, Vec3d heading) {
		ServerEffects.send(Entities.world(player), type, Entities.feet(player), heading, 0.8f, player, null);
		ServerEffects.sound(Entities.world(player), Entities.feet(player), ModSounds.DASH, 0.7f, 1.1f);
	}
}
