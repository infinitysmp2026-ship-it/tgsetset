package com.pixygaming.handcombat.combat;

import com.pixygaming.handcombat.movement.DodgePicker;
import com.pixygaming.handcombat.movement.MovementMath;
import org.junit.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The five-input control scheme: light chains, heavy choice and random dodge. */
public class MoveSelectorTest {
	private static final Predicate<MoveId> ALL = move -> true;
	/** On the ground, an opponent in reach, nothing special going on. */
	private static final HeavyContext CLOSE = new HeavyContext(false, false, false, true, true, true, false);

	private final MoveSelector selector = new MoveSelector();

	private MoveId light(boolean airborne, long now, Predicate<MoveId> ready) {
		MoveId move = selector.selectLight(airborne, now, ready);
		selector.onStarted(move, now, 30);
		return move;
	}

	private MoveId heavy(HeavyContext context, long now) {
		MoveId move = selector.heavyCandidates(context, now, ALL).get(0);
		selector.onStarted(move, now, 30);
		return move;
	}

	/** Clicks repeatedly, each time as soon as the last move allows, respecting real cooldowns. */
	private List<MoveId> clickRepeatedly(int clicks) {
		CooldownTracker cooldowns = new CooldownTracker();
		List<MoveId> moves = new ArrayList<>();
		long now = 0;
		for (int i = 0; i < clicks; i++) {
			long at = now;
			MoveId move = light(false, at, m -> cooldowns.isReady(m.key(), at));
			cooldowns.start(move.key(), at, move.defaultCooldown());
			moves.add(move);
			now += move.cancelTick();
		}
		return moves;
	}

	@Test
	public void clickingPlaysTheChainsInOrder() {
		MoveId[] expected = {
				MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.UPPERCUT,
				MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.FRONT_KICK,
				MoveId.QUICK_PUNCH, MoveId.HOOK_PUNCH, MoveId.ROUNDHOUSE_KICK};
		assertEquals(List.of(expected), clickRepeatedly(expected.length));
	}

	@Test
	public void nonStopClickingUsesEveryGroundLightAttackAndAlwaysHasAMove() {
		List<MoveId> moves = clickRepeatedly(100);
		Set<MoveId> seen = EnumSet.copyOf(moves);
		for (MoveId move : new MoveId[]{MoveId.LEFT_PUNCH, MoveId.RIGHT_PUNCH, MoveId.QUICK_PUNCH,
				MoveId.DOUBLE_PUNCH, MoveId.HOOK_PUNCH, MoveId.UPPERCUT, MoveId.FLURRY, MoveId.FRONT_KICK,
				MoveId.ROUNDHOUSE_KICK, MoveId.SIDE_KICK, MoveId.DOUBLE_KICK}) {
			assertTrue(move + " never appeared in " + moves, seen.contains(move));
		}
	}

	@Test
	public void anAbandonedChainIsFollowedByTheNextOne() {
		light(false, 0, ALL);
		assertEquals(MoveId.LEFT_PUNCH, light(false, 500, ALL));
		light(false, 510, ALL);
		assertEquals(MoveId.FRONT_KICK, light(false, 520, ALL));
	}

	@Test
	public void aCoolingMoveIsSkippedRatherThanStalling() {
		light(false, 0, ALL);
		light(false, 5, ALL);
		assertNotEquals(MoveId.UPPERCUT, selector.selectLight(false, 11, m -> m != MoveId.UPPERCUT));
		assertNull(selector.selectLight(false, 11, m -> false));
	}

	@Test
	public void airborneClicksUseTheAirChain() {
		assertEquals(MoveId.JUMP_KICK, light(true, 0, ALL));
		assertEquals(MoveId.LEFT_PUNCH, light(true, 12, ALL));
		assertEquals(MoveId.RIGHT_PUNCH, light(true, 17, ALL));
	}

	@Test
	public void namedCombosComeOutOfTheNewControls() {
		ComboTracker tracker = new ComboTracker();
		Set<ComboType> landed = EnumSet.noneOf(ComboType.class);
		long now = 0;
		for (MoveId move : clickRepeatedly(6)) {
			ComboType combo = tracker.preview(move, 1, now);
			if (combo != null) {
				landed.add(combo);
			}
			tracker.record(move, 1, now, 30);
			now += move.cancelTick();
		}
		assertTrue(landed.toString(), landed.contains(ComboType.RISING_FANG));
		assertTrue(landed.toString(), landed.contains(ComboType.BREAKER));
	}

	@Test
	public void meteorRushIsSprintHeavyThenClickThenHeavy() {
		HeavyContext sprinting = new HeavyContext(false, false, true, true, true, true, false);
		assertEquals(MoveId.FLYING_KICK, heavy(sprinting, 0));
		// Still airborne from the kick: the click must be a punch, not the usual jump kick.
		MoveId punch = light(true, 20, ALL);
		assertEquals(MoveCategory.PUNCH, punch.category());
		assertEquals(MoveId.HEAVY_PUNCH, heavy(sprinting, 28));
	}

