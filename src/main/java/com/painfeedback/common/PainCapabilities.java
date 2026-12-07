package com.painfeedback.common;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

public final class PainCapabilities {
    public static final Capability<PlayerPain> PAIN = CapabilityManager.get(new CapabilityToken<>() {});

    public static class Provider implements ICapabilitySerializable<CompoundTag> {
        private final PlayerPain pain = new PlayerPain();
        private final LazyOptional<PlayerPain> optional = LazyOptional.of(() -> pain);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return PAIN.orEmpty(cap, optional);
        }

        @Override public CompoundTag serializeNBT() { return pain.serializeNBT(); }
        @Override public void deserializeNBT(CompoundTag nbt) { pain.deserializeNBT(nbt); }
        public void invalidate() { optional.invalidate(); }
    }

    private PainCapabilities() {}
}
