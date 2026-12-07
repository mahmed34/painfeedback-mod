package com.painfeedback.common;

import com.painfeedback.block.HealingAltarBlockEntity;
import com.painfeedback.PainFeedbackMod;
import com.painfeedback.config.PainConfig;
import com.painfeedback.network.PainNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.ContainerEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** All server-authoritative gameplay logic. */
@Mod.EventBusSubscriber(modid = PainFeedbackMod.MODID)
public final class PainEvents {
    /** Safety net: state captured at the moment of death, restored on respawn. */
    private static final Map<UUID, PlayerPain> DEATH_SNAPSHOTS = new HashMap<>();

    @SubscribeEvent
    public static void playerDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        p.getCapability(PainCapabilities.PAIN).ifPresent(c -> {
            PlayerPain snap = new PlayerPain();
            snap.copyFrom(c);
            DEATH_SNAPSHOTS.put(p.getUUID(), snap);
        });
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            PainCapabilities.Provider provider = new PainCapabilities.Provider();
            event.addCapability(new ResourceLocation(PainFeedbackMod.MODID, "pain"), provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone event) {
        // Deprivations always survive death (and the End return trip).
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(PainCapabilities.PAIN).ifPresent(old ->
                event.getEntity().getCapability(PainCapabilities.PAIN).ifPresent(neu -> neu.copyFrom(old)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) PainNetwork.sync(sp, false);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        PlayerPain snap = DEATH_SNAPSHOTS.remove(sp.getUUID());
        sp.getCapability(PainCapabilities.PAIN).ifPresent(c -> {
            if (snap != null) c.copyFrom(snap); // death never removes afflictions
            boolean any = false;
            for (Deprivation d : Deprivation.values()) any |= c.level(d) > 0;
            if (any) sp.displayClientMessage(Component.translatable("painfeedback.death_kept").withStyle(ChatFormatting.DARK_RED), true);
        });
        PainNetwork.sync(sp, false);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) PainNetwork.sync(sp, false);
    }

    /** Frees every player in the dragon's dimension. Safe to call twice (only players still afflicted are touched). */
    private static void freeAll(net.minecraft.server.level.ServerLevel sl) {
        if (!PainConfig.CLEAR_ON_DRAGON_KILL.get()) return;
        DEATH_SNAPSHOTS.clear();
        for (ServerPlayer p : sl.players()) {
            PlayerPain pain = p.getCapability(PainCapabilities.PAIN).orElse(null);
            if (pain == null) continue;
            boolean any = false;
            for (Deprivation d : Deprivation.values()) any |= pain.level(d) > 0;
            if (!any) continue;
            pain.clearAll();
            PainNetwork.sync(p, true);
            p.displayClientMessage(Component.translatable("painfeedback.dragon_freed").withStyle(ChatFormatting.GREEN), true);
        }
    }

