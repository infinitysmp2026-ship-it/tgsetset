package com.pixygaming.handcombat.client.state;

import com.pixygaming.handcombat.abilities.ChargeMath;
import com.pixygaming.handcombat.networking.FighterStatePayload;
import com.pixygaming.handcombat.networking.HudPayload;
import net.minecraft.client.MinecraftClient;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** What the client knows about ongoing combat states, as reported by the server. */
public final class ClientCombatState {
	/** Lasting states of one entity, as client tick deadlines. */
	public static final class Fighter {
		private long rageEnds;
		private int rageDuration;
		private long chargeStarted;
		private long chargeEnds;
		private int chargeFull;
		private long grabEnds;

		public boolean raging() {
			return clock < rageEnds;
		}

		/** Remaining fraction of Rage Mode, 1 to 0. */
		public float rageLeft() {
			return rageDuration <= 0 ? 0 : Math.max(0, (rageEnds - clock) / (float) rageDuration);
		}

		public boolean charging() {
			return clock < chargeEnds;
		}

		/** How full the current charge is, 0 to 1. */
		public float chargeLevel() {
			if (!charging() || chargeFull <= 0) {
				return 0;
			}
			return Math.min(1, (clock - chargeStarted) / (float) chargeFull);
		}

		public boolean grabbed() {
			return clock < grabEnds;
		}

		private boolean idle() {
			return !raging() && !charging() && !grabbed();
		}
	}

	/** A cooldown as shown on the HUD. */
	public record Cooldown(long started, int duration) {
		/** Remaining fraction, 1 to 0. */
		public float left() {
			return Math.max(0, (started + duration - clock) / (float) duration);
		}

		public int ticksLeft() {
			return (int) Math.max(0, started + duration - clock);
		}
	}

	private static final int COMBO_SHOWN_TICKS = 40;

	private static final Map<Integer, Fighter> FIGHTERS = new HashMap<>();
	private static final Map<String, Cooldown> COOLDOWNS = new LinkedHashMap<>();
	private static long clock;
	private static String comboName = "";
	private static int comboHits;
	private static long comboUntil;

	private ClientCombatState() {
	}

	/** Client ticks since startup, paused while the game is. */
	public static long clock() {
		return clock;
	}

	public static void tick(MinecraftClient client) {
		clock++;
		COOLDOWNS.values().removeIf(c -> c.ticksLeft() <= 0);
		FIGHTERS.entrySet().removeIf(e -> {
			var entity = client.world.getEntityById(e.getKey());
			return e.getValue().idle() || (entity != null && !entity.isAlive());
		});
	}

	public static void apply(FighterStatePayload payload) {
		Fighter fighter = FIGHTERS.computeIfAbsent(payload.entityId(), id -> new Fighter());
		if (payload.rageTicks() <= 0) {
			fighter.rageEnds = 0;
			fighter.rageDuration = 0;
		} else {
			if (!fighter.raging()) {
				fighter.rageDuration = payload.rageTicks();
			}
			fighter.rageEnds = clock + payload.rageTicks();
		}
		fighter.chargeEnds = payload.chargeTicks() > 0 ? clock + payload.chargeTicks() : 0;
		fighter.chargeStarted = clock - payload.chargeHeld();
		fighter.chargeFull = payload.chargeTicks() + payload.chargeHeld() - ChargeMath.OVERHOLD_TICKS;
		fighter.grabEnds = payload.grabTicks() > 0 ? clock + payload.grabTicks() : 0;
	}

	public static void apply(HudPayload payload) {
		if (HudPayload.Kind.byId(payload.kind()) == HudPayload.Kind.COOLDOWN) {
			if (payload.value() > 0) {
				COOLDOWNS.put(payload.key(), new Cooldown(clock, payload.value()));
			} else {
				COOLDOWNS.remove(payload.key());
			}
		} else {
			comboName = payload.key();
			comboHits = payload.value();
			comboUntil = clock + COMBO_SHOWN_TICKS;
		}
	}

	/** The states of an entity, or {@code null} if it has none. */
	public static Fighter fighter(int entityId) {
		return FIGHTERS.get(entityId);
	}

	public static Map<Integer, Fighter> fighters() {
		return FIGHTERS;
	}

	public static boolean isGrabbed(int entityId) {
		Fighter fighter = FIGHTERS.get(entityId);
		return fighter != null && fighter.grabbed();
	}

	public static Map<String, Cooldown> cooldowns() {
		return COOLDOWNS;
	}

	/** Translation key of the named combo just completed; empty for an ordinary chain. */
	public static String comboName() {
		return comboName;
	}

	/** Hits in the current chain, or 0 once it is no longer shown. */
	public static int comboHits() {
		return clock < comboUntil ? comboHits : 0;
	}

	public static void clear() {
		FIGHTERS.clear();
		COOLDOWNS.clear();
		comboName = "";
		comboHits = 0;
		comboUntil = 0;
	}
}
