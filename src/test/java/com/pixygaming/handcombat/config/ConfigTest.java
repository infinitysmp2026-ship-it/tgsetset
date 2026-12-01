package com.pixygaming.handcombat.config;

import com.pixygaming.handcombat.combat.MoveId;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ConfigTest {
	@Rule
	public final TemporaryFolder folder = new TemporaryFolder();

	private JsonConfigFile.Result<CombatConfig> load(Path path) {
		return JsonConfigFile.load(path, CombatConfig.class, CombatConfig::new, CombatConfig::sanitize);
	}

	@Test
	public void defaultsCoverEveryMove() {
		CombatConfig config = CombatConfig.createDefault();
		for (MoveId move : MoveId.values()) {
			assertNotNull(config.moves.get(move.key()));
			assertTrue(config.move(move).enabled);
		}
	}

	@Test
	public void createsTheFileOnFirstRun() {
		Path path = folder.getRoot().toPath().resolve("sub/pixy.json");
		assertNull(load(path).problem());
		assertTrue(Files.exists(path));
	}

	@Test
	public void keepsUserValuesAndFillsTheRest() throws IOException {
		Path path = folder.getRoot().toPath().resolve("pixy.json");
		Files.writeString(path, "{\"damageMultiplier\": 2.0, \"moves\": {\"grab\": {\"enabled\": false}}}",
				StandardCharsets.UTF_8);
		CombatConfig config = load(path).value();
		assertEquals(2.0, config.damageMultiplier, 0);
		assertEquals(false, config.move(MoveId.GRAB).enabled);
		assertTrue(config.move(MoveId.GRAB).range > 0);
		assertEquals(MoveId.LEFT_PUNCH.defaultDamage(), config.move(MoveId.LEFT_PUNCH).damage, 0.001);
	}

	@Test
	public void clampsDangerousValues() throws IOException {
		Path path = folder.getRoot().toPath().resolve("pixy.json");
		Files.writeString(path, "{\"knockbackMultiplier\": 9999, \"rage\": {\"durationTicks\": 99999999, "
				+ "\"cooldownTicks\": 0}, \"targeting\": null}", StandardCharsets.UTF_8);
		CombatConfig config = load(path).value();
		assertEquals(5, config.knockbackMultiplier, 0);
		assertTrue("Rage Mode must stay temporary", config.rage.durationTicks <= 1200);
		assertTrue(config.rage.cooldownTicks >= 100);
		assertNotNull(config.targeting);
	}

	@Test
	public void brokenFilesAreReportedAndLeftAlone() throws IOException {
		Path path = folder.getRoot().toPath().resolve("pixy.json");
		Files.writeString(path, "{ this is not json", StandardCharsets.UTF_8);
		JsonConfigFile.Result<CombatConfig> result = load(path);
		assertNotNull(result.problem());
		assertNotNull(result.value().moves.get("grab"));
		assertEquals("{ this is not json", Files.readString(path, StandardCharsets.UTF_8));
	}

	@Test
	public void clientSettingsAreClamped() {
		ClientSettings settings = new ClientSettings();
		settings.particleIntensity = 50;
		settings.cameraShakeStrength = Double.NaN;
		settings.sanitize();
		assertEquals(2, settings.particleIntensity, 0);
		assertEquals(1, settings.cameraShakeStrength, 0);
	}
}
