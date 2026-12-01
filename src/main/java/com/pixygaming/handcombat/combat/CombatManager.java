package com.pixygaming.handcombat.combat;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.abilities.ChargeMath;
import com.pixygaming.handcombat.abilities.ChargedPunchAction;
import com.pixygaming.handcombat.abilities.CombatAction;
import com.pixygaming.handcombat.abilities.FlyingKickAction;
import com.pixygaming.handcombat.abilities.GrabAction;
import com.pixygaming.handcombat.abilities.RageActivationAction;
import com.pixygaming.handcombat.abilities.SkySlamAction;
import com.pixygaming.handcombat.abilities.SkyUppercutAction;
import com.pixygaming.handcombat.abilities.StrikeAction;
import com.pixygaming.handcombat.abilities.TeleportStrikeAction;
import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.config.CombatConfig;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModSounds;
import com.pixygaming.handcombat.effects.ServerEffects;
import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.Targeting;
import com.pixygaming.handcombat.entity.VictimTracker;
import com.pixygaming.handcombat.movement.MovementHandler;
import com.pixygaming.handcombat.networking.ActionPayload;
import com.pixygaming.handcombat.networking.AnimationPayload;
import com.pixygaming.handcombat.networking.FighterStatePayload;
import com.pixygaming.handcombat.networking.HudPayload;
import com.pixygaming.handcombat.networking.MotionPayload;
import com.pixygaming.handcombat.networking.ServerSender;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.Vec3d;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Server authority over all fighting: validates every input, runs the active actions and keeps the
 * lasting states (grabbed, charging, raging) consistent when players die, leave or change dimension.
 * Everything runs on the server thread.
 */
public final class CombatManager {
	private static final CombatManager INSTANCE = new CombatManager();
	private static final int BUFFER_LEAD_TICKS = 6;
	private static final int BUFFER_LIFE_TICKS = 8;
	private static final int MAX_INPUTS_PER_TICK = 6;
	/** The jump key gives a Combat Jump this long after the last blow given or taken. */
	private static final int ENGAGED_TICKS = 60;
	private static final double MELEE_SCAN_RANGE = 4.0;

	/** A victim being held, and who holds them. */
	private record Hold(LivingEntity victim, GrabAction by, long expires) {
	}

	private final Map<UUID, PlayerCombat> fighters = new HashMap<>();
	private final Map<UUID, Hold> holds = new HashMap<>();
	private final VictimTracker victims = new VictimTracker();
	private long now;

	private CombatManager() {
	}

	public static void register() {
		ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID, (payload, context) -> {
			ActionType type = ActionType.byId(payload.action());
			if (type != null) {
				INSTANCE.handleInput(context.player(), type, InputFlags.unpack(payload.flags()));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(INSTANCE::tick);
		// This event can arrive on a network thread, so hop to the server thread.
		ServerPlayConnectionEvents.DISCONNECT.register(
				(handler, server) -> server.execute(() -> INSTANCE.forget(handler.player)));
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			// A dodge avoids attacks, never environmental damage.
			PlayerCombat fighter = INSTANCE.fighters.get(entity.getUuid());
			return fighter == null || source.getAttacker() == null || INSTANCE.now >= fighter.invulnerableUntil;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && source.getAttacker() != null) {
				if (entity instanceof ServerPlayerEntity victim) {
					INSTANCE.fighters.computeIfAbsent(victim.getUuid(), id -> new PlayerCombat(victim)).lastEngaged =
							INSTANCE.now;
				}
				if (taken >= INSTANCE.config().interruptDamage) {
					INSTANCE.interrupt(entity);
				}
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> INSTANCE.onDeathOrLeaveWorld(entity));
		ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register(
				(player, origin, destination) -> INSTANCE.onDeathOrLeaveWorld(player));
		EntityTrackingEvents.START_TRACKING.register((tracked, viewer) -> INSTANCE.syncTo(tracked, viewer));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> INSTANCE.reset());
	}

	public CombatConfig config() {
		return PixyHandCombat.config();
	}

	/** Current server tick. */
	public long now() {
		return now;
	}

	public VictimTracker victims() {
		return victims;
	}