    /** Normal kill: fires as soon as the dragon's health hits zero. */
    @SubscribeEvent
    public static void dragonDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon && dragon.level() instanceof net.minecraft.server.level.ServerLevel sl) {
            freeAll(sl);
        }
    }

    /** Covers /kill and any removal that never raises a death event: the dragon leaves the world as KILLED. */
    @SubscribeEvent
    public static void dragonRemoved(net.minecraftforge.event.entity.EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon
                && dragon.getRemovalReason() == Entity.RemovalReason.KILLED
                && event.getLevel() instanceof net.minecraft.server.level.ServerLevel sl) {
            freeAll(sl);
        }
    }

    // ------------------------------------------------------------------ damage conversion

    /** Maps a damage source to the deprivation it causes; null means a harmless bump (ignored). */
    private static Deprivation classify(DamageSource s, float amount) {
        if (s.getEntity() instanceof Spider || s.getDirectEntity() instanceof Spider) return Deprivation.HEARING;
        if (s.is(DamageTypeTags.IS_FALL)) return amount >= PainConfig.FALL_THRESHOLD.get() ? Deprivation.COLOR : null;
        if (s.is(DamageTypeTags.IS_FIRE)) return Deprivation.INVENTORY;
        if (s.is(DamageTypeTags.IS_EXPLOSION)) return Deprivation.TUNNEL_VISION;
        if (s.is(DamageTypeTags.IS_PROJECTILE)) return Deprivation.HUD_FUZZ;
        if (s.is(DamageTypeTags.IS_DROWNING)) return Deprivation.LOST_BEARINGS;
        if (s.is(DamageTypeTags.IS_FREEZING)) return Deprivation.NUMB_LIMBS;
        if (s.getEntity() instanceof LivingEntity && s.getDirectEntity() == s.getEntity()) return Deprivation.NUMB_LIMBS;
        return Deprivation.TREMORS; // magic, wither, poison, lightning, cactus, anvil, suffocation...
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!PainConfig.CONVERT_DAMAGE.get()) return;
        if (player.isCreative() || player.isSpectator() || player.getAbilities().invulnerable) return;
        DamageSource src = event.getSource();
        // /kill, the void and starvation stay lethal so the game cannot be exploited into immortality.
        if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(DamageTypes.STARVE)) return;

        Deprivation d = classify(src, event.getAmount());
        if (d == null) { if (!PainConfig.DAMAGE_STILL_HURTS.get()) event.setCanceled(true); return; }
        if (!PainConfig.ENABLED.get(d).get()) {
            if (!PainConfig.DISABLED_DEAL_NORMAL_DAMAGE.get()) event.setCanceled(true);
            return;
        }
        PlayerPain pain = player.getCapability(PainCapabilities.PAIN).orElse(null);
        if (pain == null) return;

        Entity attacker = src.getEntity();
        String cause = attacker != null ? attacker.getName().getString() : "";
        if (cause.length() > 48) cause = cause.substring(0, 48);

        if (!PainConfig.DAMAGE_STILL_HURTS.get()) event.setCanceled(true); // optional: senses replace health loss
        boolean changed = pain.hit(d, player.level().getGameTime(), PainConfig.INCIDENT_GAP_TICKS.get(),
                PainConfig.MAX_SEVERITY.get(), cause);
        if (changed) {
            PainNetwork.sync(player, true);
            player.displayClientMessage(Component.translatable(d.lostKey()).withStyle(ChatFormatting.RED), true);
        }
    }

    // ------------------------------------------------------------------ storage lock (fire damage)

    @SubscribeEvent
    public static void rightClickBlock(PlayerInteractEvent.RightClickBlock e) {
        Player p = e.getEntity();
        if (!PainApi.has(p, Deprivation.INVENTORY)) return;
        Level level = e.getLevel();
        BlockPos pos = e.getPos();
        BlockState state = level.getBlockState(pos);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof HealingAltarBlockEntity) return; // the altar must always stay usable
        boolean storage = state.getBlock() instanceof EnderChestBlock
                || (be != null && (be instanceof Container || be.getCapability(ForgeCapabilities.ITEM_HANDLER).isPresent()));
        if (storage) {
            e.setUseBlock(Event.Result.DENY);
            if (!level.isClientSide && e.getHand() == InteractionHand.MAIN_HAND) {
                p.displayClientMessage(Component.translatable("painfeedback.storage_sealed").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    @SubscribeEvent
    public static void entityInteract(PlayerInteractEvent.EntityInteract e) {
        if (!PainApi.has(e.getEntity(), Deprivation.INVENTORY)) return;
        if (e.getTarget() instanceof ContainerEntity) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.FAIL);
            if (!e.getLevel().isClientSide && e.getHand() == InteractionHand.MAIN_HAND) {
                e.getEntity().displayClientMessage(Component.translatable("painfeedback.storage_sealed").withStyle(ChatFormatting.RED), true);
            }
        }
    }

    private PainEvents() {}
}
