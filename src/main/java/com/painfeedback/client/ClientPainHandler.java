package com.painfeedback.client;

import com.painfeedback.common.PainCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Applies a sync packet on the client. UI-source sounds bypass the hearing mute on purpose. */
public final class ClientPainHandler {
    public static void apply(int[] levels, String[] causes, boolean feedback) {
        int[] old = PainCache.levelsCopy();
        PainCache.set(levels, causes);
        if (!feedback) return;

        boolean lost = false, restored = false;
        for (int i = 0; i < levels.length; i++) {
            if (levels[i] > old[i]) lost = true;
            else if (levels[i] == 0 && old[i] > 0) restored = true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (lost) {
            PainEffects.triggerFlash();
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_HURT, 0.7F, 0.8F));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.WARDEN_HEARTBEAT, 0.8F, 1.0F));
        } else if (restored) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.2F, 1.0F));
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 0.8F, 0.6F));
        }
    }

    private ClientPainHandler() {}
}
