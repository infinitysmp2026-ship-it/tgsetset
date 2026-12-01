package com.pixygaming.handcombat.abilities;

import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.combat.CombatManager;
import com.pixygaming.handcombat.combat.ComboType;
import com.pixygaming.handcombat.combat.DamageService;
import com.pixygaming.handcombat.combat.ImpactLevel;
import com.pixygaming.handcombat.combat.MoveCategory;
import com.pixygaming.handcombat.combat.MoveId;
import com.pixygaming.handcombat.combat.PlayerCombat;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.networking.HudPayload;
import com.pixygaming.handcombat.networking.MotionPayload;
import com.pixygaming.handcombat.networking.ServerSender;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

/**
 * Something a fighter is doing over several server ticks. One instance per use. Actions that deal no
 * damage have no {@link MoveId}; they must override {@link #start()} and {@link #cancelTick()}.
 *
 * <p>Life cycle: {@link #start()}, then {@link #tick()} once per server tick until it returns false,
 * then {@link #finish()}; or {@link #cancel()} at any point if interrupted.
 */
public abstract class CombatAction {
	protected final CombatManager combat;
	protected final ServerPlayerEntity player;
	protected final PlayerCombat fighter;
	protected final ServerWorld world;
	protected final MoveId move;
	private int age;
	private ComboType combo;
	private boolean landedAnyHit;

	protected CombatAction(CombatManager combat, ServerPlayerEntity player, PlayerCombat fighter, MoveId move) {
		this.combat = combat;
		this.player = player;
		this.fighter = fighter;
		this.world = Entities.world(player);
		this.move = move;
	}

	/** @return false if the action cannot happen, e.g. no valid target; no cooldown is spent then */
	public boolean start() {
		combat.animate(player, move.animation());
		return true;
	}

	public final boolean tick() {
		age++;
		return onTick(age);
	}

	/** @return true to keep running */
	protected abstract boolean onTick(int tick);

	/** Normal end. */
	public void finish() {
	}

	/** Interrupted: release anything held and ease the animation out. */
	public void cancel() {
		combat.animate(player, AnimationIds.STOP);
	}

	public final int age() {
		return age;
	}

	/** First tick at which another action may replace this one. */
	public int cancelTick() {
		return move.cancelTick();
	}

	/** Whether taking a heavy hit stops this action. */
	public boolean interruptible() {
		return true;
	}

	public final MoveId move() {
		return move;
	}

	public final ServerWorld world() {
		return world;
	}

	// ------------------------------------------------------------------ shared helpers

	protected CombatConfig.MoveTuning tuning() {
		return combat.config().move(move);
	}

	protected double range() {
		return tuning().range * combat.config().rangeMultiplier;
	}

	protected double damageScale() {
		double scale = combat.config().damageMultiplier;
		return fighter.raging(combat.now()) ? scale * combat.config().rage.damageMultiplier : scale;
	}

	protected double knockbackScale() {
		double scale = combat.config().knockbackMultiplier;
		return fighter.raging(combat.now()) ? scale * combat.config().rage.knockbackMultiplier : scale;
	}

	/** Horizontal direction from the fighter to the target, or straight ahead when they overlap. */
	protected Vec3d toward(LivingEntity target) {
		Vec3d flat = Entities.feet(target).subtract(Entities.feet(player)).multiply(1, 0, 1);
		return flat.lengthSquared() < 1.0e-4 ? Entities.forward(player) : flat.normalize();
	}

