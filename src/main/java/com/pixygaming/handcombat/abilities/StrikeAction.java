package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.ImpactLevel;
import com.pixygaming.handcombat.combat.MoveCategory;
import com.pixygaming.handcombat.combat.MoveId;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.Targeting;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/**
 * Punches, kicks, the flurry finisher and the Rapid Punch: one or more hit frames taken from the move
 * table. Every hit but the last holds the opponent in place; the last one knocks them away.
 */
public final class StrikeAction extends CombatAction {
	public StrikeAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter, MoveId move) {
		super(combat, player, fighter, move);
	}

	@Override
	public boolean start() {
		super.start();
		hoverIfAirborne();
		return true;
	}

	@Override
	protected boolean onTick(int tick) {
		int index = move.hitIndexAt(tick);
		// The whoosh leads each hit frame by two ticks.
		if (move.hitIndexAt(tick + 2) >= 0 || (tick == 1 && move.hitIndexAt(2) >= 0)) {
			swingEffects();
		}
		if (index >= 0) {
			resolve(index);
		}
		return tick < move.duration();
	}

	private void swingEffects() {
		Vec3d front = player.getEyePos().add(player.getRotationVector().multiply(1.1)).add(0, -0.35, 0);
		ServerEffects.send(world, EffectType.WHOOSH, front, player.getRotationVector(), move.impact().intensity(),
				player, null);
		ServerEffects.sound(world, front, ModSounds.WHOOSH, 0.35f, move.category() == MoveCategory.KICK ? 0.8f : 1.2f);
	}

	private void resolve(int index) {
		CombatConfig.MoveTuning tuning = tuning();
		boolean last = index == move.hitCount() - 1;
		boolean multi = move.hitCount() > 1;
		double damage = multi && last ? tuning.finalDamage : tuning.damage;
		double knockback = last ? tuning.knockback : 0;
		double lift = last ? move.lift() : 0;
		ImpactLevel impact = last ? move.impact() : ImpactLevel.LIGHT;

		for (LivingEntity target : Targeting.find(player, range(), move.halfAngle(), move.maxTargets())) {
			Vec3d direction = toward(target);
			if (move == MoveId.HOOK_PUNCH) {
				// A right hook carries the opponent sideways, to the attacker's left.
				Vec3d forward = Entities.forward(player);
				direction = direction.add(new Vec3d(forward.z, 0, -forward.x).multiply(0.8)).normalize();
			}
			strike(target, damage, knockback, lift, direction, impact);
		}
		if (last) {
			endOfAttack();
		}
	}
}