	// ------------------------------------------------------------------ input

	private void handleInput(ServerPlayerEntity player, ActionType type, InputFlags input) {
		now = Entities.world(player).getServer().getTicks();
		PlayerCombat fighter = fighters.computeIfAbsent(player.getUuid(), id -> new PlayerCombat(player));
		refresh(fighter, player);

		if (type == ActionType.CHARGE_CANCEL) {
			abandonCharge(fighter);
			return;
		}
		if (type == ActionType.CHARGE_RELEASE) {
			// Always honoured so a charge can never get stuck.
			if (!releaseCharge(fighter)) {
				return;
			}
			// The key was let go before there was a charge to fire: attack normally.
			type = ActionType.HEAVY;
		}
		if (++fighter.inputsThisTick > MAX_INPUTS_PER_TICK || !canFight(player)) {
			return;
		}
		if (type == ActionType.CHARGE_START) {
			fighter.chargeRefused = false;
		}
		CombatAction running = fighter.action;
		// Evading and grabbing take priority over holding a charge. The charge only ends if they happen.
		boolean busy = running != null && running.age() < running.cancelTick()
				&& !(isCharging(running) && replacesCharge(type));
		if (type == ActionType.SPACE_JUMP) {
			// Never buffered: a jump that happens late is worse than none.
			if (!busy && fighter.engaged(now, ENGAGED_TICKS)) {
				MovementHandler.groundJump(this, player, fighter, input, () -> endAction(fighter));
			}
			return;
		}
		if (busy) {
			if (type == ActionType.CHARGE_START) {
				// The key is being held, so the charge begins as soon as the current move allows.
				fighter.buffered = new PlayerCombat.Buffered(type, input, Long.MAX_VALUE);
			} else if (running.cancelTick() - running.age() <= BUFFER_LEAD_TICKS) {
				fighter.buffered = new PlayerCombat.Buffered(type, input, now + BUFFER_LIFE_TICKS);
			}
			return;
		}
		perform(player, fighter, type, input);
	}

	private static boolean isCharging(CombatAction action) {
		return action instanceof ChargedPunchAction charge && charge.charging();
	}

	private static boolean replacesCharge(ActionType type) {
		return switch (type) {
			case DASH, DODGE, JUMP, RANDOM_DODGE, GRAB, SHADOW_GRAB -> true;
			default -> false;
		};
	}

	/** @return true if releasing the key should become a heavy attack instead */
	private boolean releaseCharge(PlayerCombat fighter) {
		if (fighter.action instanceof ChargedPunchAction charge && charge.charging()) {
			if (charge.age() >= config().charge.minTicks) {
				charge.release();
				return false;
			}
			cancelAction(fighter);
			return true;
		}
		if (fighter.buffered != null && fighter.buffered.type() == ActionType.CHARGE_START) {
			fighter.buffered = null;
			return true;
		}
		boolean refused = fighter.chargeRefused;
		fighter.chargeRefused = false;
		return refused;
	}

	private void abandonCharge(PlayerCombat fighter) {
		fighter.chargeRefused = false;
		if (isCharging(fighter.action)) {
			cancelAction(fighter);
		} else if (fighter.buffered != null && fighter.buffered.type() == ActionType.CHARGE_START) {
			fighter.buffered = null;
		}
	}

	/** Bare hands, alive, on their own feet and not being held. */
	private boolean canFight(ServerPlayerEntity player) {
		return player.isAlive() && !player.isSpectator() && !player.hasVehicle() && !player.isSleeping()
				&& !player.isGliding() && player.getMainHandStack().isEmpty() && player.getOffHandStack().isEmpty()
				&& !isGrabbed(player);
	}

