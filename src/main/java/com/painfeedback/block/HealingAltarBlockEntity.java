package com.painfeedback.block;

import com.painfeedback.ModRegistry;
import com.painfeedback.common.Deprivation;
import com.painfeedback.common.PainApi;
import com.painfeedback.common.PainCapabilities;
import com.painfeedback.common.Rituals;
import com.painfeedback.config.PainConfig;
import com.painfeedback.network.PainNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.UUID;

public class HealingAltarBlockEntity extends BlockEntity {
    public static final int SLOTS = 6;
    private static final int MAX_PAUSED_TICKS = 1200;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return Rituals.isAnyMaterial(stack); }
    };

    private int ritual = -1;
    private int progress;
    private int paused;
    @Nullable private UUID ritualPlayer;

    /** Synced to the open menu: [0]=ritual ordinal or -1, [1]=progress, [2]=total. */
    public final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> ritual;
                case 1 -> progress;
                case 2 -> PainConfig.RITUAL_TICKS.get();
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 3; }
    };

    public HealingAltarBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.ALTAR_BE.get(), pos, state);
    }

    public ItemStackHandler getItems() { return items; }

    // ------------------------------------------------------------------ ritual

    public boolean tryStartRitual(ServerPlayer p, Deprivation d) {
        if (!PainConfig.RITUALS_ENABLED.get()) { msg(p, "painfeedback.altar.sealed", ChatFormatting.RED); return false; }
        if (ritual >= 0) { msg(p, "painfeedback.altar.busy", ChatFormatting.RED); return false; }
        if (!PainApi.has(p, d)) { msg(p, "painfeedback.altar.intact", ChatFormatting.RED); return false; }
        if (!Rituals.has(items, d)) { msg(p, "painfeedback.altar.missing", ChatFormatting.RED); return false; }
        Rituals.consume(items, d);
        ritual = d.ordinal();
        progress = 0;
        paused = 0;
        ritualPlayer = p.getUUID();
        setChanged();
        if (level instanceof ServerLevel sl) {
            sl.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 0.6F);
            burst(sl, ParticleTypes.SOUL_FIRE_FLAME, 30, 0.5);
        }
        msg(p, "painfeedback.altar.started", ChatFormatting.LIGHT_PURPLE);
        return true;
    }

    private static void msg(ServerPlayer p, String key, ChatFormatting color) {
        p.displayClientMessage(Component.translatable(key).withStyle(color), true);
    }

    private void burst(ServerLevel sl, ParticleOptions type, int count, double spread) {
        sl.sendParticles(type, worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5,
                count, spread, 0.3, spread, 0.02);
    }

    /** Returns the consumed offerings (used when a ritual is abandoned or the altar is broken). */
    public void refundRitual() {
        if (ritual < 0 || level == null || level.isClientSide) return;
        for (Rituals.Req r : Rituals.requirements(Deprivation.values()[ritual])) {
            Block.popResource(level, worldPosition.above(), new ItemStack(r.item(), Rituals.effectiveCount(r)));
        }
        ritual = -1;
        progress = 0;
        ritualPlayer = null;
        setChanged();
    }

    private void complete(ServerLevel sl, ServerPlayer p, Deprivation d) {
        p.getCapability(PainCapabilities.PAIN).ifPresent(c -> c.clear(d));
        PainNetwork.sync(p, true);
        burst(sl, ParticleTypes.TOTEM_OF_UNDYING, 60, 0.6);
        sl.playSound(null, worldPosition, SoundEvents.TOTEM_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
        sl.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 1.0F, 0.8F);
        p.displayClientMessage(Component.translatable(d.restoredKey()).withStyle(ChatFormatting.GREEN), true);
        ritual = -1;
        progress = 0;
        paused = 0;
        ritualPlayer = null;
        setChanged();
    }

    // ------------------------------------------------------------------ ticking

    public static void serverTick(Level level, BlockPos pos, BlockState state, HealingAltarBlockEntity be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (sl.getGameTime() % 10 == 0) be.absorbThrownItems(sl);
        if (be.ritual < 0) return;

        Deprivation d = Deprivation.values()[be.ritual];
        ServerPlayer p = be.ritualPlayer == null ? null : sl.getServer().getPlayerList().getPlayer(be.ritualPlayer);

        if (p != null && !PainApi.has(p, d)) { // healed some other way: cancel and give the offerings back
            be.refundRitual();
            return;
        }
        boolean inRange = p != null && p.level() == sl && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 144.0;
        if (!inRange) {
            if (++be.paused > MAX_PAUSED_TICKS) be.refundRitual();
            return;
        }
        be.paused = 0;
        be.progress++;
        int total = PainConfig.RITUAL_TICKS.get();

        if (be.progress % 4 == 0) {
            be.burst(sl, ParticleTypes.ENCHANT, 4, 0.5);
            sl.sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1.0, p.getZ(), 2, 0.3, 0.5, 0.3, 0.01);
        }
        if (be.progress % 40 == 0) {
            float pitch = 0.6F + 0.8F * be.progress / (float) total;
            sl.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, pitch);
        }
        if (be.progress >= total) be.complete(sl, p, d);
        be.setChanged();
    }

    private void absorbThrownItems(ServerLevel sl) {
        BlockPos p = worldPosition;
        AABB box = new AABB(p.getX(), p.getY() + 0.5, p.getZ(), p.getX() + 1, p.getY() + 2.0, p.getZ() + 1);
        for (ItemEntity ie : sl.getEntitiesOfClass(ItemEntity.class, box)) {
            ItemStack s = ie.getItem();
            if (!Rituals.isAnyMaterial(s)) continue;
            ItemStack rest = ItemHandlerHelper.insertItemStacked(items, s.copy(), false);
            if (rest.getCount() == s.getCount()) continue;
            if (rest.isEmpty()) ie.discard(); else ie.setItem(rest);
            sl.playSound(null, p, SoundEvents.AMETHYST_BLOCK_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            burst(sl, ParticleTypes.ENCHANT, 6, 0.3);
        }
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Items", items.serializeNBT());
        tag.putInt("Ritual", ritual);
        tag.putInt("Progress", progress);
        tag.putInt("Paused", paused);
        if (ritualPlayer != null) tag.putUUID("RitualPlayer", ritualPlayer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items.deserializeNBT(tag.getCompound("Items"));
        ritual = tag.contains("Ritual") ? tag.getInt("Ritual") : -1;
        if (ritual >= Deprivation.values().length) ritual = -1;
        progress = tag.getInt("Progress");
        paused = tag.getInt("Paused");
        ritualPlayer = tag.hasUUID("RitualPlayer") ? tag.getUUID("RitualPlayer") : null;
    }
}
