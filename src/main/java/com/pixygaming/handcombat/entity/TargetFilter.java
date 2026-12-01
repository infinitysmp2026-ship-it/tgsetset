package com.pixygaming.handcombat.entity;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.config.CombatConfig;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.Tameable;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Decides what a fighter is allowed to attack, following the server config, PvP rules and teams. */
public final class TargetFilter {
	private TargetFilter() {
	}

	public static boolean canTarget(ServerPlayerEntity attacker, LivingEntity target) {
		if (target == attacker || !target.isAlive() || target.isRemoved() || target.isSpectator()
				|| target.isInvulnerable()) {
			return false;
		}
		if (target.getEntityWorld() != attacker.getEntityWorld()) {
			return false;
		}
		CombatConfig.Targeting rules = PixyHandCombat.config().targeting;
		if (!rules.teammates && attacker.isTeammate(target)) {
			return false;
		}
		if (rules.blacklist.contains(id(target))) {
			return false;
		}
		if (target instanceof PlayerEntity player) {
			return rules.players && !player.isCreative() && attacker.shouldDamagePlayer(player);
		}
		if (target instanceof ArmorStandEntity stand) {
			return rules.armorStands && !stand.isMarker();
		}
		if (!rules.ownPets && target instanceof Tameable pet && pet.getOwner() == attacker) {
			return false;
		}
		return target instanceof Monster ? rules.hostileMobs : rules.passiveMobs;
	}

	/** Whether the target is also small enough and permitted to be lifted. */
	public static boolean canGrab(ServerPlayerEntity attacker, LivingEntity target) {
		CombatConfig.Targeting rules = PixyHandCombat.config().targeting;
		return canTarget(attacker, target)
				&& target.getWidth() <= rules.grabMaxWidth
				&& target.getHeight() <= rules.grabMaxHeight
				&& !target.hasPassengers()
				&& !rules.grabBlacklist.contains(id(target));
	}

	private static String id(LivingEntity entity) {
		return EntityType.getId(entity.getType()).toString();
	}
}
