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
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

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
		if (Blink.behind(world, player, target) == null) {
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
		Vec3d destination = Blink.behind(world, player, target);
		if (destination == null) {
			return false;
		}
		Blink.go(combat, player, fighter, target, destination);
		return true;
	}

	private static double sq(double v) {
		return v * v;
	}
}
