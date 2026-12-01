package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

/** The power-up pose that switches on Rage Mode. The mode itself is timed by the combat manager. */
public final class RageActivationAction extends CombatAction {
	private static final int BURST_TICK = 10;
	private static final int DURATION = 24;

	public RageActivationAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter) {
		// Not an attack, so there is no move; everything that would read one is overridden or unused.
		super(combat, player, fighter, null);
	}

	@Override
	public boolean start() {
		CombatConfig.Rage rage = combat.config().rage;
		combat.animate(player, AnimationIds.RAGE_ACTIVATE);
		combat.beginRage(player, fighter, rage.durationTicks);
		ServerEffects.sound(world, Entities.center(player), ModSounds.RAGE, 1.0f, 0.9f);
		return true;
	}

	@Override
	protected boolean onTick(int tick) {
		if (tick == BURST_TICK) {
			ServerEffects.send(world, EffectType.RAGE_BURST, Entities.center(player), new Vec3d(0, 1, 0), 1.5f,
					player, null);
		}
		return tick < DURATION;
	}

	@Override
	public int cancelTick() {
		return DURATION - 6;
	}
}