	private void perform(ServerPlayerEntity player, PlayerCombat fighter, ActionType type, InputFlags input) {
		fighter.buffered = null;
		// Movement only ends the running move if it really happens.
		Runnable interrupt = () -> {
			if (isCharging(fighter.action)) {
				cancelAction(fighter);
			} else {
				endAction(fighter);
			}
		};
		switch (type) {
			case DASH -> MovementHandler.dash(this, player, fighter, input, interrupt);
			case DODGE -> MovementHandler.dodge(this, player, fighter, input, interrupt);
			case RANDOM_DODGE -> MovementHandler.randomDodge(this, player, fighter, interrupt);
			case JUMP -> MovementHandler.jump(this, player, fighter, input, interrupt);
			case AIR_JUMP -> airJump(player, fighter, input, interrupt);
			case RAGE -> {
				if (config().rage.enabled && !fighter.raging(now) && fighter.cooldowns.isReady("rage", now)) {
					begin(fighter, new RageActivationAction(this, player, fighter));
				}
			}
			case HEAVY -> heavyAttack(player, fighter, input);
			default -> attack(player, fighter, type, input);
		}
	}

	/** Jump key in mid-air: a flying kick when sprinting at someone, else an extra jump, else a Sky Slam. */
	private void airJump(ServerPlayerEntity player, PlayerCombat fighter, InputFlags input, Runnable interrupt) {
		if (!Entities.airborne(player)) {
			return;
		}
		if (input.sprint() && input.forward() && ready(fighter, MoveId.FLYING_KICK)
				&& sees(player, MoveId.FLYING_KICK.defaultRange() + 4, MoveId.FLYING_KICK.halfAngle())
				&& startMove(player, fighter, MoveId.FLYING_KICK, false)) {
			return;
		}
		if (MovementHandler.airJump(this, player, fighter, input, interrupt)) {
			return;
		}
		if (ready(fighter, MoveId.SKY_SLAM) && sees(player, reach(MoveId.SKY_SLAM), MoveId.SKY_SLAM.halfAngle())) {
			startMove(player, fighter, MoveId.SKY_SLAM, false);
		}
	}

	private void heavyAttack(ServerPlayerEntity player, PlayerCombat fighter, InputFlags input) {
		List<LivingEntity> slam = Targeting.find(player, reach(MoveId.SKY_SLAM), MoveId.SKY_SLAM.halfAngle(), 6);
		HeavyContext context = new HeavyContext(Entities.airborne(player), input.sneak(), input.sprint(),
				sees(player, MELEE_SCAN_RANGE * config().rangeMultiplier, 60),
				sees(player, reach(MoveId.TELEPORT_STRIKE), MoveId.TELEPORT_STRIKE.halfAngle()),
				!slam.isEmpty(), slam.stream().anyMatch(Entities::airborne));
		for (MoveId move : fighter.selector.heavyCandidates(context, now, candidate -> ready(fighter, candidate))) {
			// A move can refuse, e.g. a teleport with no room; then the next suitable one is used.
			if (startMove(player, fighter, move, false)) {
				return;
			}
		}
	}

	private void attack(ServerPlayerEntity player, PlayerCombat fighter, ActionType type, InputFlags input) {
		Predicate<MoveId> available = candidate -> ready(fighter, candidate);
		MoveId move = switch (type) {
			case PUNCH -> fighter.selector.selectLight(Entities.airborne(player), now, available);
			case KICK -> fighter.selector.selectKick(input, Entities.airborne(player), now, available);
			case RAPID_PUNCH -> MoveId.RAPID_PUNCH;
			case GRAB, SHADOW_GRAB -> MoveId.GRAB;
			case TELEPORT -> MoveId.TELEPORT_STRIKE;
			case SKY_UPPERCUT -> MoveId.SKY_UPPERCUT;
			case SKY_SLAM -> MoveId.SKY_SLAM;
			case FLYING_KICK -> MoveId.FLYING_KICK;
			case CHARGE_START -> MoveId.CHARGED_PUNCH;
			default -> null;
		};
		boolean started = move != null && ready(fighter, move)
				&& startMove(player, fighter, move, type == ActionType.SHADOW_GRAB);
		if (!started && type == ActionType.CHARGE_START) {
			fighter.chargeRefused = true;
		}
	}

