package com.pixygaming.handcombat.client.effects;

import com.pixygaming.handcombat.client.ClientConfig;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import com.pixygaming.handcombat.effects.EffectType;
import com.pixygaming.handcombat.effects.ModParticles;
import com.pixygaming.handcombat.networking.EffectPayload;
import com.pixygaming.handcombat.utility.Vec3;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Draws combat effects. All particle counts are small and scale with the particle intensity setting.
 *
 * <p>For the {@code impact} and {@code shockwave} particles, which do not move, the x velocity passed
 * to the game carries the size multiplier.
 */
public final class ClientEffects {
	private static final float FLASH_DECAY = 0.22f;

	/** A short-lived trail that follows a fast-moving entity. */
	private static final class Trail {
		final int entityId;
		final boolean smoke;
		int ticksLeft;

		Trail(int entityId, int ticks, boolean smoke) {
			this.entityId = entityId;
			this.ticksLeft = ticks;
			this.smoke = smoke;
		}
	}

	private static final List<Trail> TRAILS = new ArrayList<>();
	private static float flash;

	private ClientEffects() {
	}

	/** Current screen flash strength, 0 to 1. */
	public static float flash() {
		return flash;
	}

	public static void apply(MinecraftClient client, EffectPayload payload) {
		ClientWorld world = client.world;
		EffectType type = EffectType.byId(payload.type());
		if (world == null || client.player == null || type == null) {
			return;
		}
		Vec3d pos = new Vec3d(payload.x(), payload.y(), payload.z());
		Vec3d direction = new Vec3d(payload.dx(), payload.dy(), payload.dz());
		float strength = payload.strength();
		boolean mine = payload.sourceId() == client.player.getId();
		boolean onMe = payload.targetId() == client.player.getId();
		ClientCombatState.Fighter source = ClientCombatState.fighter(payload.sourceId());
		boolean raging = source != null && source.raging();

		switch (type) {
			case PUNCH_IMPACT -> {
				stationary(world, ModParticles.IMPACT, pos, 0.8 + strength * 0.4);
				burst(world, ModParticles.ENERGY, pos, 4, 0.12);
				shake(mine, onMe, 0.12f, 0.22f);
			}
			case KICK_IMPACT -> {
				stationary(world, ModParticles.IMPACT, pos, 1.0 + strength * 0.4);
				burst(world, ModParticles.SPEED_LINE, pos, 5, 0.22);
				shake(mine, onMe, 0.18f, 0.3f);
			}
			case HEAVY_IMPACT -> {
				stationary(world, ModParticles.IMPACT, pos, 1.9);
				stationary(world, ModParticles.SHOCKWAVE, pos, 1.1);
				burst(world, ModParticles.ENERGY, pos, 8, 0.25);
				burst(world, ModParticles.DARK_SMOKE, pos, 4, 0.06);
				shake(mine, onMe, 0.4f, 0.55f);
				if (mine || onMe) {
					flash(0.65f);
				}
			}
			case WHOOSH -> {
				// Streaks right in front of your own eyes would only get in the way.
				if (!mine || !client.options.getPerspective().isFirstPerson()) {
					drift(world, ModParticles.SPEED_LINE, pos, direction, 2, 0.25, 0.25);
				}
			}
			case TELEPORT_VANISH -> {
				cloud(world, ModParticles.DARK_SMOKE, pos, 14, 0.4, 0.9, 0.04);
				cloud(world, ModParticles.ENERGY, pos, 10, 0.5, 1.0, 0.02);
			}
			case TELEPORT_APPEAR -> {
				cloud(world, ModParticles.DARK_SMOKE, pos, 8, 0.4, 0.8, 0.05);
				burst(world, ModParticles.ENERGY, pos, 12, 0.2);
				stationary(world, ModParticles.SHOCKWAVE, pos, 0.8);
				shake(mine, onMe, 0.2f, 0.15f);
			}
			case TELEPORT_TRAIL -> trailLine(world, pos, direction);
			case DASH -> {
				drift(world, ModParticles.SPEED_LINE, pos.add(0, 0.9, 0), direction.multiply(-1), 6, 0.6, 0.2);
				cloud(world, ModParticles.DARK_SMOKE, pos.add(0, 0.15, 0), 4, 0.35, 0.1, 0.03);
				TRAILS.add(new Trail(payload.sourceId(), 6, false));
			}
			case AIR_DASH -> {
				drift(world, ModParticles.SPEED_LINE, pos, direction.multiply(-1), 4, 0.5, 0.2);
				cloud(world, ModParticles.ENERGY, pos, 3, 0.35, 0.4, 0.02);
				TRAILS.add(new Trail(payload.sourceId(), 5, false));
			}
			case JUMP_BURST -> {
				stationary(world, ModParticles.SHOCKWAVE, pos.add(0, 0.1, 0), 0.7);
				ring(world, ModParticles.DARK_SMOKE, pos.add(0, 0.1, 0), 6, 0.08);
				TRAILS.add(new Trail(payload.sourceId(), 7, false));
			}
			case GROUND_IMPACT -> {
				stationary(world, ModParticles.SHOCKWAVE, pos.add(0, 0.15, 0), 1.6 * strength);
				ring(world, ModParticles.DARK_SMOKE, pos.add(0, 0.15, 0), 14, 0.16 * strength);
				burst(world, ModParticles.ENERGY, pos.add(0, 0.3, 0), 6, 0.18);
				debris(world, pos, strength);
				double distance = Math.sqrt(client.player.squaredDistanceTo(pos.x, pos.y, pos.z));
				if (distance < 10) {
					CameraShake.add((float) (0.45 * strength * (1 - distance / 10)));
				}
			}
			case LAUNCH -> {
				drift(world, ModParticles.SPEED_LINE, pos, direction, 8, 0.8, 0.3);
				stationary(world, ModParticles.SHOCKWAVE, pos, 0.9);
				TRAILS.add(new Trail(payload.targetId(), 12, true));
			}
			case CHARGE_RELEASE -> {
				stationary(world, ModParticles.IMPACT, pos, 0.8 + strength);
				stationary(world, ModParticles.SHOCKWAVE, pos, 0.5 + strength * 0.8);
				drift(world, ModParticles.ENERGY, pos, direction, Math.round(8 * strength), 0.35, 0.45);
				shake(mine, onMe, 0.22f * strength, 0.2f);
				if (mine && strength >= 1) {
					flash(0.3f * strength);
				}
			}
			case RAGE_BURST -> {
				stationary(world, ModParticles.SHOCKWAVE, pos, 2.0);
				burst(world, ModParticles.RAGE_SPARK, pos, 20, 0.3);
				ring(world, ModParticles.DARK_SMOKE, pos.add(0, -0.8, 0), 10, 0.15);
				shake(mine, false, 0.55f, 0);
				if (mine) {
					flash(0.5f);
				}
			}
			case GRAB_CATCH -> {
				stationary(world, ModParticles.IMPACT, pos, 0.8);
				cloud(world, ModParticles.ENERGY, pos, 6, 0.4, 0.6, 0.02);
				shake(mine, onMe, 0.1f, 0.2f);
			}
			case THROW_RELEASE -> {
				drift(world, ModParticles.SPEED_LINE, pos, direction, 8, 0.6, 0.35);
				TRAILS.add(new Trail(payload.targetId(), 12, true));
				shake(mine, onMe, 0.25f, 0.3f);
			}
			case COMBO_FINISH -> {
				ring(world, ModParticles.ENERGY, pos, 10, 0.2);
				stationary(world, ModParticles.SHOCKWAVE, pos, 1.3);
				if (mine) {
					flash(0.4f);
				}
			}
		}
		if (raging && isStrike(type)) {
			burst(world, ModParticles.RAGE_SPARK, pos, 6, 0.28);
		}
	}

