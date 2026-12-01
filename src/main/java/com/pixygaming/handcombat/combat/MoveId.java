package com.pixygaming.handcombat.combat;

import static com.pixygaming.handcombat.combat.ImpactLevel.HEAVY;
import static com.pixygaming.handcombat.combat.ImpactLevel.LIGHT;
import static com.pixygaming.handcombat.combat.ImpactLevel.MEDIUM;
import static com.pixygaming.handcombat.combat.MoveCategory.KICK;
import static com.pixygaming.handcombat.combat.MoveCategory.PUNCH;
import static com.pixygaming.handcombat.combat.MoveCategory.SPECIAL;

/**
 * Every attack in the mod, with its frame data and default balance values.
 *
 * <p>Timings ({@link #duration()}, {@link #cancelTick()}, {@link #hitTicks()}) are fixed because the
 * animation files are authored against them. Damage, knockback, range and cooldown are defaults that
 * the server config can override.
 */
public enum MoveId {
	// key, category, animation, duration, cancel, hit ticks, damage, final damage, knockback, lift, range, half angle, targets, cooldown, impact
	LEFT_PUNCH("left_punch", PUNCH, "left_punch", 8, 5, ticks(3), 2.5f, 2.5f, 0.25f, 0.0f, 3.0, 45, 1, 8, LIGHT),
	RIGHT_PUNCH("right_punch", PUNCH, "right_punch", 9, 6, ticks(4), 3.0f, 3.0f, 0.30f, 0.0f, 3.0, 45, 1, 9, LIGHT),
	HEAVY_PUNCH("heavy_punch", PUNCH, "heavy_punch", 18, 14, ticks(9), 6.5f, 6.5f, 0.95f, 0.08f, 3.2, 45, 1, 28, HEAVY),
	QUICK_PUNCH("quick_punch", PUNCH, "quick_punch", 6, 4, ticks(2), 1.5f, 1.5f, 0.15f, 0.0f, 3.0, 45, 1, 6, LIGHT),
	DOUBLE_PUNCH("double_punch", PUNCH, "double_punch", 14, 11, ticks(4, 9), 2.0f, 2.5f, 0.45f, 0.0f, 3.0, 45, 1, 18, MEDIUM),
	UPPERCUT("uppercut", PUNCH, "uppercut", 14, 10, ticks(6), 4.0f, 4.0f, 0.15f, 0.50f, 3.0, 50, 1, 20, MEDIUM),
	HOOK_PUNCH("hook_punch", PUNCH, "hook_punch", 12, 9, ticks(5), 4.0f, 4.0f, 0.55f, 0.05f, 3.0, 70, 1, 16, MEDIUM),
	FLURRY("flurry", PUNCH, "flurry", 24, 20, ticks(4, 8, 12, 18), 1.5f, 3.5f, 0.70f, 0.08f, 3.0, 50, 1, 40, MEDIUM),

	FRONT_KICK("front_kick", KICK, "front_kick", 12, 9, ticks(5), 3.5f, 3.5f, 0.75f, 0.05f, 3.4, 40, 1, 14, MEDIUM),
	ROUNDHOUSE_KICK("roundhouse_kick", KICK, "roundhouse_kick", 16, 12, ticks(8), 5.0f, 5.0f, 0.85f, 0.12f, 3.3, 75, 3, 22, HEAVY),
	SIDE_KICK("side_kick", KICK, "side_kick", 15, 12, ticks(7), 4.5f, 4.5f, 1.05f, 0.05f, 3.6, 40, 1, 20, MEDIUM),
	SPINNING_KICK("spinning_kick", KICK, "spinning_kick", 20, 16, ticks(11), 5.5f, 5.5f, 0.95f, 0.18f, 3.3, 180, 4, 34, HEAVY),
	JUMP_KICK("jump_kick", KICK, "jump_kick", 16, 12, ticks(6), 5.0f, 5.0f, 0.80f, 0.20f, 3.4, 55, 1, 22, MEDIUM),
	DOUBLE_KICK("double_kick", KICK, "double_kick", 20, 16, ticks(6, 13), 3.0f, 3.5f, 0.70f, 0.10f, 3.3, 55, 1, 28, MEDIUM),
	HEAVY_KICK("heavy_kick", KICK, "heavy_kick", 22, 18, ticks(12), 7.5f, 7.5f, 1.40f, 0.25f, 3.5, 50, 2, 45, HEAVY),

