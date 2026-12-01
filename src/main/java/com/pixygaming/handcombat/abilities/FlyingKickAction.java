package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.ImpactLevel;
import com.pixygaming.handcombat.combat.MoveId;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.TargetFilter;
import com.pixygaming.handcombat.networking.MotionPayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;

/**
 * Flies forward foot first. The server tests the volume swept since the previous tick, so fast
 * movement cannot skip over a target.
 */
public final class FlyingKickAction extends CombatAction {
	private static final int FLIGHT_TICKS = 12;
	private static final int LAST_ACTIVE_TICK = 15;
	private static final double SPEED = 0.95;

	private Vec3d direction;
	private Box previous;
	private boolean connected;

	public FlyingKickAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.FLYING_KICK);
	}

	@Override
	public boolean start() {
		super.start();
		direction = Entities.forward(player);
		previous = player.getBoundingBox();
		double vertical = Math.max(-0.35, Math.min(0.65, player.getRotationVector().y * 0.6 + move.lift() + 0.08));
		combat.motion(player, MotionPayload.Mode.DASH,
				new Vec3d(direction.x * SPEED, vertical, direction.z * SPEED), FLIGHT_TICKS);
		fighter.guardFall(player.getY(), combat.now());
		fighter.expectLanding(combat.now(), 8, false);
		ServerEffects.send(world, EffectType.DASH, Entities.feet(player), direction, 1.0f, player, null);
		ServerEffects.sound(world, Entities.feet(player), ModSounds.DASH, 0.9f, 0.9f);
		return true;
	}

	@Override
	protected boolean onTick(int tick) {
		Box current = player.getBoundingBox();
		if (!connected && tick >= move.hitTicks()[0] && tick <= LAST_ACTIVE_TICK) {
			sweep(current);
		}
		if (!connected && tick < LAST_ACTIVE_TICK && tick % 2 == 0) {
			ServerEffects.send(world, EffectType.AIR_DASH, Entities.center(player), direction, 0.6f, player, null);
		}
		if (tick == LAST_ACTIVE_TICK) {
			endOfAttack();
		}
		previous = current;
		return tick < move.duration();
	}

	private void sweep(Box current) {
		double reach = Math.max(0.5, range() - 1.8);
		Box swept = previous.union(current).stretch(direction.x * reach, 0, direction.z * reach).expand(0.35, 0.25, 0.35);
		world.getEntitiesByClass(LivingEntity.class, swept,
						e -> TargetFilter.canTarget(player, e) && player.canSee(e))
				.stream()
				.min(Comparator.comparingDouble(e -> e.squaredDistanceTo(player)))
				.ifPresent(target -> {
					if (strike(target, tuning().damage, tuning().knockback, move.lift(), direction, ImpactLevel.HEAVY)) {
						connected = true;
						// Bounce off the target instead of flying through them.
						combat.motion(player, MotionPayload.Mode.STOP,
								new Vec3d(-direction.x * 0.18, 0.32, -direction.z * 0.18), 1);
					}
				});
	}

	@Override
	public void cancel() {
		combat.motion(player, MotionPayload.Mode.STOP, Vec3d.ZERO, 1);
		super.cancel();
	}
}