	/**
	 * Starts a move that is already known to be ready.
	 *
	 * @param fromBehind for a grab: appear behind the opponent first
	 * @return false if the move could not happen
	 */
	private boolean startMove(ServerPlayerEntity player, PlayerCombat fighter, MoveId move, boolean fromBehind) {
		CombatAction action = switch (move) {
			case GRAB -> new GrabAction(this, player, fighter, fromBehind);
			case TELEPORT_STRIKE -> new TeleportStrikeAction(this, player, fighter);
			case SKY_UPPERCUT -> new SkyUppercutAction(this, player, fighter);
			case SKY_SLAM -> new SkySlamAction(this, player, fighter);
			case FLYING_KICK -> new FlyingKickAction(this, player, fighter);
			case CHARGED_PUNCH -> new ChargedPunchAction(this, player, fighter);
			default -> new StrikeAction(this, player, fighter, move);
		};
		if (!begin(fighter, action)) {
			// No target or no room: a short pause instead of the full cooldown.
			setCooldown(player, fighter, move.key(), 10);
			return false;
		}
		fighter.lastEngaged = now;
		fighter.selector.onStarted(move, now, config().comboWindowTicks);
		// The charged punch starts its cooldown on release.
		if (move != MoveId.CHARGED_PUNCH) {
			setCooldown(player, fighter, move.key(), config().cooldownTicks(config().move(move).cooldownTicks));
		}
		return true;
	}

	private double reach(MoveId move) {
		return config().move(move).range * config().rangeMultiplier;
	}

	private static boolean sees(ServerPlayerEntity player, double range, double halfAngle) {
		return !Targeting.find(player, range, halfAngle, 1).isEmpty();
	}

	private boolean ready(PlayerCombat fighter, MoveId move) {
		return config().move(move).enabled && fighter.cooldowns.isReady(move.key(), now);
	}

	private boolean begin(PlayerCombat fighter, CombatAction action) {
		endAction(fighter);
		if (!action.start()) {
			return false;
		}
		fighter.action = action;
		return true;
	}

	private void endAction(PlayerCombat fighter) {
		CombatAction running = fighter.action;
		if (running != null) {
			fighter.action = null;
			running.finish();
		}
	}

	private void cancelAction(PlayerCombat fighter) {
		CombatAction running = fighter.action;
		fighter.buffered = null;
		if (running != null) {
			fighter.action = null;
			running.cancel();
		}
	}

	// ------------------------------------------------------------------ ticking

	private void tick(MinecraftServer server) {
		now = server.getTicks();
		for (PlayerCombat fighter : List.copyOf(fighters.values())) {
			ServerPlayerEntity player = server.getPlayerManager().getPlayer(fighter.id);
			if (player == null) {
				cancelAction(fighter);
				fighters.remove(fighter.id);
				continue;
			}
			refresh(fighter, player);
			fighter.inputsThisTick = 0;
			tickAirtime(player, fighter);
			if (fighter.rageEnds != 0 && now >= fighter.rageEnds) {
				endRage(player, fighter);
			}
			tickAction(player, fighter);
		}
		victims.tick();
		// Backstop: whatever happens to an attacker, nobody stays held past the deadline.
		for (Hold hold : List.copyOf(holds.values())) {
			if (now > hold.expires() || hold.by().victim() != hold.victim()) {
				endGrab(hold.victim());
			}
		}
	}

	private void tickAction(ServerPlayerEntity player, PlayerCombat fighter) {
		CombatAction running = fighter.action;
		if (running != null) {
			if (!canFight(player) || running.world() != player.getEntityWorld()) {
				cancelAction(fighter);
				return;
			}
			boolean more = running.tick();
			// A tick can end its own action, e.g. through damage reflected back at the attacker.
			if (!more && fighter.action == running) {
				endAction(fighter);
			}
		}
		PlayerCombat.Buffered next = fighter.buffered;
		if (next != null) {
			if (now > next.expires()) {
				fighter.buffered = null;
			} else if ((fighter.action == null || fighter.action.age() >= fighter.action.cancelTick())
					&& canFight(player)) {
				perform(player, fighter, next.type(), next.input());
			}
		}
	}

