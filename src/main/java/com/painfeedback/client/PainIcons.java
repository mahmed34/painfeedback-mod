package com.painfeedback.client;

import com.painfeedback.common.Deprivation;
import net.minecraft.client.gui.GuiGraphics;

public final class PainIcons {
    /** Draws the 8x8 bitmap of a deprivation at the given pixel scale. */
    public static void draw(GuiGraphics g, Deprivation d, int x, int y, int scale, int argb) {
        String[] rows = d.icon;
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == 'X') g.fill(x + c * scale, y + r * scale, x + (c + 1) * scale, y + (r + 1) * scale, argb);
            }
        }
    }

    /** Diagonal "lost" strike-through. */
    public static void slash(GuiGraphics g, int x, int y, int scale, int argb) {
        for (int i = 0; i < 8; i++) g.fill(x + i * scale, y + (7 - i) * scale, x + (i + 1) * scale, y + (8 - i) * scale, argb);
    }

    private PainIcons() {}
}
