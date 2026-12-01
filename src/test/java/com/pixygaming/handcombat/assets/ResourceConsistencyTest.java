package com.pixygaming.handcombat.assets;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.pixygaming.handcombat.combat.ComboType;
import com.pixygaming.handcombat.combat.MoveId;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Catches missing translations, textures and other resource slips at build time. */
public class ResourceConsistencyTest {
	private static final String ASSETS = "/assets/pixyhandcombat/";

	private static JsonObject json(String path) throws IOException {
		InputStream stream = ResourceConsistencyTest.class.getResourceAsStream(path);
		assertNotNull("missing " + path, stream);
		try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		}
	}

	private static void exists(String path) {
		assertNotNull("missing " + path, ResourceConsistencyTest.class.getResource(path));
	}

	@Test
	public void movesCombosAndCooldownsAreTranslated() throws IOException {
		JsonObject lang = json(ASSETS + "lang/en_us.json");
		for (MoveId move : MoveId.values()) {
			assertTrue(move.key(), lang.has("cooldown.pixyhandcombat." + move.key()));
		}
		for (String key : List.of("dash", "dodge", "jump", "rage")) {
			assertTrue(key, lang.has("cooldown.pixyhandcombat." + key));
		}
		for (ComboType combo : ComboType.values()) {
			assertTrue(combo.name(), lang.has(combo.translationKey()));
		}
	}

	@Test
	public void everySoundHasATranslatedSubtitle() throws IOException {
		JsonObject lang = json(ASSETS + "lang/en_us.json");
		JsonObject sounds = json(ASSETS + "sounds.json");
		for (String key : sounds.keySet()) {
			String subtitle = sounds.getAsJsonObject(key).get("subtitle").getAsString();
			assertTrue(subtitle, lang.has(subtitle));
		}
	}

	@Test
	public void everyParticleHasItsTextures() throws IOException {
		for (String particle : List.of("impact", "energy", "shockwave", "dark_smoke", "speed_line", "rage_spark")) {
			for (JsonElement texture : json(ASSETS + "particles/" + particle + ".json").getAsJsonArray("textures")) {
				String name = texture.getAsString().replace("pixyhandcombat:", "");
				exists(ASSETS + "textures/particle/" + name + ".png");
			}
		}
	}

	@Test
	public void metadataPointsAtExistingFiles() throws IOException {
		JsonObject mod = json("/fabric.mod.json");
		exists("/" + mod.get("icon").getAsString());
		assertTrue(mod.get("id").getAsString().equals("pixyhandcombat"));
	}
}
