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
import com.pixygaming.handcombat.utility.TeleportCandidates;
import com.pixygaming.handcombat.utility.Vec3;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

import java.util.List;

/** Vanish, reappear behind the opponent and punch. Never moves a player into or through blocks. */
public final class TeleportStrikeAction extends CombatAction {
	private static final int BLINK_TICK = 3;
	private static final double STRIKE_REACH = 4.0;

	private LivingEntity target;

	public TeleportStrikeAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.TELEPORT_STRIKE);
	}

	@Override
	public boolean start() {
		List<LivingEntity> found = Targeting.find(player, range(), move.halfAngle(), 1);
		if (found.isEmpty()) {
			player.sendMessage(Text.translatable("message.pixyhandcombat.no_target"), true);
			return false;
		}
		target = found.get(0);
		if (destination() == null) {
			player.sendMessage(Text.translatable("message.pixyhandcombat.no_room"), true);
			return false;
		}
		ServerEffects.send(world, EffectType.TELEPORT_VANISH, Entities.center(player), Vec3d.ZERO, 1.0f, player, null);
		return super.start();
	}

	@Override
	protected boolean onTick(int tick) {
		if (tick == BLINK_TICK && !blink()) {
			combat.animate(player, AnimationIds.STOP);
			return false;
		}
		if (tick == move.hitTicks()[0]) {
			if (TargetFilter.canTarget(player, target) && player.squaredDistanceTo(target) <= sq(STRIKE_REACH + target.getWidth())
					&& player.canSee(target)) {
				strike(target, tuning().damage, tuning().knockback, move.lift(), toward(target), ImpactLevel.HEAVY);
			}
			endOfAttack();
		}
		return tick < move.duration();
	}

	private boolean blink() {
		if (!TargetFilter.canTarget(player, target) || player.squaredDistanceTo(target) > sq(range() + 4)) {
			return false;
		}
		Vec3d destination = destination();
		if (destination == null) {
			return false;
		}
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
		return true;
	}

	/** The best free spot behind the target, or {@code null}. */
	private Vec3d destination() {
		float facing = target instanceof PlayerEntity ? target.getYaw() : target.bodyYaw;
		double combined = (target.getWidth() + player.getWidth()) / 2;
		boolean needsGround = !Entities.airborne(target);
		for (Vec3 candidate : TeleportCandidates.behind(Entities.pure(Entities.feet(target)), facing, combined)) {
			Vec3d pos = Entities.vec(candidate);
			if (isSafe(pos, needsGround)) {
				return pos;
			}
		}
		return null;
	}

	private boolean isSafe(Vec3d pos, boolean needsGround) {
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
		// The spot must be visible from the target, so the strike never ends up behind a wall.
		if (blocked(Entities.center(target), pos.add(0, player.getHeight() * 0.55, 0))) {
			return false;
		}
		// Do not drop the attacker into a ravine or the void.
		return !needsGround || blocked(pos.add(0, 0.1, 0), pos.add(0, -3.0, 0));
	}

	private boolean blocked(Vec3d from, Vec3d to) {
		return world.raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER,
				RaycastContext.FluidHandling.NONE, player)).getType() != HitResult.Type.MISS;
	}

	private static double sq(double v) {
		return v * v;
	}
}