	RAPID_PUNCH("rapid_punch", SPECIAL, "rapid_punch", 40, 36, ticks(4, 7, 10, 13, 16, 19, 22, 25, 33), 1.0f, 5.5f, 1.10f, 0.15f, 3.2, 55, 1, 120, HEAVY),
	FLYING_KICK("flying_kick", KICK, "flying_kick", 22, 18, ticks(4), 7.0f, 7.0f, 0.60f, 0.15f, 3.0, 60, 1, 80, HEAVY),
	GRAB("grab", SPECIAL, "grab_reach", 28, 26, ticks(17), 5.0f, 5.0f, 1.40f, 0.45f, 2.8, 45, 1, 100, HEAVY),
	TELEPORT_STRIKE("teleport_strike", SPECIAL, "teleport_strike", 18, 15, ticks(10), 7.0f, 7.0f, 1.00f, 0.15f, 12.0, 25, 1, 140, HEAVY),
	SKY_UPPERCUT("sky_uppercut", SPECIAL, "sky_uppercut", 18, 12, ticks(6), 5.0f, 5.0f, 0.10f, 1.05f, 3.2, 55, 1, 90, HEAVY),
	SKY_SLAM("sky_slam", SPECIAL, "sky_slam", 26, 24, ticks(13), 8.0f, 8.0f, 0.35f, 0.0f, 7.0, 55, 1, 140, HEAVY),
	/** Damage and knockback are the uncharged values; the final values are the full-charge ones. */
	CHARGED_PUNCH("charged_punch", SPECIAL, "charged_punch", 16, 13, ticks(4), 5.0f, 14.0f, 0.60f, 0.12f, 3.2, 50, 1, 90, HEAVY);

	private final String key;
	private final MoveCategory category;
	private final String animation;
	private final int duration;
	private final int cancelTick;
	private final int[] hitTicks;
	private final float damage;
	private final float finalDamage;
	private final float knockback;
	private final float lift;
	private final double range;
	private final double halfAngle;
	private final int maxTargets;
	private final int cooldown;
	private final ImpactLevel impact;

	MoveId(String key, MoveCategory category, String animation, int duration, int cancelTick, int[] hitTicks,
			float damage, float finalDamage, float knockback, float lift, double range, double halfAngle,
			int maxTargets, int cooldown, ImpactLevel impact) {
		this.key = key;
		this.category = category;
		this.animation = animation;
		this.duration = duration;
		this.cancelTick = cancelTick;
		this.hitTicks = hitTicks;
		this.damage = damage;
		this.finalDamage = finalDamage;
		this.knockback = knockback;
		this.lift = lift;
		this.range = range;
		this.halfAngle = halfAngle;
		this.maxTargets = maxTargets;
		this.cooldown = cooldown;
		this.impact = impact;
	}

	private static int[] ticks(int... values) {
		return values;
	}

	public String key() {
		return key;
	}

	public MoveCategory category() {
		return category;
	}

	public String animation() {
		return animation;
	}

	public int duration() {
		return duration;
	}

	public int cancelTick() {
		return cancelTick;
	}

	public int[] hitTicks() {
		return hitTicks.clone();
	}

	/** Index of the hit scheduled on {@code tick}, or -1. */
	public int hitIndexAt(int tick) {
		for (int i = 0; i < hitTicks.length; i++) {
			if (hitTicks[i] == tick) {
				return i;
			}
		}
		return -1;
	}

	public int hitCount() {
		return hitTicks.length;
	}

	public float defaultDamage() {
		return damage;
	}

	public float defaultFinalDamage() {
		return finalDamage;
	}

	public float defaultKnockback() {
		return knockback;
	}

	public float lift() {
		return lift;
	}

	public double defaultRange() {
		return range;
	}

	public double halfAngle() {
		return halfAngle;
	}

	public int maxTargets() {
		return maxTargets;
	}

	public int defaultCooldown() {
		return cooldown;
	}

	public ImpactLevel impact() {
		return impact;
	}

	public static MoveId byKey(String key) {
		for (MoveId move : values()) {
			if (move.key.equals(key)) {
				return move;
			}
		}
		return null;
	}
}
