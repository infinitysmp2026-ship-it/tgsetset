package com.pixygaming.handcombat.client.input;

import com.pixygaming.handcombat.client.ClientConfig;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import com.pixygaming.handcombat.combat.ActionType;
import com.pixygaming.handcombat.combat.InputFlags;
import com.pixygaming.handcombat.networking.ActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Turns key and mouse input into action requests. Combat controls only take over while you are
 * "combat ready": stance on and both hands empty. Otherwise Minecraft behaves exactly as usual.
 *
 * <ul>
 * <li>Attack: light combo.</li>
 * <li>Heavy key (Left Alt): tap for a heavy attack, hold for the Charged Punch.</li>
 * <li>Heavy key + Use: Grab and Throw from behind.</li>
 * <li>Random Dodge (Q): dodge, or air dash in mid-air.</li>
 * <li>Jump: vanilla jump; Combat Jump in a fight; air moves when pressed again in mid-air.</li>
 * </ul>
 */
public final class CombatControls {
	/** Holding the heavy key this long starts charging instead. */
	private static final int HOLD_TO_CHARGE_TICKS = 6;

	private static Boolean stanceOverride;
	/** Readiness before vanilla handled this tick's keys, so dropping your last item is not also a dodge. */
	private static boolean readyBeforeInput;
	private static boolean grabHeld;
	private static boolean heavyDown;
	private static boolean heavyUsedUp;
	private static boolean heavyCharging;
	private static int heavyTicks;
	/** The held heavy key was used for a grab or cut short by a dodge, so it must not also attack. */
	private static boolean suppressHeavy;
	private static boolean directCharging;
	private static boolean jumpWasDown;
	private static boolean onGroundBeforeMoving;

	private CombatControls() {
	}

	public static boolean stanceEnabled() {
		return stanceOverride != null ? stanceOverride : ClientConfig.get().combatStanceEnabled;
	}

	public static boolean combatReady(MinecraftClient client) {
		ClientPlayerEntity player = client.player;
		return player != null && client.world != null && stanceEnabled() && player.isAlive() && !player.isSpectator()
				&& !player.hasVehicle() && !player.isUsingItem() && player.getMainHandStack().isEmpty()
				&& player.getOffHandStack().isEmpty() && ClientPlayNetworking.canSend(ActionPayload.ID);
	}

	/** Runs before the player moves, so a jump press can be told apart from the jump it causes. */
	public static void startTick(MinecraftClient client) {
		onGroundBeforeMoving = client.player != null && client.player.isOnGround();
	}

	/** Runs once per client tick, after vanilla input handling. */
	public static void tick(MinecraftClient client) {
		while (ModKeys.stance.wasPressed()) {
			stanceOverride = !stanceEnabled();
			client.player.sendMessage(Text.translatable(stanceOverride
					? "message.pixyhandcombat.stance_on" : "message.pixyhandcombat.stance_off"), true);
		}
		while (ModKeys.reload.wasPressed()) {
			String problem = ClientConfig.reload();
			stanceOverride = null;
			client.player.sendMessage(problem == null
					? Text.translatable("message.pixyhandcombat.client_reloaded") : Text.literal(problem), true);
		}
		if (!client.options.useKey.isPressed()) {
			grabHeld = false;
		}
		boolean ready = client.currentScreen == null && readyBeforeInput && combatReady(client);
		for (ModKeys.ActionKey action : ModKeys.actions()) {
			// Always drain, so presses made while not ready do not fire later.
			boolean pressed = drain(action.key());
			if (pressed && ready) {
				send(client, action.action());
			}
		}
		tickHeavy(client, ready);
		tickDirectCharge(client, ready);
		tickJump(client, ready);
	}

	private static boolean drain(KeyBinding key) {
		boolean pressed = false;
		while (key.wasPressed()) {
			pressed = true;
		}
		return pressed;
	}

	/** Tap: heavy attack. Hold: charge, and strike on release. */
	private static void tickHeavy(MinecraftClient client, boolean ready) {
		boolean pressed = drain(ModKeys.heavy);
		boolean held = ModKeys.heavy.isPressed();
		if (pressed && ready && !heavyDown) {
			heavyDown = true;
			heavyUsedUp = suppressHeavy;
			heavyCharging = false;
			heavyTicks = 0;
		}
		if (heavyDown) {
			// Letting go while playing is an attack; a screen or lost window focus is not.
			boolean letGo = !held && ready && client.isWindowFocused();
			if (held && ready) {
				if (!heavyUsedUp && !heavyCharging && ++heavyTicks >= HOLD_TO_CHARGE_TICKS) {
					heavyCharging = true;
					send(client, ActionType.CHARGE_START);
				}
			} else {
				if (heavyCharging) {
					send(client, letGo ? ActionType.CHARGE_RELEASE : ActionType.CHARGE_CANCEL);
				} else if (!heavyUsedUp && letGo) {
					send(client, ActionType.HEAVY);
				}
				heavyDown = false;
				heavyCharging = false;
			}
		}
		if (!held) {
			suppressHeavy = false;
		}
	}

