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
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.Random;

/**
 * Dashes, dodges and combat jumps. The server checks cooldowns and airtime; the player's own client
 * then moves with ordinary collision, so none of these can pass through blocks.
 *
 * <p>Every method returns whether a movement happened, and runs {@code interrupt} just before it does.
 */
public final class MovementHandler {
	public static final String DASH_KEY = "dash";
	public static final String DODGE_KEY = "dodge";
	public static final String JUMP_KEY = "jump";

	private MovementHandler() {
	}

	private static final Random RANDOM = new Random();
	/** How far a random dodge carries at dash speed 1, including the slide at the end. */
	private static final double DODGE_REACH = 3.6;
	private static final double PROBE_STEP = 0.6;

	public static boolean dash(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input, Runnable interrupt) {
		if (input.sneak()) {
			return dodge(combat, player, fighter, input, interrupt);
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
			interrupt.run();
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
			interrupt.run();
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
			InputFlags input, Runnable interrupt) {
		CombatConfig.Movement settings = combat.config().movement;
		if (!settings.dodge || Entities.airborne(player) || !fighter.cooldowns.isReady(DODGE_KEY, combat.now())) {
			return false;
		}
		Vec3d heading = Entities.vec(MovementMath.vector(input, player.getYaw(), MovementMath.Direction.BACKWARD));
		interrupt.run();
		combat.motion(player, MotionPayload.Mode.DASH, new Vec3d(heading.x * 0.75, 0.05, heading.z * 0.75), 4);
		combat.animate(player, AnimationIds.DODGE);
		fighter.setInvulnerableUntil(combat.now() + settings.dodgeInvulnerableTicks);
		effects(player, EffectType.DASH, heading);
		combat.setCooldown(player, fighter, DODGE_KEY, combat.config().cooldownTicks(settings.dodgeCooldownTicks));
		return true;
	}

	/**
	 * A dodge in a random direction: any of the four dashes or the backward hop, with a moment of
	 * protection from attacks. In mid-air it is an air dash, once per jump.
	 */
	public static boolean randomDodge(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			Runnable interrupt) {
		CombatConfig.Movement settings = combat.config().movement;
		boolean airborne = Entities.airborne(player);
		if ((airborne ? !settings.airDash : !settings.dodge) || !fighter.cooldowns.isReady(DODGE_KEY, combat.now())) {
			return false;
		}
		if (airborne && !fighter.useAirDash()) {
			return false;
		}
		double reach = DODGE_REACH * settings.dashSpeed;
		MovementMath.Direction picked = DodgePicker.pick(RANDOM, fighter.lastDodge(),
				d -> safeToward(player, heading(player, d), reach, !airborne));
		fighter.setLastDodge(picked);
		// Nowhere safe to go: evade on the spot.
		MovementMath.Direction direction = picked == null ? MovementMath.Direction.BACKWARD : picked;
		Vec3d heading = picked == null ? Vec3d.ZERO : heading(player, direction);
		interrupt.run();
		if (airborne) {
			double speed = settings.dashSpeed * 0.8;
			combat.motion(player, MotionPayload.Mode.GLIDE, new Vec3d(heading.x * speed, 0.02, heading.z * speed), 5);
			combat.animate(player, AnimationIds.AIR_DASH);
			fighter.guardFall(player.getY(), combat.now());
			fighter.expectLanding(combat.now(), 6, false);
		} else {
			double speed = settings.dashSpeed * 0.75;
			combat.motion(player, MotionPayload.Mode.DASH, new Vec3d(heading.x * speed, 0.05, heading.z * speed), 4);
			combat.animate(player, switch (direction) {
				case FORWARD -> AnimationIds.DASH_FORWARD;
				// Two looks for the backward evade.
				case BACKWARD -> picked == null || RANDOM.nextBoolean() ? AnimationIds.DODGE : AnimationIds.DASH_BACK;
				case LEFT -> AnimationIds.DASH_LEFT;
				case RIGHT -> AnimationIds.DASH_RIGHT;
			});
		}
		fighter.setInvulnerableUntil(combat.now() + settings.dodgeInvulnerableTicks);
		effects(player, airborne ? EffectType.AIR_DASH : EffectType.DASH, heading);
		combat.setCooldown(player, fighter, DODGE_KEY, combat.config().cooldownTicks(settings.dodgeCooldownTicks));
		return true;
	}

	private static Vec3d heading(ServerPlayerEntity player, MovementMath.Direction direction) {
		return Entities.vec(MovementMath.vector(InputFlags.NONE, player.getYaw(), direction));
	}

	/**
	 * Whether there is room all the way and, on the ground, footing at every step with no drop of more
	 * than a block and no water or lava.
	 */
	private static boolean safeToward(ServerPlayerEntity player, Vec3d heading, double reach, boolean needsGround) {
		ServerWorld world = Entities.world(player);
		Vec3d feet = Entities.feet(player);
		for (double distance = PROBE_STEP; distance <= reach; distance += PROBE_STEP) {
			// Lifted slightly so that slabs and carpets do not count as walls.
			Vec3d at = feet.add(heading.x * distance, 0.55, heading.z * distance);
			Box box = Entities.boxAt(player, at);
			if (!world.isSpaceEmpty(player, box)) {
				return false;
			}
			if (needsGround && (world.containsFluid(box.stretch(0, -2.1, 0))
					|| world.raycast(new RaycastContext(at, at.add(0, -2.1, 0), RaycastContext.ShapeType.COLLIDER,
							RaycastContext.FluidHandling.NONE, player)).getType() == HitResult.Type.MISS)) {
				return false;
			}
		}
		return true;
	}

	/** A high jump from the ground, or one extra jump in mid-air. */
	public static boolean jump(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input, Runnable interrupt) {
		return Entities.airborne(player) ? airJump(combat, player, fighter, input, interrupt)
				: groundJump(combat, player, fighter, input, interrupt);
	}

	/** The Combat Jump. Also accepted just after leaving the ground, as the jump key arrives a bit late. */
	public static boolean groundJump(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input, Runnable interrupt) {
		CombatConfig.Movement settings = combat.config().movement;
		if (!settings.combatJump || !fighter.cooldowns.isReady(JUMP_KEY, combat.now())
				|| (Entities.airborne(player) && !fighter.groundedWithin(combat.now(), 8))) {
			return false;
		}
		launch(combat, player, fighter, input, false, interrupt);
		combat.setCooldown(player, fighter, JUMP_KEY, combat.config().cooldownTicks(settings.jumpCooldownTicks));
		return true;
	}

	/** One extra jump per airtime. No cooldown: landing is what restores it. */
	public static boolean airJump(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input, Runnable interrupt) {
		if (!combat.config().movement.combatJump || !Entities.airborne(player) || !fighter.useAirJump()) {
			return false;
		}
		launch(combat, player, fighter, input, true, interrupt);
		return true;
	}

	private static void launch(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter,
			InputFlags input, boolean airborne, Runnable interrupt) {
		double ahead = (input.forward() || input.back() || input.strafing()) ? 0.42 : 0;
		Vec3d heading = Entities.vec(MovementMath.vector(input, player.getYaw(), MovementMath.Direction.FORWARD));
		double up = airborne ? 0.62 : 0.74;
		interrupt.run();
		combat.motion(player, MotionPayload.Mode.STOP, new Vec3d(heading.x * ahead, up, heading.z * ahead), 1);
		combat.animate(player, airborne ? AnimationIds.AIR_JUMP : AnimationIds.COMBAT_JUMP);
		fighter.guardFall(player.getY(), combat.now());
		fighter.expectLanding(combat.now(), 6, false);
		ServerEffects.send(Entities.world(player), EffectType.JUMP_BURST, Entities.feet(player), new Vec3d(0, 1, 0),
				0.8f, player, null);
		ServerEffects.sound(Entities.world(player), Entities.feet(player), ModSounds.JUMP, 0.7f, airborne ? 1.3f : 1.0f);
	}

	private static void effects(ServerPlayerEntity player, EffectType type, Vec3d heading) {
		ServerEffects.send(Entities.world(player), type, Entities.feet(player), heading, 0.8f, player, null);
		ServerEffects.sound(Entities.world(player), Entities.feet(player), ModSounds.DASH, 0.7f, 1.1f);
	}
}
