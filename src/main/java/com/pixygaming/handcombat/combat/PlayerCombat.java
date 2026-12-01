package com.pixygaming.handcombat.combat;

import com.pixygaming.handcombat.abilities.CombatAction;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.UUID;

/** Server-side combat state of one player. Nothing here is saved, so no state survives a restart. */
public final class PlayerCombat {
	/** An input that arrived slightly too early and will run as soon as the current move allows. */
	public record Buffered(ActionType type, InputFlags input, long expires) {
	}

	/** A pending touchdown after an aerial move. */
	public record Landing(long notBefore, long expires, boolean impact) {
	}

	public final UUID id;
	public final CooldownTracker cooldowns = new CooldownTracker();
	public final ComboTracker combo = new ComboTracker();
	public final MoveSelector selector = new MoveSelector();

	ServerPlayerEntity player;
	CombatAction action;
	Buffered buffered;
	Landing landing;
	long rageEnds;
	long invulnerableUntil;
	boolean airDashUsed;
	boolean airJumpUsed;
	int airHovers;
	double fallGuardFloor;
	long fallGuardUntil;
	int inputsThisTick;

	PlayerCombat(ServerPlayerEntity player) {
		this.id = player.getUuid();
		this.player = player;
	}

	public boolean raging(long now) {
		return now < rageEnds;
	}

	public boolean useAirDash() {
		if (airDashUsed) return false;
		airDashUsed = true;
		return true;
	}

	public boolean useAirJump() {
		if (airJumpUsed) return false;
		airJumpUsed = true;
		return true;
	}

	/** Mid-air attacks hang the fighter in place a limited number of times per jump. */
	public boolean useAirHover() {
		if (airHovers >= 5) return false;
		airHovers++;
		return true;
	}

	/** Cancels fall damage until this fighter lands or drops below {@code currentY}. */
	public void guardFall(double currentY, long now) {
		if (now >= fallGuardUntil) {
			fallGuardFloor = currentY - 1.5;
		} else {
			fallGuardFloor = Math.min(fallGuardFloor, currentY - 1.5);
		}
		fallGuardUntil = now + 100;
	}

	public void expectLanding(long now, int minimumTicks, boolean impact) {
		landing = new Landing(now + minimumTicks, now + 120, impact || (landing != null && landing.impact()));
	}

	public void setInvulnerableUntil(long tick) {
		invulnerableUntil = tick;
	}

	/** Forgets everything except cooldowns, e.g. after death or changing dimension. */
	void resetTransient() {
		action = null;
		buffered = null;
		landing = null;
		invulnerableUntil = 0;
		airDashUsed = false;
		airJumpUsed = false;
		airHovers = 0;
		fallGuardUntil = 0;
		combo.reset();
		selector.reset();
	}
}
