package com.pixygaming.handcombat.animation;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** An immutable keyframe animation, measured in game ticks. */
public final class Animation {
	private final String id;
	private final float length;
	private final boolean loop;
	private final boolean faceLook;
	private final boolean cinematic;
	private final float blendIn;
	private final float blendOut;
	private final Map<Bone, List<Keyframe>> tracks;

	Animation(String id, float length, boolean loop, boolean faceLook, boolean cinematic, float blendIn,
			float blendOut, Map<Bone, List<Keyframe>> tracks) {
		this.id = id;
		this.length = length;
		this.loop = loop;
		this.faceLook = faceLook;
		this.cinematic = cinematic;
		this.blendIn = blendIn;
		this.blendOut = blendOut;
		this.tracks = new EnumMap<>(Bone.class);
		tracks.forEach((bone, keys) -> this.tracks.put(bone, List.copyOf(keys)));
	}

	public String id() {
		return id;
	}

	public float length() {
		return length;
	}

	public boolean loop() {
		return loop;
	}

	/** Worth switching to third person for, if the player enabled that. */
	public boolean cinematic() {
		return cinematic;
	}

	public float blendIn() {
		return blendIn;
	}

	public float blendOut() {
		return blendOut;
	}

	public List<Keyframe> track(Bone bone) {
		return tracks.getOrDefault(bone, List.of());
	}

	/** Pose at {@code time} ticks; looping animations wrap, others hold their ends. */
	public Pose sample(float time) {
		float t = loop ? ((time % length) + length) % length : Math.max(0, Math.min(length, time));
		Pose pose = new Pose();
		pose.setFaceLook(faceLook);
		tracks.forEach((bone, keys) -> pose.put(bone, sampleTrack(keys, t)));
		return pose;
	}

	private static BonePose sampleTrack(List<Keyframe> keys, float t) {
		Keyframe first = keys.get(0);
		if (t <= first.time()) {
			return pose(first);
		}
		for (int i = 1; i < keys.size(); i++) {
			Keyframe b = keys.get(i);
			if (t <= b.time()) {
				Keyframe a = keys.get(i - 1);
				float f = b.easing().apply((t - a.time()) / (b.time() - a.time()));
				return new BonePose(
						lerp(a.pitch(), b.pitch(), f), lerp(a.yaw(), b.yaw(), f), lerp(a.roll(), b.roll(), f),
						lerp(a.x(), b.x(), f), lerp(a.y(), b.y(), f), lerp(a.z(), b.z(), f), 1);
			}
		}
		return pose(keys.get(keys.size() - 1));
	}

	private static BonePose pose(Keyframe k) {
		return new BonePose(k.pitch(), k.yaw(), k.roll(), k.x(), k.y(), k.z(), 1);
	}

	private static float lerp(float a, float b, float t) {
		return a + (b - a) * t;
	}
}
