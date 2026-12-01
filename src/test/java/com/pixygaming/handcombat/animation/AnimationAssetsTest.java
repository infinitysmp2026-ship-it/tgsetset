package com.pixygaming.handcombat.animation;

import com.pixygaming.handcombat.combat.MoveId;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Checks the shipped animation files. */
public class AnimationAssetsTest {
	static Animation load(String id) throws IOException {
		String path = "/assets/pixyhandcombat/animations/" + id + ".json";
		InputStream stream = AnimationAssetsTest.class.getResourceAsStream(path);
		assertNotNull("missing " + path, stream);
		try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			return AnimationParser.parse(id, reader);
		}
	}

	@Test
	public void everyRequestedAnimationExistsAndParses() throws IOException {
		for (String id : AnimationIds.all()) {
			load(id);
		}
	}

	@Test
	public void attackAnimationsMatchTheirFrameData() throws IOException {
		for (MoveId move : MoveId.values()) {
			// The grab is split into reach, lift and throw phases.
			if (move != MoveId.GRAB) {
				assertEquals(move.name(), move.duration(), load(move.animation()).length(), 0.001);
			}
		}
	}

	@Test
	public void everyMoveHasItsOwnAnimation() {
		long distinct = java.util.Arrays.stream(MoveId.values()).map(MoveId::animation).distinct().count();
		assertEquals(MoveId.values().length, distinct);
	}

	@Test
	public void onlySustainedStatesLoop() throws IOException {
		Set<String> loops = Set.of(AnimationIds.CHARGE_HOLD, AnimationIds.GRABBED, AnimationIds.THROWN,
				AnimationIds.LAUNCHED, AnimationIds.SLAMMED, AnimationIds.AERIAL_IDLE);
		for (String id : AnimationIds.all()) {
			assertEquals(id, loops.contains(id), load(id).loop());
		}
	}

	@Test
	public void attacksMoveTheBodyNotJustOneArm() throws IOException {
		for (MoveId move : MoveId.values()) {
			Animation animation = load(move.animation());
			assertTrue(move + " has no torso or body motion",
					!animation.track(Bone.TORSO).isEmpty() || !animation.track(Bone.ROOT).isEmpty());
		}
	}

	@Test
	public void playbackEasesInAndOut() throws IOException {
		for (String id : AnimationIds.all()) {
			Animation animation = load(id);
			if (animation.loop() || animation.blendIn() <= 0) {
				continue;
			}
			AnimationPlayer player = new AnimationPlayer();
			player.play(animation, 0, 1, 1);
			Pose start = player.sample(0);
			assertTrue(id + " snaps in", start == null || start.strength() < 0.01f);
			float end = animation.length() + animation.blendOut() + 0.1f;
			Pose nearEnd = player.sample(end - 0.2f);
			assertTrue(id + " snaps out", nearEnd == null || nearEnd.strength() < 0.2f);
			assertTrue(id + " never finishes", player.sample(end) == null);
		}
	}
}
