package com.painfeedback.config;

import com.painfeedback.common.Deprivation;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.EnumMap;
import java.util.Map;

public final class PainConfig {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec CLIENT_SPEC;

    // ---- server (synced to clients) ----
    public static final ForgeConfigSpec.BooleanValue CONVERT_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue DISABLED_DEAL_NORMAL_DAMAGE;
    public static final ForgeConfigSpec.BooleanValue DAMAGE_STILL_HURTS;
    public static final ForgeConfigSpec.BooleanValue CLEAR_ON_DRAGON_KILL;
    public static final ForgeConfigSpec.BooleanValue RITUALS_ENABLED;
    public static final ForgeConfigSpec.IntValue MAX_SEVERITY;
    public static final ForgeConfigSpec.IntValue INCIDENT_GAP_TICKS;
    public static final ForgeConfigSpec.IntValue RITUAL_TICKS;
    public static final ForgeConfigSpec.DoubleValue FALL_THRESHOLD;
    public static final ForgeConfigSpec.DoubleValue COST_MULTIPLIER;
    public static final Map<Deprivation, ForgeConfigSpec.BooleanValue> ENABLED = new EnumMap<>(Deprivation.class);

    // ---- client ----
    public static final ForgeConfigSpec.BooleanValue SHOW_HUD_ICONS;
    public static final ForgeConfigSpec.BooleanValue PAIN_FLASH;
    public static final ForgeConfigSpec.BooleanValue CAMERA_SHAKE;
    public static final ForgeConfigSpec.DoubleValue EFFECT_INTENSITY;

    static {
        ForgeConfigSpec.Builder s = new ForgeConfigSpec.Builder();
        s.push("general");
        CONVERT_DAMAGE = s.comment("Master switch. If false, damage works like vanilla (health loss).")
                .define("convertDamage", true);
        DISABLED_DEAL_NORMAL_DAMAGE = s.comment("If a deprivation is disabled below, should its damage source hurt normally (true) or be ignored (false)?")
                .define("disabledDeprivationsDealNormalDamage", true);
        DAMAGE_STILL_HURTS = s.comment("true = damage still removes health and can kill you, AND you lose the matching sense. false = senses replace health loss entirely (you cannot die from normal damage).")
                .define("damageStillHurts", true);
        CLEAR_ON_DRAGON_KILL = s.comment("Killing the Ender Dragon restores every sense of every player in the End. Deprivations are ALWAYS kept through death.")
                .define("clearOnDragonKill", true);
        RITUALS_ENABLED = s.comment("Allow Healing Altar rituals to restore senses. Default false: only killing the Ender Dragon heals.")
                .define("ritualsEnabled", false);
        MAX_SEVERITY = s.comment("Maximum severity level. Each NEW damage incident of the same kind raises severity by one.")
                .defineInRange("maxSeverity", 3, 1, 3);
        INCIDENT_GAP_TICKS = s.comment("Ticks without damage of one kind before the next hit counts as a NEW incident (prevents fire/poison spam).")
                .defineInRange("incidentGapTicks", 60, 21, 1200);
        FALL_THRESHOLD = s.comment("Minimum fall damage (in half-hearts) that causes colour loss. Weaker falls are harmless.")
                .defineInRange("fallDamageThreshold", 3.0D, 0.0D, 40.0D);
        s.pop();
        s.push("rituals");
        RITUAL_TICKS = s.comment("Duration of a healing ritual in ticks (20 = 1 second).")
                .defineInRange("ritualTicks", 200, 20, 12000);
        COST_MULTIPLIER = s.comment("Multiplier on every ritual material count (capped at one stack per material).")
                .defineInRange("costMultiplier", 1.0D, 0.25D, 4.0D);
        s.pop();
        s.push("deprivations");
        for (Deprivation d : Deprivation.values()) {
            ENABLED.put(d, s.comment("Enable the " + d.id + " deprivation.").define("enable_" + d.id, true));
        }
        s.pop();
        SERVER_SPEC = s.build();

        ForgeConfigSpec.Builder c = new ForgeConfigSpec.Builder();
        SHOW_HUD_ICONS = c.comment("Show icons for lost senses in the top-left corner.").define("showHudIcons", true);
        PAIN_FLASH = c.comment("Red flash when a sense is lost.").define("painFlash", true);
        CAMERA_SHAKE = c.comment("Camera sway while Steady Vision is lost.").define("cameraShake", true);
        EFFECT_INTENSITY = c.comment("Scales tunnel vision / distortion effects (accessibility).")
                .defineInRange("effectIntensity", 1.0D, 0.1D, 1.0D);
        CLIENT_SPEC = c.build();
    }

    private PainConfig() {}
}
