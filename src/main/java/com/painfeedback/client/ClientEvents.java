package com.painfeedback.client;

import com.painfeedback.PainFeedbackMod;
import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainCache;
import com.painfeedback.config.PainConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.Input;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Client-only enforcement and rendering of deprivations. */
@Mod.EventBusSubscriber(modid = PainFeedbackMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientEvents {
    private static long lastSealedMsg;

    private static int lvl(Deprivation d) { return PainCache.level(d); }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) PainEffects.tick();
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        PainCache.reset();
        PainEffects.reset();
    }

    // ---------------------------------------------------------------- HUD

    @SubscribeEvent
    public static void overlayPre(RenderGuiOverlayEvent.Pre e) {
        NamedGuiOverlay o = e.getOverlay();
        int fuzz = lvl(Deprivation.HUD_FUZZ);
        boolean cancel = false;
        if (fuzz >= 1 && (o == VanillaGuiOverlay.ARMOR_LEVEL.type() || o == VanillaGuiOverlay.FOOD_LEVEL.type())) cancel = true;
        if (fuzz >= 2 && (o == VanillaGuiOverlay.AIR_LEVEL.type() || o == VanillaGuiOverlay.EXPERIENCE_BAR.type())) cancel = true;
        if (fuzz >= 3 && o == VanillaGuiOverlay.PLAYER_HEALTH.type()) cancel = true;
        if (lvl(Deprivation.INVENTORY) > 0 && o == VanillaGuiOverlay.ITEM_NAME.type()) cancel = true;
        if (lvl(Deprivation.LOST_BEARINGS) >= 1 && o == VanillaGuiOverlay.DEBUG_TEXT.type()) cancel = true;
        if (cancel) e.setCanceled(true);
    }

    /** Item names/tooltips vanish with the inventory (our own non-item tooltips are unaffected). */
    @SubscribeEvent
    public static void tooltip(RenderTooltipEvent.Pre e) {
        if (lvl(Deprivation.INVENTORY) > 0 && !e.getItemStack().isEmpty()) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void hand(RenderHandEvent e) {
        if (lvl(Deprivation.LOST_BEARINGS) < 2) return;
        Item i = e.getItemStack().getItem();
        if (i instanceof MapItem || i == Items.COMPASS || i == Items.CLOCK || i == Items.RECOVERY_COMPASS) e.setCanceled(true);
    }

    // ---------------------------------------------------------------- inventory sealing

    @SubscribeEvent
    public static void screenOpening(ScreenEvent.Opening e) {
        if (lvl(Deprivation.INVENTORY) <= 0) return;
        if (e.getNewScreen() instanceof InventoryScreen || e.getNewScreen() instanceof CreativeModeInventoryScreen) {
            e.setCanceled(true);
            Minecraft mc = Minecraft.getInstance();
            long now = System.currentTimeMillis();
            if (mc.player != null && now - lastSealedMsg > 2000) {
                lastSealedMsg = now;
                mc.player.displayClientMessage(Component.translatable("painfeedback.inventory_sealed"), true);
            }
        }
    }

    // ---------------------------------------------------------------- hearing

    @SubscribeEvent
    public static void sound(PlaySoundEvent e) {
        if (lvl(Deprivation.HEARING) <= 0) return;
        SoundInstance s = e.getSound();
        if (s == null) return;
        SoundSource src = s.getSource();
        if (src != SoundSource.MASTER && src != SoundSource.MUSIC) e.setSound(null);
    }

    // ---------------------------------------------------------------- movement / camera

    @SubscribeEvent
    public static void movement(MovementInputUpdateEvent e) {
        int l = lvl(Deprivation.NUMB_LIMBS);
        Player p = e.getEntity();
        if (l <= 0 || p.isPassenger()) return;
        float cap = l >= 3 ? 0.55F : l == 2 ? 0.70F : 0.79F; // below 0.8 the game cannot start a sprint
        Input in = e.getInput();
        in.forwardImpulse = Mth.clamp(in.forwardImpulse, -cap, cap);
        in.leftImpulse = Mth.clamp(in.leftImpulse, -cap, cap);
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles e) {
        if (!PainConfig.CAMERA_SHAKE.get()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float pt = (float) e.getPartialTick();
        float a = PainEffects.tremor(pt);
        if (a < 0.001F) return;
        float t = mc.player.tickCount + pt;
        e.setRoll(e.getRoll() + (float) Math.sin(t * 0.37) * 1.6F * a);
        e.setPitch(e.getPitch() + (float) Math.sin(t * 0.61 + 1.3) * 0.7F * a);
        e.setYaw(e.getYaw() + (float) Math.sin(t * 0.47 + 0.4) * 0.7F * a);
    }

    // ---------------------------------------------------------------- full-screen filter

    @SubscribeEvent
    public static void guiPost(RenderGuiEvent.Post e) {
        if (Minecraft.getInstance().screen == null) PainEffects.apply(e.getGuiGraphics(), e.getPartialTick());
    }

    @SubscribeEvent
    public static void screenPost(ScreenEvent.Render.Post e) {
        PainEffects.apply(e.getGuiGraphics(), e.getPartialTick());
    }

    /** With the HUD hidden (F1) the GUI event never fires, so filter the world directly. */
    @SubscribeEvent
    public static void levelStage(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_LEVEL && mc.options.hideGui && mc.screen == null) {
            PainEffects.apply(null, e.getPartialTick());
        }
    }

    private ClientEvents() {}
}