	/** Continuous effects: trails, the charging hand and the Rage aura. */
	public static void tick(MinecraftClient client) {
		flash = Math.max(0, flash - FLASH_DECAY);
		ClientWorld world = client.world;
		for (Iterator<Trail> it = TRAILS.iterator(); it.hasNext(); ) {
			Trail trail = it.next();
			Entity entity = world.getEntityById(trail.entityId);
			if (entity == null || --trail.ticksLeft < 0) {
				it.remove();
				continue;
			}
			Vec3d body = new Vec3d(entity.getX(), entity.getY() + entity.getHeight() * 0.5, entity.getZ());
			boolean ownView = entity == client.player && client.options.getPerspective().isFirstPerson();
			if (!ownView) {
				cloud(world, ModParticles.ENERGY, body, 2, 0.25, entity.getHeight() * 0.6, 0.0);
				if (trail.smoke) {
					cloud(world, ModParticles.DARK_SMOKE, body, 1, 0.2, 0.3, 0.01);
				}
			}
		}
		ClientCombatState.fighters().forEach((id, fighter) -> {
			if (world.getEntityById(id) instanceof LivingEntity entity && !entity.isInvisible()) {
				boolean ownView = entity == client.player && client.options.getPerspective().isFirstPerson();
				if (fighter.raging()) {
					aura(world, entity, ownView);
				}
				if (fighter.charging()) {
					chargeGlow(world, entity, fighter.chargeLevel(), ownView);
				}
			}
		});
	}

