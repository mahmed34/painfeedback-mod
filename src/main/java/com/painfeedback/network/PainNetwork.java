package com.painfeedback.network;

import com.painfeedback.PainFeedbackMod;
import com.painfeedback.common.PainCapabilities;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PainNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(PainFeedbackMod.MODID, "main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        CHANNEL.registerMessage(0, PainSyncPacket.class, PainSyncPacket::encode, PainSyncPacket::decode, PainSyncPacket::handle);
    }

    /** Pushes the player's full deprivation state. feedback=true plays sounds/flash on the client. */
    public static void sync(ServerPlayer player, boolean feedback) {
        player.getCapability(PainCapabilities.PAIN).ifPresent(c ->
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                        new PainSyncPacket(c.levelsCopy(), c.causesCopy(), feedback)));
    }

    private PainNetwork() {}
}
