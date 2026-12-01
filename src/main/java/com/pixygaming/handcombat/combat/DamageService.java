package com.pixygaming.handcombat.combat;

import com.pixygaming.handcombat.entity.Entities;
import com.pixygaming.handcombat.entity.TargetFilter;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

/** The single place where the mod hurts and moves opponents. */
public final class DamageService {
	private DamageService() {
	}

	/**
	 * Damages a target as a player attack and then applies {@code velocity}.
	 *
	 * @return false if the game, the config or another mod refused the hit; nothing is moved then
	 */
	public static boolean hit(ServerPlayerEntity attacker, LivingEntity target, float amount, Vec3d velocity) {
		if (!damageOnly(attacker, target, amount)) {
			return false;
		}
		if (velocity != null) {
			double resistance = target.getAttributeValue(EntityAttributes.KNOCKBACK_RESISTANCE);
			double scale = Math.max(0, 1 - resistance);
			Entities.push(target, velocity.multiply(scale));
		}
		return true;
	}

	public static boolean damageOnly(ServerPlayerEntity attacker, LivingEntity target, float amount) {
		if (!TargetFilter.canTarget(attacker, target)) {
			return false;
		}
		ServerWorld world = Entities.world(attacker);
		// Gives protection and claim mods the same veto they have over a vanilla attack.
		if (AttackEntityCallback.EVENT.invoker()
				.interact(attacker, world, Hand.MAIN_HAND, target, null) == ActionResult.FAIL) {
			return false;
		}
		// Combos hit faster than vanilla invulnerability frames; move cooldowns limit the rate instead.
		target.timeUntilRegen = 0;
		if (!target.damage(world, attacker.getDamageSources().playerAttack(attacker), Math.max(0.01f, amount))) {
			return false;
		}
		attacker.onAttacking(target);
		attacker.addExhaustion(0.1f);
		return true;
	}
}
