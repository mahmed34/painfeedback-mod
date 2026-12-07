package com.painfeedback.client;

import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainCache;
import com.painfeedback.config.PainConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

public final class PainHud {
    public static final IGuiOverlay OVERLAY = PainHud::render;

    private static void render(ForgeGui gui, GuiGraphics g, float pt, int w, int h) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        float a = PainEffects.flashAlpha(pt);
        if (a > 0F && PainConfig.PAIN_FLASH.get()) g.fill(0, 0, w, h, ((int) (a * 255F) << 24) | 0x7A0A0A);

        if (PainConfig.SHOW_HUD_ICONS.get()) {
            int idx = 0;
            for (Deprivation d : Deprivation.values()) {
                int lvl = PainCache.level(d);
                if (lvl <= 0) continue;
                int x = 4 + idx * 20, y = 4;
                g.fill(x - 1, y - 1, x + 17, y + 17, 0x90000000);
                PainIcons.draw(g, d, x, y, 2, 0xFFC84848);
                PainIcons.slash(g, x, y, 2, 0xFFFFD0D0);
                for (int p = 0; p < lvl; p++) g.fill(x + p * 4, y + 17, x + p * 4 + 3, y + 19, 0xFFE8A030);
                idx++;
            }
        }

        // HUD obfuscation: scrambled glyphs stand in for the hidden indicators.
        if (PainCache.level(Deprivation.HUD_FUZZ) > 0 && !mc.player.isCreative()) {
            Component fuzz = Component.literal("#######").withStyle(ChatFormatting.OBFUSCATED);
            g.drawString(mc.font, fuzz, w / 2 - 91, h - 49, 0x888888, false);
            g.drawString(mc.font, fuzz, w / 2 + 19, h - 49, 0x888888, false);
        }
    }

    private PainHud() {}
}