	/**
	 * Resolves one blow against a target: damage, combo bonus, knockback, juggling, sound and effects.
	 *
	 * @param direction horizontal unit knockback direction
	 * @param knockback horizontal strength; 0 holds the target in place for the next hit of a flurry
	 * @param lift      extra upward speed
	 * @return whether the hit landed
	 */
	protected boolean strike(LivingEntity target, double damage, double knockback, double lift, Vec3d direction,
			ImpactLevel impact) {
		long now = combat.now();
		if (!landedAnyHit) {
			combo = fighter.combo.preview(move, target.getId(), now);
		}
		double damageScale = damageScale() * (combo == null ? 1 : combo.damageScale());
		double knockbackScale = knockbackScale() * (combo == null ? 1 : combo.knockbackScale());

		Vec3d velocity;
		boolean pin = knockback <= 0 && lift <= 0;
		if (pin) {
			velocity = new Vec3d(0, Entities.airborne(target) ? 0.12 : 0, 0);
		} else {
			double horizontal = knockback * 0.85 * knockbackScale;
			double upward = Math.min(0.4, 0.18 * knockback) + lift * knockbackScale
					+ (combo == null ? 0 : combo.bonusLift());
			velocity = new Vec3d(direction.x * horizontal, upward, direction.z * horizontal);
		}
		boolean juggled = move != MoveId.SKY_UPPERCUT && move != MoveId.SKY_SLAM && move != MoveId.GRAB
				&& combat.victims().juggle(target);
		if (juggled) {
			velocity = new Vec3d(velocity.x * 0.25, 0.34, velocity.z * 0.25);
		}
		if (!DamageService.hit(player, target, (float) (damage * damageScale), velocity)) {
			return false;
		}
		if (juggled) {
			combat.motion(player, MotionPayload.Mode.HOVER, Vec3d.ZERO, 10);
			fighter.guardFall(player.getY(), now);
		}
		if (impact == ImpactLevel.HEAVY && !juggled) {
			combat.reactToHit(target);
		} else if (!juggled) {
			combat.flinch(target);
		}
		impactEffects(target, impact);
		if (!landedAnyHit) {
			landedAnyHit = true;
			fighter.combo.record(move, target.getId(), now, combat.config().comboWindowTicks);
			announceCombo(target);
		}
		return true;
	}

	private void impactEffects(LivingEntity target, ImpactLevel impact) {
		Vec3d center = Entities.center(target);
		Vec3d from = player.getEyePos();
		Vec3d point = center.add(from.subtract(center).normalize().multiply(target.getWidth() * 0.5));
		boolean kick = move.category() == MoveCategory.KICK;
		EffectType type = impact == ImpactLevel.HEAVY ? EffectType.HEAVY_IMPACT
				: kick ? EffectType.KICK_IMPACT : EffectType.PUNCH_IMPACT;
		ServerEffects.send(world, type, point, toward(target), impact.intensity(), player, target);
		ServerEffects.sound(world, point,
				impact == ImpactLevel.HEAVY ? ModSounds.HEAVY_HIT : kick ? ModSounds.KICK_HIT : ModSounds.PUNCH_HIT,
				0.6f + 0.4f * impact.intensity(), 1.1f - 0.25f * impact.intensity());
	}

	private void announceCombo(LivingEntity target) {
		if (combo != null) {
			ServerSender.toPlayer(player, new HudPayload(HudPayload.Kind.COMBO.ordinal(), combo.translationKey(),
					fighter.combo.count(combat.now())));
			ServerEffects.send(world, EffectType.COMBO_FINISH, Entities.center(target), toward(target), 1.2f,
					player, target);
		} else {
			ServerSender.toPlayer(player, new HudPayload(HudPayload.Kind.COMBO.ordinal(), "",
					fighter.combo.count(combat.now())));
		}
	}

	/** Call when the action's last chance to hit has passed: a whiff breaks the combo chain. */
	protected void endOfAttack() {
		if (!landedAnyHit) {
			fighter.combo.reset();
		}
	}

	/** Hangs the fighter in the air briefly so aerial attacks can chain. */
	protected void hoverIfAirborne() {
		if (Entities.airborne(player) && fighter.useAirHover()) {
			combat.motion(player, MotionPayload.Mode.HOVER, Vec3d.ZERO, 8);
			fighter.guardFall(player.getY(), combat.now());
			fighter.expectLanding(combat.now(), 4, false);
		}
	}
}
