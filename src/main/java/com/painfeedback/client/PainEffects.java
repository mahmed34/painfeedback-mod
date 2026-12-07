package com.painfeedback.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.painfeedback.PainFeedbackMod;
import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainCache;
import com.painfeedback.common.PlayerPain;
import com.painfeedback.config.PainConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.lang.reflect.Field;
import java.util.List;

/** Smoothly animated presence of every deprivation + the full-screen post shader (grayscale / tunnel / warp). */
public final class PainEffects {
    private static final int N = PlayerPain.COUNT;
    private static final float[] prev = new float[N];
    private static final float[] cur = new float[N];
    private static int flash;

    private static PostChain chain;
    private static List<PostPass> passes;
    private static boolean failed;
    private static int lastW = -1, lastH = -1;

    /** Called every client tick: eases each value toward the synced severity (fade in on loss, fade out on restore). */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { reset(); return; }
        for (Deprivation d : Deprivation.values()) {
            int i = d.ordinal();
            prev[i] = cur[i];
            cur[i] += Mth.clamp(PainCache.level(d) - cur[i], -0.08F, 0.08F);
        }
        if (flash > 0) flash--;
    }

    public static void reset() {
        for (int i = 0; i < N; i++) { prev[i] = 0; cur[i] = 0; }
        flash = 0;
    }

    public static void triggerFlash() { flash = 15; }

    public static float flashAlpha(float pt) { return flash <= 0 ? 0F : Mth.clamp((flash - pt) / 15F, 0F, 1F) * 0.35F; }

    public static float amount(Deprivation d, float pt) { return Mth.lerp(pt, prev[d.ordinal()], cur[d.ordinal()]); }

    /** Severity (0..3) -> effect strength (0..1): level 1 is already clearly visible, level 3 is severe. */
    private static float curve(float a) { return a <= 1F ? 0.45F * a : Math.min(1F, 0.45F + 0.275F * (a - 1F)); }

    private static float intensity() { return PainConfig.EFFECT_INTENSITY.get().floatValue(); }

    public static float tremor(float pt) { return curve(amount(Deprivation.TREMORS, pt)) * intensity(); }

    private static float saturation(float pt) { return 1F - Mth.clamp(amount(Deprivation.COLOR, pt), 0F, 1F); }
    private static float vignette(float pt) { return curve(amount(Deprivation.TUNNEL_VISION, pt)) * intensity(); }
    private static float wobble(float pt) { return tremor(pt) * 0.8F; }

    public static void closeChain() {
        if (chain != null) chain.close();
        chain = null;
        passes = null;
        lastW = lastH = -1;
        failed = false;
    }

    /** PostChain keeps its passes in a private list; find it by type so this works with any mappings. */
    @SuppressWarnings("unchecked")
    private static void bindPasses() throws ReflectiveOperationException {
        for (Field f : PostChain.class.getDeclaredFields()) {
            if (!List.class.isAssignableFrom(f.getType())) continue;
            f.setAccessible(true);
            List<?> l = (List<?>) f.get(chain);
            if (l != null && !l.isEmpty() && l.get(0) instanceof PostPass) {
                passes = (List<PostPass>) l;
                return;
            }
        }
        throw new IllegalStateException("PostChain pass list not found");
    }

    private static void setUniform(String name, float value) {
        for (PostPass pass : passes) pass.getEffect().safeGetUniform(name).set(value);
    }

    /** Runs the filter over everything drawn so far in this frame (world, plus HUD/screen when g != null). */
    public static void apply(GuiGraphics g, float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (failed || mc.level == null || mc.player == null) return;
        float sat = saturation(pt), vig = vignette(pt), wob = wobble(pt);
        if (sat > 0.999F && vig < 0.001F && wob < 0.001F) return;
        try {
            if (g != null) g.flush();
            if (chain == null) {
                chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(),
                        new ResourceLocation(PainFeedbackMod.MODID, "shaders/post/pain_filter.json"));
                lastW = lastH = -1;
                bindPasses();
            }
            int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
            if (w != lastW || h != lastH) { chain.resize(w, h); lastW = w; lastH = h; }
            setUniform("Saturation", sat);
            setUniform("Vignette", vig);
            setUniform("Wobble", wob);
            setUniform("PainTime", (mc.level.getGameTime() + pt) / 20F);

            RenderSystem.disableBlend();
            RenderSystem.disableDepthTest();
            RenderSystem.resetTextureMatrix();
            chain.process(pt);
            mc.getMainRenderTarget().bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
        } catch (Exception ex) {
            failed = true;
            PainFeedbackMod.LOGGER.error("Pain Feedback post shader failed; visual filters disabled until resources reload.", ex);
            closeChain();
            failed = true;
        }
    }

    private PainEffects() {}
}
