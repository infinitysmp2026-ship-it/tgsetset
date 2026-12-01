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
 * <p>Punch and heavy attack also work with the vanilla attack and use buttons while your hands are
 * empty; the bindings here are optional extra keys for them.
 */
public final class ModKeys {
	/** A binding that sends one action per press. */
	public record ActionKey(KeyBinding key, ActionType action) {
	}

	private static final List<ActionKey> ACTIONS = new ArrayList<>();
	private static final List<KeyBinding> ALL = new ArrayList<>();
	private static KeyBinding.Category category;

	public static KeyBinding charge;
	public static KeyBinding stance;
	public static KeyBinding reload;

	private ModKeys() {
	}

	public static void register() {
		category = KeyBinding.Category.create(PixyHandCombat.id("combat"));
		action("punch", GLFW.GLFW_KEY_UNKNOWN, ActionType.PUNCH);
		action("heavy", GLFW.GLFW_KEY_UNKNOWN, ActionType.HEAVY);
		action("kick", GLFW.GLFW_KEY_B, ActionType.KICK);
		action("rapid_punch", GLFW.GLFW_KEY_R, ActionType.RAPID_PUNCH);
		action("dash", GLFW.GLFW_KEY_F, ActionType.DASH);
		action("dodge", GLFW.GLFW_KEY_N, ActionType.DODGE);
		action("jump", GLFW.GLFW_KEY_J, ActionType.JUMP);
		action("grab", GLFW.GLFW_KEY_G, ActionType.GRAB);
		action("teleport", GLFW.GLFW_KEY_V, ActionType.TELEPORT);
		action("sky_uppercut", GLFW.GLFW_KEY_X, ActionType.SKY_UPPERCUT);
		action("flying_kick", GLFW.GLFW_KEY_C, ActionType.FLYING_KICK);
		action("sky_slam", GLFW.GLFW_KEY_Z, ActionType.SKY_SLAM);
		action("rage", GLFW.GLFW_KEY_H, ActionType.RAGE);
		charge = binding("charged_punch", GLFW.GLFW_KEY_LEFT_ALT);
		stance = binding("toggle_stance", GLFW.GLFW_KEY_M);
		reload = binding("reload_settings", GLFW.GLFW_KEY_UNKNOWN);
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