	/**
	 * The held heavy key has been used for a grab, so letting go must not also attack. A charge already
	 * running is still released: the server ignores it if the grab replaced the charge.
	 */
	private static void useUpHeavy() {
		suppressHeavy = true;
		heavyUsedUp = true;
	}

	private static void tickDirectCharge(MinecraftClient client, boolean ready) {
		while (ModKeys.directCharge.wasPressed()) {
			if (ready && !directCharging) {
				directCharging = true;
				send(client, ActionType.CHARGE_START);
			}
		}
		if (directCharging && (!ready || !ModKeys.directCharge.isPressed())) {
			directCharging = false;
			send(client, ready && client.isWindowFocused() ? ActionType.CHARGE_RELEASE : ActionType.CHARGE_CANCEL);
		}
	}

	/** Vanilla jumping is never blocked; this only tells the server about the press. */
	private static void tickJump(MinecraftClient client, boolean ready) {
		boolean down = client.options.jumpKey.isPressed();
		if (down && !jumpWasDown && ready) {
			ClientPlayerEntity player = client.player;
			// Flying, swimming and climbing keep the jump key to themselves.
			if (!player.getAbilities().flying && !player.isTouchingWater() && !player.isInLava()
					&& !player.isClimbing()) {
				if (onGroundBeforeMoving) {
					send(client, ActionType.SPACE_JUMP);
				} else if (!player.getAbilities().allowFlying
						&& !player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA)) {
					// In mid-air, double-tap flight and elytra take priority.
					send(client, ActionType.AIR_JUMP);
				}
			}
		}
		jumpWasDown = down;
	}

	/** The vanilla attack button was pressed. @return true if it was used for a light attack */
	public static boolean onAttack(MinecraftClient client) {
		if (!combatReady(client) || !aimingAtFighterOrAir(client)) {
			return false;
		}
		send(client, ActionType.PUNCH);
		return true;
	}

	/**
	 * The vanilla use button is down. On its own it stays vanilla; together with the heavy key it is
	 * Grab and Throw.
	 *
	 * @return true if it was used for the grab
	 */
	public static boolean onUse(MinecraftClient client) {
		// Once a grab was asked for, this press stays ours even if the heavy key is let go first.
		if (grabHeld) {
			return true;
		}
		if (!combatReady(client) || !ModKeys.heavy.isPressed()) {
			return false;
		}
		useUpHeavy();
		// Vanilla repeats "use" while the button is held; one press is one grab.
		grabHeld = true;
		send(client, ActionType.SHADOW_GRAB);
		return true;
	}

	/** Blocks and armor stands are always left to vanilla, so you can still mine and break them. */
	private static boolean aimingAtFighterOrAir(MinecraftClient client) {
		HitResult hit = client.crosshairTarget;
		if (hit == null || hit.getType() == HitResult.Type.MISS) {
			return true;
		}
		if (hit instanceof EntityHitResult entityHit) {
			Entity entity = entityHit.getEntity();
			return entity instanceof LivingEntity && !(entity instanceof ArmorStandEntity);
		}
		return false;
	}

	/**
	 * Called before vanilla handles key presses: if a combat key doubles as a vanilla shortcut (Q drops
	 * items by default), the vanilla action is skipped while combat ready.
	 */
	public static void suppressConflicts(MinecraftClient client) {
		readyBeforeInput = combatReady(client);
		if (!readyBeforeInput) {
			return;
		}
		GameOptions options = client.options;
		for (KeyBinding vanilla : new KeyBinding[]{options.dropKey, options.swapHandsKey, options.quickActionsKey}) {
			if (ModKeys.sharesKey(vanilla)) {
				drain(vanilla);
			}
		}
	}

	private static void send(MinecraftClient client, ActionType type) {
		if (client.player == null || !ClientPlayNetworking.canSend(ActionPayload.ID)
				|| (ClientCombatState.isGrabbed(client.player.getId()) && type != ActionType.CHARGE_RELEASE
						&& type != ActionType.CHARGE_CANCEL)) {
			return;
		}
		ClientPlayNetworking.send(new ActionPayload(type.ordinal(), flags(client).pack()));
	}

	private static InputFlags flags(MinecraftClient client) {
		GameOptions o = client.options;
		return new InputFlags(o.forwardKey.isPressed(), o.backKey.isPressed(), o.leftKey.isPressed(),
				o.rightKey.isPressed(), o.sneakKey.isPressed(),
				client.player.isSprinting() || o.sprintKey.isPressed() && o.forwardKey.isPressed());
	}

	public static void clear() {
		stanceOverride = null;
		readyBeforeInput = false;
		grabHeld = false;
		heavyDown = false;
		heavyUsedUp = false;
		heavyCharging = false;
		suppressHeavy = false;
		directCharging = false;
		jumpWasDown = false;
	}
}