	private static void aura(ClientWorld world, LivingEntity entity, boolean ownView) {
		// Around your own camera the aura stays low and sparse so you can still see.
		double radius = ownView ? 0.8 : 0.5;
		double height = ownView ? 0.7 : entity.getHeight();
		for (int i = count(world, ownView ? 0.5 : 1.4); i > 0; i--) {
			double angle = world.getRandom().nextDouble() * Math.PI * 2;
			Vec3d at = new Vec3d(entity.getX() + Math.cos(angle) * radius,
					entity.getY() + world.getRandom().nextDouble() * height * 0.7,
					entity.getZ() + Math.sin(angle) * radius);
			spawn(world, world.getRandom().nextInt(3) == 0 ? ModParticles.RAGE_SPARK : ModParticles.ENERGY, at,
					new Vec3d(0, 0.05 + world.getRandom().nextDouble() * 0.05, 0));
		}
		// A slow trickle of dark energy being drawn inward.
		if (!ownView && world.getRandom().nextInt(5) == 0) {
			cloud(world, ModParticles.DARK_SMOKE, new Vec3d(entity.getX(), entity.getY() + 0.2, entity.getZ()), 1, 0.6,
					0.2, 0.01);
		}
	}

	/** Motes streaming into the right fist; more of them, from further out, as the charge builds. */
	private static void chargeGlow(ClientWorld world, LivingEntity entity, float level, boolean ownView) {
		Vec3d hand;
		if (ownView) {
			Vec3d look = entity.getRotationVector();
			Vec3 right = Vec3.right(entity.getYaw());
			hand = entity.getEyePos().add(look.multiply(0.8)).add(right.x() * 0.45, -0.3, right.z() * 0.45);
		} else {
			Vec3 right = Vec3.right(entity.bodyYaw);
			Vec3 forward = Vec3.forward(entity.bodyYaw);
			hand = new Vec3d(entity.getX() + right.x() * 0.45 - forward.x() * 0.2, entity.getY() + 1.0,
					entity.getZ() + right.z() * 0.45 - forward.z() * 0.2);
		}
		double spread = (ownView ? 0.25 : 0.5) + level * 0.4;
		for (int i = count(world, 0.6 + level * 2.4); i > 0; i--) {
			Vec3d offset = randomUnit(world).multiply(spread);
			spawn(world, level >= 1 && i % 2 == 0 ? ModParticles.RAGE_SPARK : ModParticles.ENERGY, hand.add(offset),
					offset.multiply(-0.14));
		}
	}

	private static boolean isStrike(EffectType type) {
		return type == EffectType.PUNCH_IMPACT || type == EffectType.KICK_IMPACT || type == EffectType.HEAVY_IMPACT
				|| type == EffectType.CHARGE_RELEASE || type == EffectType.GROUND_IMPACT;
	}

	private static void shake(boolean mine, boolean onMe, float asAttacker, float asTarget) {
		if (onMe) {
			CameraShake.add(asTarget);
		} else if (mine) {
			CameraShake.add(asAttacker);
		}
	}

	private static void flash(float amount) {
		if (ClientConfig.get().impactFlash) {
			flash = Math.min(1, Math.max(flash, amount));
		}
	}

	// ------------------------------------------------------------------ particle patterns

	/** Scales a particle count by the intensity setting, rounding fractions randomly. */
	private static int count(ClientWorld world, double base) {
		double scaled = base * ClientConfig.get().particleIntensity;
		int whole = (int) scaled;
		return world.getRandom().nextDouble() < scaled - whole ? whole + 1 : whole;
	}

