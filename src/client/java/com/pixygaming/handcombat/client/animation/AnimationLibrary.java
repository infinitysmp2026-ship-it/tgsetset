package com.pixygaming.handcombat.client.animation;

import com.pixygaming.handcombat.PixyHandCombat;
import com.pixygaming.handcombat.animation.Animation;
import com.pixygaming.handcombat.animation.AnimationIds;
import com.pixygaming.handcombat.animation.AnimationParser;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.util.Identifier;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads {@code assets/pixyhandcombat/animations/*.json}. Resource packs can override any animation,
 * and F3+T reloads them while the game runs.
 */
public final class AnimationLibrary implements SynchronousResourceReloader {
	private static final String FOLDER = "animations";
	private static final String SUFFIX = ".json";

	private static Map<String, Animation> animations = Map.of();

	/** The animation with this id, or {@code null}. */
	public static Animation get(String id) {
		return animations.get(id);
	}

	@Override
	public void reload(ResourceManager manager) {
		Map<String, Animation> loaded = new HashMap<>();
		Map<Identifier, Resource> found = manager.findResources(FOLDER,
				id -> id.getNamespace().equals(PixyHandCombat.MOD_ID) && id.getPath().endsWith(SUFFIX));
		found.forEach((location, resource) -> {
			String path = location.getPath();
			String name = path.substring(FOLDER.length() + 1, path.length() - SUFFIX.length());
			try (Reader reader = resource.getReader()) {
				loaded.put(name, AnimationParser.parse(name, reader));
			} catch (Exception e) {
				PixyHandCombat.LOGGER.error("Could not load animation {}: {}", location, e.getMessage());
			}
		});
		for (String required : AnimationIds.all()) {
			if (!loaded.containsKey(required)) {
				PixyHandCombat.LOGGER.warn("Missing animation: {}", required);
			}
		}
		animations = Map.copyOf(loaded);
		PixyHandCombat.LOGGER.info("Loaded {} combat animations", animations.size());
	}
}
