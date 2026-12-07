package com.painfeedback.client;

import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainApi;
import com.painfeedback.common.PainCache;
import com.painfeedback.common.Rituals;
import com.painfeedback.config.PainConfig;
import com.painfeedback.menu.AltarMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class AltarScreen extends AbstractContainerScreen<AltarMenu> {
    private static final int LIST_X = 6, LIST_Y = 22, ROW_W = 160, ROW_H = 18;
    private static final int RX = 176; // right panel x
    private int selected;
    private Button begin;

    public AltarScreen(AltarMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = AltarMenu.IMG_W;
        this.imageHeight = AltarMenu.IMG_H;
    }

    @Override
    protected void init() {
        super.init();
        begin = addRenderableWidget(Button.builder(Component.translatable("painfeedback.gui.begin_ritual"), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, selected);
            }
        }).bounds(leftPos + RX, topPos + 114, 162, 20).build());
    }

    private Deprivation sel() { return Deprivation.values()[selected]; }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (begin == null || minecraft == null || minecraft.player == null) return;
        Deprivation d = sel();
        begin.active = PainApi.has(minecraft.player, d) && menu.getRitual() < 0 && Rituals.has(menu.getHandler(), d);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0) {
            for (int i = 0; i < Deprivation.values().length; i++) {
                int rx = leftPos + LIST_X, ry = topPos + LIST_Y + i * ROW_H;
                if (mx >= rx && mx < rx + ROW_W && my >= ry && my < ry + ROW_H) {
                    selected = i;
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g);
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) { /* everything is drawn in renderBg */ }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xF0100812);
        g.renderOutline(x, y, imageWidth, imageHeight, 0xFF6A3A8C);
        g.fill(x + 4, y + 4, x + 168, y + 20, 0xFF1A0F24);
        g.drawString(font, Component.translatable("painfeedback.gui.title").withStyle(ChatFormatting.LIGHT_PURPLE), x + 10, y + 8, 0xFFFFFF, false);

        // ---- left: list of all senses (lost / intact + severity)
        int max = PainConfig.MAX_SEVERITY.get();
        for (int i = 0; i < Deprivation.values().length; i++) {
            Deprivation d = Deprivation.values()[i];
            int lvl = PainCache.level(d);
            int rx = x + LIST_X, ry = y + LIST_Y + i * ROW_H;
            boolean hover = mx >= rx && mx < rx + ROW_W && my >= ry && my < ry + ROW_H;
            g.fill(rx, ry, rx + ROW_W, ry + ROW_H - 1, i == selected ? 0xFF3A1F52 : hover ? 0xFF2A1840 : 0xFF1B1024);
            PainIcons.draw(g, d, rx + 3, ry + 1, 2, lvl > 0 ? 0xFFE04848 : 0xFF58C878);
            if (lvl > 0) PainIcons.slash(g, rx + 3, ry + 1, 2, 0xAAFFFFFF);
            g.drawString(font, Component.translatable(d.nameKey()), rx + 24, ry + 5, 0xFFFFFF, false);
            String st = lvl > 0 ? "LOST " + lvl + "/" + max : "OK";
            g.drawString(font, st, rx + ROW_W - 4 - font.width(st), ry + 5, lvl > 0 ? 0xFFE05050 : 0xFF58C878, false);
        }

        g.drawString(font, Component.translatable("painfeedback.gui.offering"), x + 10, y + 174, 0xFFB080D0, false);

        // ---- right: selected sense details
        Deprivation d = sel();
        int lvl = PainCache.level(d);
        g.drawCenteredString(font, Component.translatable(d.nameKey()).withStyle(lvl > 0 ? ChatFormatting.RED : ChatFormatting.GREEN),
                x + RX + 81, y + 8, 0xFFFFFF);
        String status;
        if (lvl > 0) {
            String detail = PainCache.cause(d).isEmpty() ? "" : " (" + PainCache.cause(d) + ")";
            status = Component.translatable("painfeedback.gui.lost", lvl, max).getString() + "  "
                    + Component.translatable("painfeedback.gui.cause", Component.translatable(d.causeKey()), detail).getString();
        } else {
            status = Component.translatable("painfeedback.gui.intact").getString();
        }
        g.drawString(font, font.plainSubstrByWidth(status, 162), x + RX, y + 20, lvl > 0 ? 0xFFE08080 : 0xFF80D090, false);

        int ry = y + 34;
        for (Rituals.Req r : Rituals.requirements(d)) {
            int need = Rituals.effectiveCount(r);
            int have = Rituals.count(menu.getHandler(), r.item());
            ItemStack icon = new ItemStack(r.item());
            g.fill(x + RX - 1, ry - 1, x + RX + 17, ry + 17, 0xFF2A1A38);
            g.renderItem(icon, x + RX, ry);
            MutableComponent line = Component.literal(have + "/" + need + " ")
                    .withStyle(have >= need ? ChatFormatting.GREEN : ChatFormatting.RED)
                    .append(r.item().getDescription().copy().withStyle(ChatFormatting.WHITE));
            g.drawString(font, line, x + RX + 22, ry + 4, 0xFFFFFF, false);
            ry += 18;
        }
        g.drawString(font, font.plainSubstrByWidth(Component.translatable(d.descKey()).getString(), 162), x + RX, y + 90, 0xFF9088A0, false);

        // ---- ritual progress
        int bx = x + RX, by = y + 100;
        g.fill(bx, by, bx + 162, by + 10, 0xFF000000);
        int ritual = menu.getRitual();
        if (ritual >= 0) {
            int w = (int) (160f * menu.getProgress() / menu.getTotal());
            g.fill(bx + 1, by + 1, bx + 1 + w, by + 9, 0xFF8A4FD0);
            int pct = 100 * menu.getProgress() / menu.getTotal();
            g.drawCenteredString(font, Component.translatable("painfeedback.gui.ritual_active",
                    Component.translatable(Deprivation.values()[ritual].nameKey()), pct), bx + 81, by + 1, 0xFFFFFF);
        }
        g.drawString(font, font.plainSubstrByWidth(Component.translatable("painfeedback.gui.hint").getString(), 162),
                x + RX, y + 137, 0xFF807090, false);

        // ---- slot backgrounds (only active slots) + sealed overlay
        for (Slot s : menu.slots) {
            if (s.isActive()) g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF2A1A38);
        }
        if (minecraft != null && minecraft.player != null && PainApi.has(minecraft.player, Deprivation.INVENTORY)) {
            g.fill(x + RX - 2, y + AltarMenu.INV_Y - 2, x + RX + 164, y + imageHeight - 4, 0xA0000000);
            g.drawCenteredString(font, Component.translatable("painfeedback.gui.sealed").withStyle(ChatFormatting.RED),
                    x + RX + 81, y + AltarMenu.INV_Y + 34, 0xFFFFFF);
        }
    }
}