	private static void spawn(ClientWorld world, ParticleEffect effect, Vec3d pos, Vec3d velocity) {
		world.addParticleClient(effect, pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z);
	}

	private static void stationary(ClientWorld world, ParticleEffect effect, Vec3d pos, double size) {
		if (ClientConfig.get().particleIntensity > 0) {
			spawn(world, effect, pos, new Vec3d(size, 0, 0));
		}
	}

	private static Vec3d randomUnit(ClientWorld world) {
		double y = world.getRandom().nextDouble() * 2 - 1;
		double angle = world.getRandom().nextDouble() * Math.PI * 2;
		double flat = Math.sqrt(1 - y * y);
		return new Vec3d(Math.cos(angle) * flat, y, Math.sin(angle) * flat);
	}

	/** Particles flying outward in all directions. */
	private static void burst(ClientWorld world, ParticleEffect effect, Vec3d pos, int base, double speed) {
		for (int i = count(world, base); i > 0; i--) {
			spawn(world, effect, pos, randomUnit(world).multiply(speed * (0.5 + world.getRandom().nextDouble() * 0.5)));
		}
	}

	/** A horizontal ring spreading outward. */
	private static void ring(ClientWorld world, ParticleEffect effect, Vec3d pos, int base, double speed) {
		int n = count(world, base);
		for (int i = 0; i < n; i++) {
			double angle = Math.PI * 2 * i / n;
			Vec3d out = new Vec3d(Math.cos(angle), 0, Math.sin(angle));
			spawn(world, effect, pos.add(out.multiply(0.35)), out.multiply(speed));
		}
	}

	/** Particles scattered in a column around {@code center}, drifting slowly. */
	private static void cloud(ClientWorld world, ParticleEffect effect, Vec3d center, int base, double width,
			double height, double speed) {
		for (int i = count(world, base); i > 0; i--) {
			Vec3d at = center.add((world.getRandom().nextDouble() - 0.5) * width * 2,
					(world.getRandom().nextDouble() - 0.5) * height * 2,
					(world.getRandom().nextDouble() - 0.5) * width * 2);
			spawn(world, effect, at, randomUnit(world).multiply(speed));
		}
	}

	/** Particles spread around {@code pos}, all travelling along {@code direction}. */
	private static void drift(ClientWorld world, ParticleEffect effect, Vec3d pos, Vec3d direction, int base,
			double spread, double speed) {
		Vec3d unit = direction.lengthSquared() < 1.0e-6 ? Vec3d.ZERO : direction.normalize();
		for (int i = count(world, base); i > 0; i--) {
			Vec3d at = pos.add(randomUnit(world).multiply(spread * world.getRandom().nextDouble()));
			spawn(world, effect, at, unit.multiply(speed * (0.6 + world.getRandom().nextDouble() * 0.6)));
		}
	}

	/** Energy and smoke along the path of a teleport. */
	private static void trailLine(ClientWorld world, Vec3d from, Vec3d offset) {
		int steps = Math.min(24, (int) (offset.length() / 0.45));
		for (int i = 0; i <= steps; i++) {
			Vec3d at = from.add(offset.multiply(steps == 0 ? 0 : i / (double) steps));
			cloud(world, ModParticles.ENERGY, at, 1, 0.12, 0.3, 0.01);
			if (i % 3 == 0) {
				cloud(world, ModParticles.DARK_SMOKE, at, 1, 0.1, 0.2, 0.01);
			}
		}
	}

	/** Chips of whatever block was hit. */
	private static void debris(ClientWorld world, Vec3d feet, float strength) {
		BlockState ground = world.getBlockState(BlockPos.ofFloored(feet.x, feet.y - 0.2, feet.z));
		if (ground.isAir()) {
			return;
		}
		ParticleEffect chips = new BlockStateParticleEffect(ParticleTypes.BLOCK, ground);
		for (int i = count(world, 12 * strength); i > 0; i--) {
			double angle = world.getRandom().nextDouble() * Math.PI * 2;
			double radius = 0.3 + world.getRandom().nextDouble() * 0.9;
			spawn(world, chips, feet.add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius),
					new Vec3d(Math.cos(angle) * 2, 3, Math.sin(angle) * 2));
		}
	}

	public static void clear() {
		TRAILS.clear();
		flash = 0;
	}
}
