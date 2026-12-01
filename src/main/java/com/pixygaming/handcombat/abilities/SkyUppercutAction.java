package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.ImpactLevel;
import com.pixygaming.handcombat.combat.MoveId;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.Targeting;
import com.pixygaming.handcombat.entity.VictimTracker;
import com.pixygaming.handcombat.networking.MotionPayload;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** Launches the opponent skyward and carries the attacker up after them for follow-up attacks. */
public final class SkyUppercutAction extends CombatAction {
	public SkyUppercutAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.SKY_UPPERCUT);
	}

	@Override
	protected boolean onTick(int tick) {
		if (tick == move.hitTicks()[0]) {
			Vec3d forward = Entities.forward(player);
			for (LivingEntity target : Targeting.find(player, range(), move.halfAngle(), 1)) {
				if (strike(target, tuning().damage, tuning().knockback, move.lift(), forward, ImpactLevel.HEAVY)) {
					combat.victims().add(target, player, VictimTracker.Kind.LAUNCHED);
					ServerEffects.send(world, EffectType.LAUNCH, Entities.feet(target), new Vec3d(0, 1, 0), 1.2f,
							player, target);
					// Rise slightly slower than the target so they stay just above for the follow-up.
					combat.motion(player, MotionPayload.Mode.STOP,
							new Vec3d(forward.x * 0.1, 0.95 * Math.min(1.2, knockbackScale()), forward.z * 0.1), 1);
					fighter.guardFall(player.getY(), combat.now());
					fighter.expectLanding(combat.now(), 8, false);
				}
			}
			endOfAttack();
		}
		return tick < move.duration();
	}
}
