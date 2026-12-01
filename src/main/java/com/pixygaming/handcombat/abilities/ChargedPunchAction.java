package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.ImpactLevel;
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

/** Hold to charge, release to strike. The server measures the charge, so it cannot be faked. */
public final class ChargedPunchAction extends CombatAction {
	/** Knockback of a full charge relative to the configured uncharged knockback. */
	private static final double FULL_KNOCKBACK_SCALE = 3.2;

	private int releasedAt = -1;
	private float level;
	private boolean aborted;

	public ChargedPunchAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		super(combat, player, fighter, MoveId.CHARGED_PUNCH);
	}

	@Override
	public boolean start() {
		combat.animate(player, AnimationIds.CHARGE_HOLD);
		combat.beginCharge(player, combat.config().charge.maxTicks + ChargeMath.OVERHOLD_TICKS);
		ServerEffects.sound(world, Entities.center(player), ModSounds.CHARGE_START, 0.7f, 1.0f);
		return true;
	}

	public boolean charging() {
		return releasedAt < 0 && !aborted;
	}

	/** Fires the punch, or quietly gives up if the key was only tapped. */
	public void release() {
		if (!charging()) {
			return;
		}
		CombatConfig.Charge charge = combat.config().charge;
		float reached = ChargeMath.level(age(), charge.minTicks, charge.maxTicks);
		combat.endCharge(player);
		if (reached < 0) {
			aborted = true;
			combat.animate(player, AnimationIds.STOP);
			return;
		}
		level = reached;
		releasedAt = age();
		combat.animate(player, move.animation());
		combat.setCooldown(player, fighter, move.key(), combat.config().cooldownTicks(tuning().cooldownTicks));
		ServerEffects.sound(world, Entities.center(player), ModSounds.CHARGE_RELEASE, 0.6f + 0.4f * level,
				1.3f - 0.4f * level);
		hoverIfAirborne();
	}

	@Override
	protected boolean onTick(int tick) {
		if (aborted) {
			return false;
		}
		if (releasedAt < 0) {
			if (tick >= combat.config().charge.maxTicks + ChargeMath.OVERHOLD_TICKS) {
				release();
			}
			return !aborted;
		}
		int since = tick - releasedAt;
		if (since == move.hitTicks()[0]) {
			punch();
			endOfAttack();
		}
		return since < move.duration();
	}

	private void punch() {
		CombatConfig.MoveTuning tuning = tuning();
		double damage = ChargeMath.interpolate((float) tuning.damage, (float) tuning.finalDamage, level);
		double knockback = ChargeMath.interpolate((float) tuning.knockback,
				(float) (tuning.knockback * FULL_KNOCKBACK_SCALE), level);
		double reach = range() + 0.8 * level;
		int stage = ChargeMath.stage(level);
		Vec3d look = player.getRotationVector();
		Vec3d fist = player.getEyePos().add(look.multiply(1.4)).add(0, -0.35, 0);
		ServerEffects.send(world, EffectType.CHARGE_RELEASE, fist, look, 0.5f * stage, player, null);
		for (LivingEntity target : Targeting.find(player, reach, move.halfAngle(), stage == 3 ? 3 : 1)) {
			strike(target, damage, knockback, move.lift() * stage, toward(target),
					stage == 1 ? ImpactLevel.MEDIUM : ImpactLevel.HEAVY);
		}
	}

	@Override
	public int cancelTick() {
		return releasedAt < 0 ? Integer.MAX_VALUE : releasedAt + move.cancelTick();
	}

	@Override
	public void cancel() {
		combat.endCharge(player);
		super.cancel();
	}

	@Override
	public void finish() {
		combat.endCharge(player);
	}
}
