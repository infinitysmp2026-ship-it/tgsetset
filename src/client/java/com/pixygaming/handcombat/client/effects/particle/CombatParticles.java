package com.pixygaming.handcombat.client.effects.particle;

import com.pixygaming.handcombat.effects.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.minecraft.particle.SimpleParticleType;

/** The look of each of the mod's particles: purple, white and dark. */
public final class CombatParticles {
	private static final int WHITE = 0xFFFFFF;
	private static final int LAVENDER = 0xD9C2FF;
	private static final int VIOLET = 0x9B4DFF;
	private static final int DEEP_PURPLE = 0x5B1FA6;
	private static final int NEAR_BLACK = 0x17101F;
	private static final int PLUM = 0x2E1745;
	private static final int MAGENTA = 0xFF4FD8;

	private CombatParticles() {
	}

	public static void register() {
		register(ModParticles.IMPACT, new CombatParticle.Style(0.28f, 1.5f, 5, 1,
				new int[]{WHITE, WHITE, LAVENDER}, 1.0f, 0f, 0f, true, true, 0.8f));
		register(ModParticles.ENERGY, new CombatParticle.Style(0.07f, 0.3f, 9, 5,
				new int[]{VIOLET, LAVENDER, DEEP_PURPLE, WHITE}, 0.95f, 0.88f, 0f, true, false, 0f));
		register(ModParticles.SHOCKWAVE, new CombatParticle.Style(0.3f, 3.0f, 7, 0,
				new int[]{LAVENDER, WHITE}, 0.8f, 0f, 0f, true, true, 0f));
		register(ModParticles.DARK_SMOKE, new CombatParticle.Style(0.17f, 2.0f, 14, 8,
				new int[]{NEAR_BLACK, PLUM}, 0.75f, 0.86f, -0.02f, false, false, 3.14f));
		register(ModParticles.SPEED_LINE, new CombatParticle.Style(0.22f, 0.5f, 5, 3,
				new int[]{WHITE, LAVENDER}, 0.85f, 0.92f, 0f, true, false, 0.35f));
		register(ModParticles.RAGE_SPARK, new CombatParticle.Style(0.11f, 0.4f, 7, 4,
				new int[]{MAGENTA, VIOLET, WHITE}, 1.0f, 0.9f, -0.03f, true, false, 3.14f));
	}

	private static void register(SimpleParticleType type, CombatParticle.Style style) {
		ParticleFactoryRegistry.getInstance().register(type, sprites ->
				(effect, world, x, y, z, vx, vy, vz, random) ->
						new CombatParticle(world, x, y, z, vx, vy, vz, sprites, style, random));
	}
}
