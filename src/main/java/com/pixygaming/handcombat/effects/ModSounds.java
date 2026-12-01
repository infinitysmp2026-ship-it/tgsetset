package com.pixygaming.handcombat.effects;

import com.pixygaming.handcombat.PixyHandCombat;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/**
 * Sound events of the mod. {@code sounds.json} maps them onto vanilla sounds, so a resource pack can
 * replace any of them and no audio files are shipped.
 */
public final class ModSounds {
	public static final SoundEvent PUNCH_HIT = register("combat.punch_hit");
	public static final SoundEvent KICK_HIT = register("combat.kick_hit");
	public static final SoundEvent HEAVY_HIT = register("combat.heavy_hit");
	public static final SoundEvent WHOOSH = register("combat.whoosh");
	public static final SoundEvent GRAB = register("combat.grab");
	public static final SoundEvent THROW = register("combat.throw");
	public static final SoundEvent GROUND_IMPACT = register("combat.ground_impact");
	public static final SoundEvent TELEPORT = register("ability.teleport");
	public static final SoundEvent DASH = register("movement.dash");
	public static final SoundEvent JUMP = register("movement.jump");
	public static final SoundEvent CHARGE_START = register("ability.charge_start");
	public static final SoundEvent CHARGE_RELEASE = register("ability.charge_release");
	public static final SoundEvent RAGE = register("ability.rage");

	private ModSounds() {
	}

	private static SoundEvent register(String path) {
		Identifier id = PixyHandCombat.id(path);
		return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
	}

	/** Forces class loading, which performs the registration. */
	public static void register() {
	}
}
