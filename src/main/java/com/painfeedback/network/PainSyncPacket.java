package com.painfeedback.network;

import com.painfeedback.client.ClientPainHandler;
import com.painfeedback.common.PlayerPain;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PainSyncPacket(int[] levels, String[] causes, boolean feedback) {
    public static void encode(PainSyncPacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.feedback);
        for (int i = 0; i < PlayerPain.COUNT; i++) {
            buf.writeByte(p.levels[i]);
            buf.writeUtf(p.causes[i], 64);
        }
    }

    public static PainSyncPacket decode(FriendlyByteBuf buf) {
        boolean fb = buf.readBoolean();
        int[] l = new int[PlayerPain.COUNT];
        String[] c = new String[PlayerPain.COUNT];
        for (int i = 0; i < PlayerPain.COUNT; i++) {
            l[i] = buf.readByte();
            c[i] = buf.readUtf(64);
        }
        return new PainSyncPacket(l, c, fb);
    }

    public static void handle(PainSyncPacket p, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPainHandler.apply(p.levels(), p.causes(), p.feedback())));
        ctx.get().setPacketHandled(true);
    }
}
