package com.pixygaming.handcombat.config;

import com.pixygaming.handcombat.combat.MoveId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Server-authoritative gameplay settings, stored in {@code config/pixyhandcombat.json}.
 * Field names are the JSON keys.
 */
public final class CombatConfig {
	/** Multiplies the damage of every attack. */
	public double damageMultiplier = 1.0;
	/** Multiplies the knockback and launch strength of every attack. */
	public double knockbackMultiplier = 1.0;
	/** Multiplies every cooldown. 0 removes cooldowns. */
	public double cooldownMultiplier = 1.0;
	/** Multiplies the reach of every attack. */
	public double rangeMultiplier = 1.0;
	/** Ticks (20 per second) allowed between landed moves before a combo resets. */
	public int comboWindowTicks = 30;
	/** Hits dealing at least this much damage interrupt the victim's current attack. */
	public double interruptDamage = 4.0;
	/** Stops aerial abilities and launches from causing extra fall damage near their starting height. */
	public boolean protectAerialFallDamage = true;
	/** Area damage around a Sky Slam landing. 0 disables it. */
	public double slamShockwaveDamage = 2.0;
	/** Extra damage when a thrown opponent lands. */
	public double throwLandingDamage = 2.0;

	public Targeting targeting = new Targeting();
	public Charge charge = new Charge();
	public Rage rage = new Rage();
	public Movement movement = new Movement();
	/** Per-move settings keyed by move id. */
	public Map<String, MoveTuning> moves = new LinkedHashMap<>();

	/** Which entities attacks may affect. */
	public static final class Targeting {
		public boolean players = true;
		public boolean hostileMobs = true;
		public boolean passiveMobs = true;
		public boolean armorStands = false;
		/** Your own tamed animals. */
		public boolean ownPets = false;
		/** Players and mobs on your scoreboard team. */
		public boolean teammates = false;
		/** Entity ids that can never be attacked. */
		public List<String> blacklist = new ArrayList<>();
		/** Entity ids that can never be grabbed. */
		public List<String> grabBlacklist = new ArrayList<>(List.of(
				"minecraft:ender_dragon", "minecraft:wither", "minecraft:warden", "minecraft:shulker"));
		public double grabMaxWidth = 1.6;
		public double grabMaxHeight = 3.0;
	}

	public static final class Charge {
		public int minTicks = 6;
		public int maxTicks = 40;
	}

	public static final class Rage {
		public boolean enabled = true;
		public int durationTicks = 240;
		/** Starts counting when Rage Mode ends. */
		public int cooldownTicks = 1200;
		public double damageMultiplier = 1.25;
		public double knockbackMultiplier = 1.15;
	}

	public static final class Movement {
		public boolean dash = true;
		public boolean dodge = true;
		public boolean airDash = true;
		public boolean combatJump = true;
		public int dashCooldownTicks = 20;
		public int dodgeCooldownTicks = 30;
		public int jumpCooldownTicks = 14;
		/** Ticks of protection from entity attacks during a dodge. */
		public int dodgeInvulnerableTicks = 7;
		public double dashSpeed = 1.0;
	}

	/** Tunable values of one move. */
	public static final class MoveTuning {
		public boolean enabled = true;
		public double damage;
		/** Damage of the last hit of a multi-hit move, or the full-charge damage of the Charged Punch. */
		public double finalDamage;
		public double knockback;
		public double range;
		public int cooldownTicks;

		public static MoveTuning defaults(MoveId move) {
			MoveTuning t = new MoveTuning();
			t.damage = move.defaultDamage();
			t.finalDamage = move.defaultFinalDamage();
			t.knockback = move.defaultKnockback();
			t.range = move.defaultRange();
			t.cooldownTicks = move.defaultCooldown();
			return t;
		}
	}

	public static CombatConfig createDefault() {
		CombatConfig config = new CombatConfig();
		config.sanitize();
		return config;
	}

	/** Settings for a move; always non-null after {@link #sanitize()}. */
	public MoveTuning move(MoveId id) {
		MoveTuning t = moves.get(id.key());
		return t != null ? t : MoveTuning.defaults(id);
	}

