package com.pixygaming.handcombat.client.hud;

import com.pixygaming.handcombat.abilities.ChargeMath;
import com.pixygaming.handcombat.client.ClientConfig;
import com.pixygaming.handcombat.client.effects.ClientEffects;
import com.pixygaming.handcombat.client.input.CombatControls;
import com.pixygaming.handcombat.client.state.ClientCombatState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;

import java.util.Map;

/** Impact flash, stance marker, Rage and charge bars, cooldowns and the combo counter. */
public final class CombatHud {
	private static final int WHITE = 0xFFFFFFFF;
	private static final int LAVENDER = 0xFFD9C2FF;
	private static final int VIOLET = 0xFF9B4DFF;
	private static final int MAGENTA = 0xFFFF4FD8;
	private static final int BACKDROP = 0x90100818;
	private static final int FLASH_RGB = 0x00EBDCFF;
	/** Only cooldowns at least this long are listed; shorter ones would just flicker. */
	private static final int LISTED_COOLDOWN_TICKS = 20;
	private static final int MAX_LISTED = 8;

	private CombatHud() {
	}

	public static void render(DrawContext context, RenderTickCounter tickCounter) {
		MinecraftClient client = MinecraftClient.getInstance();
		if (client.player == null || client.options.hudHidden) {
			return;
		}
		int width = context.getScaledWindowWidth();
		int height = context.getScaledWindowHeight();
		flash(context, width, height);
		if (!ClientConfig.get().showHud) {
			return;
		}
		TextRenderer text = client.textRenderer;
		ClientCombatState.Fighter self = ClientCombatState.fighter(client.player.getId());
		boolean ready = CombatControls.combatReady(client);

		if (ready) {
			context.drawTextWithShadow(text, Text.translatable("hud.pixyhandcombat.stance"), 6, height - 14, LAVENDER);
		}
		if (self != null && self.raging()) {
			context.drawTextWithShadow(text, Text.translatable("hud.pixyhandcombat.rage"), 6, height - 34, MAGENTA);
			bar(context, 6, height - 23, 80, self.rageLeft(), MAGENTA);
		}
		if (self != null && self.charging()) {
			float level = self.chargeLevel();
			int stage = ChargeMath.stage(level);
			int color = stage == 3 ? MAGENTA : stage == 2 ? VIOLET : LAVENDER;
			bar(context, width / 2 - 30, height / 2 + 14, 60, level, color);
		}
		int hits = ClientCombatState.comboHits();
		if (hits >= 2) {
			context.drawTextWithShadow(text, Text.translatable("hud.pixyhandcombat.hits", hits), width / 2 + 24,
					height / 2 - 24, WHITE);
		}
		if (hits >= 1 && !ClientCombatState.comboName().isEmpty()) {
			context.drawCenteredTextWithShadow(text, Text.translatable(ClientCombatState.comboName()), width / 2,
					height / 2 - 40, MAGENTA);
		}
		if (ready) {
			cooldowns(context, text, width, height);
		}
	}

	private static void flash(DrawContext context, int width, int height) {
		float flash = ClientEffects.flash();
		if (flash > 0.01f && ClientConfig.get().impactFlash) {
			// Capped well below opaque so the flash never hides the fight.
			int alpha = (int) (flash * 90 * ClientConfig.get().impactFlashStrength);
			if (alpha > 0) {
				context.fill(0, 0, width, height, alpha << 24 | FLASH_RGB);
			}
		}
	}

	private static void bar(DrawContext context, int x, int y, int width, float fraction, int color) {
		context.fill(x - 1, y - 1, x + width + 1, y + 5, BACKDROP);
		int filled = Math.round(width * Math.max(0, Math.min(1, fraction)));
		if (filled > 0) {
			context.fill(x, y, x + filled, y + 4, color);
		}
	}

	private static void cooldowns(DrawContext context, TextRenderer text, int width, int height) {
		int y = height - 40;
		int listed = 0;
		for (Map.Entry<String, ClientCombatState.Cooldown> entry : ClientCombatState.cooldowns().entrySet()) {
			ClientCombatState.Cooldown cooldown = entry.getValue();
			if (cooldown.duration() < LISTED_COOLDOWN_TICKS || cooldown.ticksLeft() <= 0) {
				continue;
			}
			Text name = Text.translatable("cooldown.pixyhandcombat." + entry.getKey());
			String seconds = (cooldown.ticksLeft() + 19) / 20 + "s";
			int right = width - 6;
			context.drawTextWithShadow(text, seconds, right - text.getWidth(seconds), y, WHITE);
			context.drawTextWithShadow(text, name, right - 24 - text.getWidth(name), y, LAVENDER);
			context.fill(right - 24 - text.getWidth(name), y + 9,
					right - 24 - Math.round(text.getWidth(name) * (1 - cooldown.left())), y + 10, VIOLET);
			y -= 12;
			if (++listed >= MAX_LISTED) {
				return;
			}
		}
	}
}