	private void tickAirtime(ServerPlayerEntity player, PlayerCombat fighter) {
		boolean airborne = Entities.airborne(player);
		if (now < fighter.fallGuardUntil && config().protectAerialFallDamage
				&& player.getY() >= fighter.fallGuardFloor) {
			player.fallDistance = 0;
		}
		PlayerCombat.Landing landing = fighter.landing;
		if (landing != null) {
			if (!airborne && now >= landing.notBefore()) {
				fighter.landing = null;
				if (landing.impact()) {
					ServerEffects.send(Entities.world(player), EffectType.GROUND_IMPACT, Entities.feet(player),
							Vec3d.ZERO, 1.2f, player, null);
					ServerEffects.sound(Entities.world(player), Entities.feet(player), ModSounds.GROUND_IMPACT, 1.0f, 1.0f);
				}
				if (fighter.action == null || fighter.action.age() >= fighter.action.cancelTick()) {
					animate(player, AnimationIds.LAND);
				}
			} else if (now > landing.expires()) {
				fighter.landing = null;
				animate(player, AnimationIds.STOP);
			}
		}
		if (!airborne) {
			fighter.lastGrounded = now;
			fighter.airDashUsed = false;
			fighter.airJumpUsed = false;
			fighter.airHovers = 0;
			if (fighter.landing == null) {
				fighter.fallGuardUntil = 0;
			}
		}
	}

	/** Respawning creates a new player object; drop state tied to the old one. */
	private void refresh(PlayerCombat fighter, ServerPlayerEntity player) {
		if (fighter.player != player) {
			cancelAction(fighter);
			fighter.resetTransient();
			fighter.rageEnds = 0;
			fighter.player = player;
		}
	}

	// ------------------------------------------------------------------ reactions

	private void interrupt(LivingEntity entity) {
		PlayerCombat fighter = fighters.get(entity.getUuid());
		if (fighter == null) {
			return;
		}
		fighter.combo.reset();
		if (fighter.action != null && fighter.action.interruptible()) {
			cancelAction(fighter);
		}
	}

	/** Stagger animation after a heavy hit. */
	public void reactToHit(LivingEntity target) {
		if (!isBusy(target)) {
			animate(target, AnimationIds.HIT_REACT);
		}
	}

	/** Small stagger for lighter hits, a little faster. */
	public void flinch(LivingEntity target) {
		if (!isBusy(target)) {
			ServerSender.toTrackers(target, new AnimationPayload(target.getId(), AnimationIds.HIT_REACT, 1.5f));
		}
	}

	private boolean isBusy(LivingEntity target) {
		PlayerCombat fighter = fighters.get(target.getUuid());
		return isGrabbed(target) || (fighter != null && fighter.action != null);
	}

	private void onDeathOrLeaveWorld(LivingEntity entity) {
		Hold held = holds.get(entity.getUuid());
		if (held != null) {
			PlayerCombat holder = holderOf(held);
			if (holder != null) {
				cancelAction(holder);
			}
			endGrab(held.victim());
		}
		victims.remove(entity.getUuid());
		if (!(entity instanceof ServerPlayerEntity player)) {
			return;
		}
		PlayerCombat fighter = fighters.get(player.getUuid());
		if (fighter != null) {
			cancelAction(fighter);
			fighter.resetTransient();
			if (fighter.rageEnds != 0) {
				endRage(player, fighter);
			}
		}
		// A respawned player keeps the same network id, so clients must be told to drop old poses.
		animate(player, AnimationIds.STOP);
	}

	private PlayerCombat holderOf(Hold hold) {
		for (PlayerCombat fighter : fighters.values()) {
			if (fighter.action == hold.by()) {
				return fighter;
			}
		}
		return null;
	}

	private void forget(ServerPlayerEntity player) {
		PlayerCombat fighter = fighters.get(player.getUuid());
		// Ignore a late notification about an old connection if the player has already rejoined.
		if (fighter != null && fighter.player != player) {
			return;
		}
		onDeathOrLeaveWorld(player);
		fighters.remove(player.getUuid());
	}

	private void reset() {
		fighters.clear();
		holds.clear();
		victims.clear();
		now = 0;
	}

	// ------------------------------------------------------------------ services for actions

	public void animate(Entity entity, String animation) {
		ServerSender.toTrackers(entity, new AnimationPayload(entity.getId(), animation, 1));
	}

