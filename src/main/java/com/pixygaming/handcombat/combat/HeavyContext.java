package com.pixygaming.handcombat.combat;

/**
 * What the server sees when a heavy attack is requested.
 *
 * @param airborne       the fighter is off the ground
 * @param sneaking       the sneak key is held
 * @param sprinting      the fighter is sprinting
 * @param meleeTarget    an opponent is within arm's or leg's reach
 * @param farTarget      an opponent is aimed at within teleport range
 * @param slamTarget     an opponent is within Sky Slam range
 * @param airborneTarget one of the opponents within Sky Slam range is in the air
 */
public record HeavyContext(boolean airborne, boolean sneaking, boolean sprinting, boolean meleeTarget,
		boolean farTarget, boolean slamTarget, boolean airborneTarget) {
}
