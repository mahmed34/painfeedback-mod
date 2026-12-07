package com.painfeedback.common;

import com.painfeedback.config.PainConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.IItemHandler;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Rituals {
    public record Req(Item item, int count) {}

    private static final Map<Deprivation, List<Req>> RECIPES = new EnumMap<>(Deprivation.class);
    private static final Set<Item> ALL_ITEMS = new HashSet<>();

    static {
        put(Deprivation.HEARING, r(Items.SPIDER_EYE, 4), r(Items.STRING, 8), r(Items.FERMENTED_SPIDER_EYE, 1));
        put(Deprivation.COLOR, r(Items.AMETHYST_SHARD, 6), r(Items.GLOWSTONE_DUST, 8), r(Items.QUARTZ, 4));
        put(Deprivation.INVENTORY, r(Items.BLAZE_ROD, 2), r(Items.MAGMA_CREAM, 2), r(Items.NETHERITE_SCRAP, 1));
        put(Deprivation.TUNNEL_VISION, r(Items.GOLDEN_CARROT, 6), r(Items.ENDER_PEARL, 2), r(Items.GUNPOWDER, 4));
        put(Deprivation.HUD_FUZZ, r(Items.FEATHER, 8), r(Items.FLINT, 8), r(Items.LAPIS_LAZULI, 6));
        put(Deprivation.NUMB_LIMBS, r(Items.SLIME_BALL, 6), r(Items.SUGAR, 8), r(Items.REDSTONE, 8));
        put(Deprivation.LOST_BEARINGS, r(Items.COMPASS, 1), r(Items.PRISMARINE_SHARD, 6), r(Items.INK_SAC, 4));
        put(Deprivation.TREMORS, r(Items.COPPER_INGOT, 4), r(Items.NETHER_WART, 8), r(Items.AMETHYST_SHARD, 2));
    }

    private static Req r(Item i, int c) { return new Req(i, c); }

    private static void put(Deprivation d, Req... reqs) {
        RECIPES.put(d, List.of(reqs));
        for (Req q : reqs) ALL_ITEMS.add(q.item());
    }

    public static List<Req> requirements(Deprivation d) { return RECIPES.get(d); }

    public static int effectiveCount(Req r) {
        int c = (int) Math.ceil(r.count() * PainConfig.COST_MULTIPLIER.get());
        return Mth.clamp(c, 1, r.item().getMaxStackSize());
    }

    public static boolean isAnyMaterial(ItemStack s) { return !s.isEmpty() && ALL_ITEMS.contains(s.getItem()); }

    public static int count(IItemHandler h, Item item) {
        int n = 0;
        for (int i = 0; i < h.getSlots(); i++) {
            ItemStack s = h.getStackInSlot(i);
            if (s.is(item)) n += s.getCount();
        }
        return n;
    }

    public static boolean has(IItemHandler h, Deprivation d) {
        for (Req r : requirements(d)) if (count(h, r.item()) < effectiveCount(r)) return false;
        return true;
    }

    public static void consume(IItemHandler h, Deprivation d) {
        for (Req r : requirements(d)) {
            int remaining = effectiveCount(r);
            for (int i = 0; i < h.getSlots() && remaining > 0; i++) {
                if (h.getStackInSlot(i).is(r.item())) remaining -= h.extractItem(i, remaining, false).getCount();
            }
        }
    }

    private Rituals() {}
}