	/** Asks a player's client to carry out a movement. */
	public void motion(ServerPlayerEntity player, MotionPayload.Mode mode, Vec3d velocity, int ticks) {
		ServerSender.toPlayer(player, new MotionPayload(mode.ordinal(), (float) velocity.x, (float) velocity.y,
				(float) velocity.z, ticks));
	}

	public void setCooldown(ServerPlayerEntity player, PlayerCombat fighter, String key, int ticks) {
		fighter.cooldowns.start(key, now, ticks);
		ServerSender.toPlayer(player, new HudPayload(HudPayload.Kind.COOLDOWN.ordinal(), key, ticks));
	}

	public boolean isGrabbed(LivingEntity entity) {
		return holds.containsKey(entity.getUuid());
	}

	/** Whether the entity is itself holding someone. */
	public boolean isGrabbing(LivingEntity entity) {
		PlayerCombat fighter = fighters.get(entity.getUuid());
		return fighter != null && fighter.action instanceof GrabAction grab && grab.victim() != null;
	}

	public void beginGrab(LivingEntity victim, GrabAction by, int maxTicks) {
		holds.put(victim.getUuid(), new Hold(victim, by, now + maxTicks));
		victims.remove(victim.getUuid());
		PlayerCombat fighter = fighters.get(victim.getUuid());
		if (fighter != null) {
			cancelAction(fighter);
		}
		sendState(victim);
	}

	public void endGrab(LivingEntity victim) {
		if (holds.remove(victim.getUuid()) != null) {
			sendState(victim);
		}
	}

	public void beginCharge(ServerPlayerEntity player, int maxTicks) {
		FighterStatePayload state = state(player);
		ServerSender.toTrackers(player, new FighterStatePayload(state.entityId(), state.rageTicks(), maxTicks, 0,
				state.grabTicks()));
	}

	public void endCharge(ServerPlayerEntity player) {
		FighterStatePayload state = state(player);
		ServerSender.toTrackers(player, new FighterStatePayload(state.entityId(), state.rageTicks(), 0, 0,
				state.grabTicks()));
	}

	public void beginRage(ServerPlayerEntity player, PlayerCombat fighter, int ticks) {
		fighter.rageEnds = now + ticks;
		setCooldown(player, fighter, "rage", ticks + config().cooldownTicks(config().rage.cooldownTicks));
		sendState(player);
	}

	private void endRage(ServerPlayerEntity player, PlayerCombat fighter) {
		fighter.rageEnds = 0;
		sendState(player);
	}

	/** Current lasting states of an entity. */
	private FighterStatePayload state(LivingEntity entity) {
		PlayerCombat fighter = fighters.get(entity.getUuid());
		int rage = 0;
		int charge = 0;
		int held = 0;
		if (fighter != null) {
			rage = (int) Math.max(0, fighter.rageEnds - now);
			if (fighter.action instanceof ChargedPunchAction punch && punch.charging()) {
				held = punch.age();
				charge = Math.max(1, config().charge.maxTicks + ChargeMath.OVERHOLD_TICKS - held);
			}
		}
		Hold hold = holds.get(entity.getUuid());
		int grab = hold == null ? 0 : (int) Math.max(1, hold.expires() - now);
		return new FighterStatePayload(entity.getId(), rage, charge, held, grab);
	}

	private void sendState(LivingEntity entity) {
		ServerSender.toTrackers(entity, state(entity));
	}

	/** Brings a player who just came into view up to date. */
	private void syncTo(Entity tracked, ServerPlayerEntity viewer) {
		if (!(tracked instanceof LivingEntity living)) {
			return;
		}
		FighterStatePayload state = state(living);
		if (state.rageTicks() == 0 && state.chargeTicks() == 0 && state.grabTicks() == 0) {
			return;
		}
		ServerSender.toPlayer(viewer, state);
		if (state.grabTicks() > 0) {
			ServerSender.toPlayer(viewer, new AnimationPayload(living.getId(), AnimationIds.GRABBED, 1));
		} else if (state.chargeTicks() > 0) {
			ServerSender.toPlayer(viewer, new AnimationPayload(living.getId(), AnimationIds.CHARGE_HOLD, 1));
		}
	}
}
