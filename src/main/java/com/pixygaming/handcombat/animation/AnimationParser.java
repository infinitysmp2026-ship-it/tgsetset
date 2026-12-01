package com.pixygaming.handcombat.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the animation JSON format.
 *
 * <pre>{@code
 * {
 *   "length": 8, "loop": false, "blend_in": 2, "blend_out": 4, "face_look": true,
 *   "bones": {
 *     "right_arm": [
 *       {"t": 0, "rot": [0, 0, 0]},
 *       {"t": 3, "rot": [-90, 0, 0], "pos": [0, 0, -2], "ease": "out_back"}
 *     ]
 *   }
 * }
 * }</pre>
 */
public final class AnimationParser {
	private AnimationParser() {
	}

	/** @throws IllegalArgumentException if the file is malformed, with a message naming the problem */
	public static Animation parse(String id, Reader reader) {
		try {
			return parse(id, JsonParser.parseReader(reader).getAsJsonObject());
		} catch (IllegalArgumentException e) {
			throw e;
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("Animation " + id + ": " + e.getMessage(), e);
		}
	}

	private static Animation parse(String id, JsonObject json) {
		float length = number(json, "length", 0);
		require(length > 0, id, "length must be positive");
		boolean loop = flag(json, "loop");
		boolean faceLook = flag(json, "face_look");
		boolean cinematic = flag(json, "cinematic");
		float blendIn = number(json, "blend_in", 2);
		float blendOut = number(json, "blend_out", 4);
		require(blendIn >= 0 && blendOut >= 0, id, "blend times must not be negative");

		Map<Bone, List<Keyframe>> tracks = new EnumMap<>(Bone.class);
		JsonObject bones = json.getAsJsonObject("bones");
		require(bones != null && bones.size() > 0, id, "no bones");
		for (Map.Entry<String, JsonElement> entry : bones.entrySet()) {
			Bone bone = Bone.byKey(entry.getKey());
			require(bone != null, id, "unknown bone " + entry.getKey());
			List<Keyframe> keys = new ArrayList<>();
			float previous = -1;
			for (JsonElement element : entry.getValue().getAsJsonArray()) {
				JsonObject k = element.getAsJsonObject();
				float t = number(k, "t", -1);
				require(t >= 0 && t <= length, id, "key time out of range in " + entry.getKey());
				require(t > previous, id, "key times must increase in " + entry.getKey());
				previous = t;
				float[] rot = vector(k, "rot", id);
				float[] pos = vector(k, "pos", id);
				Easing easing = k.has("ease") ? Easing.byKey(k.get("ease").getAsString()) : Easing.IN_OUT_QUAD;
				keys.add(new Keyframe(t, rot[0], rot[1], rot[2], pos[0], pos[1], pos[2], easing));
			}
			require(!keys.isEmpty(), id, "empty track " + entry.getKey());
			tracks.put(bone, keys);
		}
		return new Animation(id, length, loop, faceLook, cinematic, blendIn, blendOut, tracks);
	}

	private static float number(JsonObject json, String key, float fallback) {
		return json.has(key) ? json.get(key).getAsFloat() : fallback;
	}

	private static boolean flag(JsonObject json, String key) {
		return json.has(key) && json.get(key).getAsBoolean();
	}

	private static float[] vector(JsonObject json, String key, String id) {
		float[] out = new float[3];
		if (json.has(key)) {
			JsonArray array = json.getAsJsonArray(key);
			require(array.size() == 3, id, key + " needs three numbers");
			for (int i = 0; i < 3; i++) {
				out[i] = array.get(i).getAsFloat();
				require(Float.isFinite(out[i]), id, key + " must be finite");
			}
		}
		return out;
	}

	private static void require(boolean condition, String id, String message) {
		if (!condition) {
			throw new IllegalArgumentException("Animation " + id + ": " + message);
		}
	}
}