	/** Cooldown of a move in ticks after the global multiplier. */
	public int cooldownTicks(int base) {
		return (int) Math.round(base * cooldownMultiplier);
	}

	/** Fills in anything missing and clamps values to safe limits. Safe to call repeatedly. */
	public void sanitize() {
		damageMultiplier = clamp(damageMultiplier, 0, 20, 1);
		knockbackMultiplier = clamp(knockbackMultiplier, 0, 5, 1);
		cooldownMultiplier = clamp(cooldownMultiplier, 0, 20, 1);
		rangeMultiplier = clamp(rangeMultiplier, 0.25, 3, 1);
		comboWindowTicks = (int) clamp(comboWindowTicks, 5, 200, 30);
		interruptDamage = clamp(interruptDamage, 0, 1000, 4);
		slamShockwaveDamage = clamp(slamShockwaveDamage, 0, 100, 2);
		throwLandingDamage = clamp(throwLandingDamage, 0, 100, 2);
		if (targeting == null) targeting = new Targeting();
		if (targeting.blacklist == null) targeting.blacklist = new ArrayList<>();
		if (targeting.grabBlacklist == null) targeting.grabBlacklist = new ArrayList<>();
		targeting.grabMaxWidth = clamp(targeting.grabMaxWidth, 0, 10, 1.6);
		targeting.grabMaxHeight = clamp(targeting.grabMaxHeight, 0, 10, 3);
		if (charge == null) charge = new Charge();
		charge.minTicks = (int) clamp(charge.minTicks, 0, 100, 6);
		charge.maxTicks = (int) clamp(charge.maxTicks, charge.minTicks + 1, 200, 40);
		if (rage == null) rage = new Rage();
		// Rage Mode is deliberately capped so it can never be made permanent.
		rage.durationTicks = (int) clamp(rage.durationTicks, 20, 1200, 240);
		rage.cooldownTicks = (int) clamp(rage.cooldownTicks, 100, 72000, 1200);
		rage.damageMultiplier = clamp(rage.damageMultiplier, 1, 5, 1.25);
		rage.knockbackMultiplier = clamp(rage.knockbackMultiplier, 1, 3, 1.15);
		if (movement == null) movement = new Movement();
		movement.dashCooldownTicks = (int) clamp(movement.dashCooldownTicks, 0, 1200, 20);
		movement.dodgeCooldownTicks = (int) clamp(movement.dodgeCooldownTicks, 0, 1200, 30);
		movement.jumpCooldownTicks = (int) clamp(movement.jumpCooldownTicks, 0, 1200, 14);
		movement.dodgeInvulnerableTicks = (int) clamp(movement.dodgeInvulnerableTicks, 0, 20, 7);
		movement.dashSpeed = clamp(movement.dashSpeed, 0.2, 2.0, 1.0);

		Map<String, MoveTuning> complete = new LinkedHashMap<>();
		for (MoveId id : MoveId.values()) {
			MoveTuning t = moves == null ? null : moves.get(id.key());
			if (t == null) {
				t = MoveTuning.defaults(id);
			}
			// A value left out of a hand-written entry reads as 0; restore the default for those that cannot be 0.
			if (t.range <= 0) t.range = id.defaultRange();
			t.range = clamp(t.range, 0.5, 32, id.defaultRange());
			t.damage = clamp(t.damage, 0, 1000, id.defaultDamage());
			t.finalDamage = clamp(t.finalDamage, 0, 1000, id.defaultFinalDamage());
			t.knockback = clamp(t.knockback, 0, 10, id.defaultKnockback());
			t.cooldownTicks = (int) clamp(t.cooldownTicks, 0, 72000, id.defaultCooldown());
			complete.put(id.key(), t);
		}
		moves = complete;
	}

	private static double clamp(double value, double min, double max, double fallback) {
		if (Double.isNaN(value) || Double.isInfinite(value)) {
			return fallback;
		}
		return Math.max(min, Math.min(max, value));
	}
}
