package com.painfeedback.common;

import net.minecraft.world.entity.player.Player;

public final class PainApi {
    /** Severity level of a deprivation (0 = intact). Works on both logical sides (client reads the synced cache). */
    public static int level(Player player, Deprivation d) {
        if (player.level().isClientSide) return PainCache.level(d);
        return player.getCapability(PainCapabilities.PAIN).map(c -> c.level(d)).orElse(0);
    }

    public static boolean has(Player player, Deprivation d) { return level(player, d) > 0; }

    private PainApi() {}
}
