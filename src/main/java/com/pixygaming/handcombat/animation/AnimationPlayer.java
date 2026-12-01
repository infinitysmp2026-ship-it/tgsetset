package com.pixygaming.handcombat.animation;

/**
 * Playback state of one entity. Starting a new animation cross-fades from whatever is currently
 * visible, and a finished animation eases back to the vanilla pose, so the model never snaps.
 */
public final class AnimationPlayer {
	private Animation current;
	private Pose from;
	private float start;
	private float speed = 1;
	private float blendScale = 1;
	private float stopAt = -1;

	/** Starts {@code animation} at time {@code now} (in ticks). */
	public void play(Animation animation, float now, float playbackSpeed, float blendTimeScale) {
		Pose visible = sample(now);
		from = visible == null ? null : visible.wrapped();
		current = animation;
		start = now;
		speed = playbackSpeed <= 0 ? 1 : playbackSpeed;
		blendScale = blendTimeScale;
		stopAt = -1;
	}

	/** Eases out of the current animation, e.g. when a grab or charge is interrupted. */
	public void stop(float now) {
		if (current != null && stopAt < 0) {
			stopAt = now;
		}
	}

	/** Pose at {@code now}, or {@code null} when nothing is playing. */
	public Pose sample(float now) {
		if (current == null) {
			return null;
		}
		float t = Math.max(0, now - start) * speed;
		float blendOut = current.blendOut() * blendScale;
		Pose pose;
		if (stopAt >= 0) {
			float since = Math.max(0, now - stopAt);
			if (since >= blendOut) {
				return finish();
			}
			float held = Math.max(0, stopAt - start) * speed;
			pose = withBlendIn(current.sample(held), held).wrapped().faded(1 - since / Math.max(0.001f, blendOut));
			return pose;
		}
		if (!current.loop() && t >= current.length()) {
			float since = (t - current.length()) / speed;
			if (since >= blendOut) {
				return finish();
			}
			return current.sample(current.length()).wrapped().faded(1 - smooth(since / blendOut));
		}
		return withBlendIn(current.sample(t), t);
	}

	private Pose withBlendIn(Pose pose, float t) {
		float blendIn = current.blendIn() * blendScale;
		if (t < blendIn) {
			return Pose.blend(from, pose, smooth(t / blendIn));
		}
		return pose;
	}

	private Pose finish() {
		current = null;
		from = null;
		return null;
	}

	public boolean idle() {
		return current == null;
	}

	/** The animation being played, or {@code null}. */
	public Animation current() {
		return current;
	}

	private static float smooth(float t) {
		float c = Math.max(0, Math.min(1, t));
		return c * c * (3 - 2 * c);
	}
}
