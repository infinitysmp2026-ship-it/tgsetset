package com.pixygaming.handcombat.client.effects.particle;

import net.minecraft.client.particle.BillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.random.Random;

/** One billboard particle class, configured per particle type by a {@link Style}. */
public final class CombatParticle extends BillboardParticle {
	/**
	 * @param size       quad half-size in blocks at birth
	 * @param growth     size multiplier reached at the end of life
	 * @param life       base lifetime in ticks
	 * @param lifeJitter random extra ticks
	 * @param colors     RGB values to pick from
	 * @param alpha      opacity at birth; fades to zero over the second half of life
	 * @param friction   velocity kept each tick
	 * @param gravity    positive falls, negative rises
	 * @param glowing    drawn at full brightness
	 * @param stationary the x velocity is a size multiplier and the particle stays put
	 * @param maxTilt    random rotation in radians
	 */
	public record Style(float size, float growth, int life, int lifeJitter, int[] colors, float alpha, float friction,
			float gravity, boolean glowing, boolean stationary, float maxTilt) {
	}

	private static final int FULL_BRIGHT = 0xF000F0;

	private final SpriteProvider sprites;
	private final Style style;
	private final float baseSize;

	CombatParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz,
			SpriteProvider sprites, Style style, Random random) {
		super(world, x, y, z, 0, 0, 0, sprites.getFirst());
		this.sprites = sprites;
		this.style = style;
		this.velocityX = style.stationary() ? 0 : vx;
		this.velocityY = style.stationary() ? 0 : vy;
		this.velocityZ = style.stationary() ? 0 : vz;
		float multiplier = style.stationary() ? (float) Math.max(0.2, Math.min(4, vx)) : 0.8f + random.nextFloat() * 0.4f;
		this.baseSize = style.size() * multiplier;
		this.scale = baseSize;
		this.maxAge = style.life() + (style.lifeJitter() > 0 ? random.nextInt(style.lifeJitter() + 1) : 0);
		this.velocityMultiplier = style.friction();
		this.gravityStrength = style.gravity();
		this.collidesWithWorld = false;
		int color = style.colors()[random.nextInt(style.colors().length)];
		this.red = (color >> 16 & 255) / 255f;
		this.green = (color >> 8 & 255) / 255f;
		this.blue = (color & 255) / 255f;
		this.alpha = style.alpha();
		this.zRotation = (random.nextFloat() * 2 - 1) * style.maxTilt();
		this.lastZRotation = this.zRotation;
		updateSprite(sprites);
	}

	@Override
	public void tick() {
		super.tick();
		if (!isAlive()) {
			return;
		}
		updateSprite(sprites);
		float progress = age / (float) maxAge;
		alpha = style.alpha() * Math.min(1, (1 - progress) * 2);
	}

	@Override
	public float getSize(float tickProgress) {
		float progress = Math.min(1, (age + tickProgress) / maxAge);
		float eased = 1 - (1 - progress) * (1 - progress);
		return baseSize * (1 + (style.growth() - 1) * eased);
	}

	@Override
	public int getBrightness(float tint) {
		return style.glowing() ? FULL_BRIGHT : super.getBrightness(tint);
	}

	@Override
	public BillboardParticle.RenderType getRenderType() {
		return BillboardParticle.RenderType.PARTICLE_ATLAS_TRANSLUCENT;
	}
}
