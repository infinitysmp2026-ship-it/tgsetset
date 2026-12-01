package com.pixygaming.handcombat.animation;

/** One authored key of a bone track. */
public record Keyframe(float time, float pitch, float yaw, float roll, float x, float y, float z, Easing easing) {
}