	@Test
	public void repeatedHeavyAttacksRotate() {
		MoveId[] expected = {MoveId.HEAVY_PUNCH, MoveId.HEAVY_KICK, MoveId.SKY_UPPERCUT, MoveId.SPINNING_KICK,
				MoveId.RAPID_PUNCH, MoveId.HEAVY_PUNCH};
		for (int i = 0; i < expected.length; i++) {
			assertEquals(expected[i], heavy(CLOSE, i * 40L));
		}
		assertEquals(MoveId.HEAVY_PUNCH, heavy(CLOSE, 5000));
	}

	@Test
	public void heavyFitsTheSituation() {
		HeavyContext juggle = new HeavyContext(true, false, false, true, true, true, true);
		assertEquals(MoveId.SKY_SLAM, selector.heavyCandidates(juggle, 0, ALL).get(0));
		assertTrue(!selector.heavyCandidates(juggle, 0, ALL).contains(MoveId.SKY_UPPERCUT));

		HeavyContext distant = new HeavyContext(false, false, false, false, true, false, false);
		assertEquals(MoveId.TELEPORT_STRIKE, selector.heavyCandidates(distant, 0, ALL).get(0));

		HeavyContext sneaking = new HeavyContext(false, true, false, true, true, true, false);
		assertEquals(MoveId.HEAVY_KICK, selector.heavyCandidates(sneaking, 0, ALL).get(0));

		HeavyContext nobody = new HeavyContext(false, false, false, false, false, false, false);
		List<MoveId> moves = selector.heavyCandidates(nobody, 0, ALL);
		assertEquals(MoveId.HEAVY_PUNCH, moves.get(0));
		assertTrue(!moves.contains(MoveId.SKY_SLAM) && !moves.contains(MoveId.TELEPORT_STRIKE));
		assertTrue(selector.heavyCandidates(nobody, 0, m -> false).isEmpty());
	}

	@Test
	public void everyMoveIsReachableFromTheSimpleControls() {
		// Grab is Alt + Use and the charged punch is holding Alt; the rest comes from the selector.
		Set<MoveId> seen = EnumSet.of(MoveId.GRAB, MoveId.CHARGED_PUNCH);
		seen.addAll(clickRepeatedly(100));
		seen.add(light(true, 10_000, ALL));
		for (int bits = 0; bits < 128; bits++) {
			HeavyContext context = new HeavyContext((bits & 1) != 0, (bits & 2) != 0, (bits & 4) != 0,
					(bits & 8) != 0, (bits & 16) != 0, (bits & 32) != 0, (bits & 64) != 0);
			seen.addAll(selector.heavyCandidates(context, 20_000, ALL));
		}
		assertEquals(EnumSet.allOf(MoveId.class), seen);
	}

	@Test
	public void directKickKeyStillPicksVariants() {
		assertEquals(MoveId.JUMP_KICK, selector.selectKick(InputFlags.NONE, true, 0, ALL));
		assertEquals(MoveId.FRONT_KICK, selector.selectKick(InputFlags.NONE, false, 0, ALL));
		assertEquals(MoveId.DOUBLE_KICK, selector.selectKick(InputFlags.unpack(16), false, 0, ALL));
		assertEquals(MoveId.SPINNING_KICK, selector.selectKick(InputFlags.unpack(2), false, 0, ALL));
	}

	@Test
	public void randomDodgeUsesAllDirectionsWithoutRepeating() {
		Random random = new Random(1);
		Set<MovementMath.Direction> seen = EnumSet.noneOf(MovementMath.Direction.class);
		MovementMath.Direction last = null;
		for (int i = 0; i < 200; i++) {
			MovementMath.Direction next = DodgePicker.pick(random, last, d -> true);
			assertNotEquals(last, next);
			seen.add(next);
			last = next;
		}
		assertEquals(EnumSet.allOf(MovementMath.Direction.class), seen);
	}

	@Test
	public void randomDodgeAvoidsUnsafeDirections() {
		Random random = new Random(2);
		for (int i = 0; i < 50; i++) {
			assertEquals(MovementMath.Direction.LEFT, DodgePicker.pick(random, MovementMath.Direction.LEFT,
					d -> d == MovementMath.Direction.LEFT));
		}
		// Nowhere safe: no direction, so the fighter evades on the spot.
		assertNull(DodgePicker.pick(random, null, d -> false));
	}

	@Test
	public void inputFlagsSurviveTheNetworkEncoding() {
		for (int bits = 0; bits < 64; bits++) {
			assertEquals(bits, InputFlags.unpack(bits).pack());
		}
	}
}
