package com.pixygaming.handcombat.effects;

import com.pixygaming.handcombat.PixyHandCombat;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;

/** The mod's own particle types. Rendering is registered on the client. */
public final class ModParticles {
	/** White star burst at the point of impact. */
	public static final SimpleParticleType IMPACT = register("impact");
	/** Soft purple energy mote. */
	public static final SimpleParticleType ENERGY = register("energy");
	/** Expanding ring for heavy hits and landings. */
	public static final SimpleParticleType SHOCKWAVE = register("shockwave");
	/** Dark smoke puff. */
	public static final SimpleParticleType DARK_SMOKE = register("dark_smoke");
	/** Thin streak left behind by fast movement. */
	public static final SimpleParticleType SPEED_LINE = register("speed_line");

	/** Crackling magenta spark that marks Rage Mode. */
	public static final SimpleParticleType RAGE_SPARK = register("rage_spark");

	private ModParticles() {
	}

	private static SimpleParticleType register(String path) {
		return Registry.register(Registries.PARTICLE_TYPE, PixyHandCombat.id(path), FabricParticleTypes.simple());
	}

	/** Forces class loading, which performs the registration. */
	public static void register() {
	}
}
