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
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;

/**
 * Turns key and mouse input into action requests. Combat controls only take over while you are
 * "combat ready": stance on and both hands empty. Otherwise Minecraft behaves exactly as usual.
 */
public final class CombatControls {
	private static Boolean stanceOverride;
	private static boolean charging;
	private static boolean heavyHeld;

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
			heavyHeld = false;
		}
		boolean ready = client.currentScreen == null && combatReady(client);
		for (ModKeys.ActionKey action : ModKeys.actions()) {
			// Always drain, so presses made while not ready do not fire later.
			boolean pressed = false;
			while (action.key().wasPressed()) {
				pressed = true;
			}
			if (pressed && ready) {
				send(client, action.action());
			}
		}
		tickCharge(client, ready);
	}

	private static void tickCharge(MinecraftClient client, boolean ready) {
		while (ModKeys.charge.wasPressed()) {
			// A tap shorter than a tick still starts and releases, which the server treats as a cancel.
			if (ready && !charging) {
				charging = true;
				send(client, ActionType.CHARGE_START);
			}
		}
		if (charging && (!ready || !ModKeys.charge.isPressed())) {
			charging = false;
			send(client, ActionType.CHARGE_RELEASE);
		}
	}

	/** The vanilla attack button was pressed. @return true if it was used for a punch */
	public static boolean onAttack(MinecraftClient client) {
		if (!combatReady(client) || !aimingAtFighterOrAir(client, false)) {
			return false;
		}
		send(client, ActionType.PUNCH);
		return true;
	}

	/** The vanilla use button is down. @return true if it was used for a heavy attack */
	public static boolean onUse(MinecraftClient client) {
		if (!combatReady(client) || !aimingAtFighterOrAir(client, true)) {
			return false;
		}
		// Vanilla repeats "use" while the button is held; one press is one heavy attack.
		if (!heavyHeld) {
			heavyHeld = true;
			send(client, ActionType.HEAVY);
		}
		return true;
	}

	/**
	 * Blocks are always left to vanilla, so you can still mine, open doors and press buttons.
	 *
	 * @param opponentsOnly leave friendly creatures alone too, so trading, riding and feeding still work
	 */
	private static boolean aimingAtFighterOrAir(MinecraftClient client, boolean opponentsOnly) {
		HitResult hit = client.crosshairTarget;
		if (hit == null || hit.getType() == HitResult.Type.MISS) {
			return true;
		}
		if (hit instanceof EntityHitResult entityHit) {
			Entity entity = entityHit.getEntity();
			// Armor stands stay vanilla so they can still be broken and dressed by hand.
			return entity instanceof LivingEntity && !(entity instanceof ArmorStandEntity)
					&& (!opponentsOnly || entity instanceof Monster || entity instanceof PlayerEntity);
		}
		return false;
	}

	/**
	 * Called before vanilla handles key presses: if a combat key doubles as a vanilla shortcut (F swaps
	 * hands by default), the vanilla action is skipped while combat ready.
	 */
	public static void suppressConflicts(MinecraftClient client) {
		if (!combatReady(client)) {
			return;
		}
		GameOptions options = client.options;
		for (KeyBinding vanilla : new KeyBinding[]{options.swapHandsKey, options.quickActionsKey}) {
			if (ModKeys.sharesKey(vanilla)) {
				while (vanilla.wasPressed()) {
					// Discard the press.
				}
			}
		}
	}

	private static void send(MinecraftClient client, ActionType type) {
		if (client.player == null || !ClientPlayNetworking.canSend(ActionPayload.ID)
				|| (ClientCombatState.isGrabbed(client.player.getId()) && type != ActionType.CHARGE_RELEASE)) {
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
		charging = false;
		heavyHeld = false;
	}
}
