package com.pixygaming.handcombat.animation;

import org.junit.Test;

import java.io.StringReader;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

public class AnimationPlayerTest {
	private static Animation arm(String id, float angle, boolean loop) {
		return AnimationParser.parse(id, new StringReader("{\"length\": 10, \"blend_in\": 2, \"blend_out\": 4, "
				+ "\"loop\": " + loop + ", \"bones\": {\"right_arm\": [{\"t\": 0, \"rot\": [" + angle + ", 0, 0]}]}}"));
	}

	@Test
	public void crossFadesFromTheCurrentPose() {
		AnimationPlayer player = new AnimationPlayer();
		player.play(arm("a", -90, true), 0, 1, 1);
		assertEquals(-90, player.sample(5).get(Bone.RIGHT_ARM).pitch(), 0.001);
		player.play(arm("b", -30, true), 5, 1, 1);
		assertEquals(-90, player.sample(5).get(Bone.RIGHT_ARM).pitch(), 0.001);
		assertEquals(-60, player.sample(6).get(Bone.RIGHT_ARM).pitch(), 0.001);
		assertEquals(-30, player.sample(7).get(Bone.RIGHT_ARM).pitch(), 0.001);
	}

	@Test
	public void stopFadesOutThenEnds() {
		AnimationPlayer player = new AnimationPlayer();
		player.play(arm("a", -90, true), 0, 1, 1);
		player.stop(10);
		assertEquals(0.5f, player.sample(12).get(Bone.RIGHT_ARM).weight(), 0.001);
		assertNull(player.sample(14));
	}

	@Test
	public void speedShortensPlayback() {
		AnimationPlayer player = new AnimationPlayer();
		player.play(arm("a", -90, false), 0, 2, 1);
		assertNotNull(player.sample(4));
		assertNull(player.sample(10));
	}

	@Test
	public void malformedFilesAreRejectedWithAMessage() {
		assertThrows(IllegalArgumentException.class,
				() -> AnimationParser.parse("bad", new StringReader("{\"length\": 5, \"bones\": {\"tail\": []}}")));
		assertThrows(IllegalArgumentException.class,
				() -> AnimationParser.parse("bad", new StringReader("[1, 2]")));
	}
}
