package com.pixygaming.handcombat.client.input;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.combat.ActionType;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The mod's key bindings, all listed under "Pixy Hand Combat" in Controls.
 *
 * <p>Normal play needs only the vanilla attack, use and jump buttons plus {@link #heavy} (Left Alt)
 * and Random Dodge (Q). The "direct" bindings call one particular move and are unbound unless the
 * player chooses to set them.
 */
public final class ModKeys {
	/** A binding that sends one action per press. */
	public record ActionKey(KeyBinding key, ActionType action) {
	}

	private static final List<ActionKey> ACTIONS = new ArrayList<>();
	private static final List<KeyBinding> ALL = new ArrayList<>();
	private static KeyBinding.Category category;

	/** Tap for a heavy attack, hold for the Charged Punch, hold and press Use for Grab and Throw. */
	public static KeyBinding heavy;
	public static KeyBinding directCharge;
	public static KeyBinding stance;
	public static KeyBinding reload;

	private ModKeys() {
	}

	public static void register() {
		category = KeyBinding.Category.create(PixyHandCombat.id("combat"));
		heavy = binding("heavy_attack", GLFW.GLFW_KEY_LEFT_ALT);
		action("random_dodge", GLFW.GLFW_KEY_Q, ActionType.RANDOM_DODGE);
		action("rage", GLFW.GLFW_KEY_H, ActionType.RAGE);
		stance = binding("toggle_stance", GLFW.GLFW_KEY_M);
		reload = binding("reload_settings", GLFW.GLFW_KEY_UNKNOWN);

		// Optional shortcuts to single moves. Their names differ from version 1.0, so saved
		// settings from it cannot clash with the new controls.
		direct("direct_light", ActionType.PUNCH);
		direct("direct_heavy", ActionType.HEAVY);
		direct("direct_kick", ActionType.KICK);
		direct("direct_rapid_punch", ActionType.RAPID_PUNCH);
		direct("direct_dash", ActionType.DASH);
		direct("direct_dodge", ActionType.DODGE);
		direct("direct_jump", ActionType.JUMP);
		direct("direct_grab", ActionType.GRAB);
		direct("direct_teleport", ActionType.TELEPORT);
		direct("direct_sky_uppercut", ActionType.SKY_UPPERCUT);
		direct("direct_flying_kick", ActionType.FLYING_KICK);
		direct("direct_sky_slam", ActionType.SKY_SLAM);
		directCharge = binding("direct_charged_punch", GLFW.GLFW_KEY_UNKNOWN);
	}

	private static void direct(String name, ActionType type) {
		action(name, GLFW.GLFW_KEY_UNKNOWN, type);
	}

	private static void action(String name, int code, ActionType type) {
		ACTIONS.add(new ActionKey(binding(name, code), type));
	}

	private static KeyBinding binding(String name, int code) {
		KeyBinding binding = KeyBindingHelper.registerKeyBinding(new KeyBinding(
				"key." + PixyHandCombat.MOD_ID + "." + name, InputUtil.Type.KEYSYM, code, category));
		ALL.add(binding);
		return binding;
	}

	public static List<ActionKey> actions() {
		return ACTIONS;
	}

	/** Whether any combat binding is on the same physical key as {@code other}. */
	public static boolean sharesKey(KeyBinding other) {
		if (other.isUnbound()) {
			return false;
		}
		for (KeyBinding binding : ALL) {
			// KeyBinding.equals(KeyBinding) compares the bound physical keys.
			if (binding.equals(other)) {
				return true;
			}
		}
		return false;
	}
}
