package com.painfeedback.common;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.common.util.INBTSerializable;

import java.util.Arrays;

/** Per-player deprivation state. Level 0 = intact, 1..max = lost with that severity. */
public class PlayerPain implements INBTSerializable<CompoundTag> {
    public static final int COUNT = Deprivation.values().length;

    private final int[] levels = new int[COUNT];
    private final String[] causes = new String[COUNT];
    private final long[] lastHit = new long[COUNT]; // transient

    public PlayerPain() {
        Arrays.fill(causes, "");
        Arrays.fill(lastHit, -1_000_000L);
    }

    public int level(Deprivation d) { return levels[d.ordinal()]; }
    public String cause(Deprivation d) { return causes[d.ordinal()]; }

    /**
     * Records a damage hit. Returns true only when the state changed (newly lost, or escalated by a NEW incident).
     * Continuous damage (fire, poison) keeps refreshing lastHit and therefore stays one incident.
     */
    public boolean hit(Deprivation d, long now, int gap, int max, String cause) {
        int i = d.ordinal();
        boolean newIncident = now - lastHit[i] > gap;
        lastHit[i] = now;
        if (levels[i] == 0) {
            levels[i] = 1;
            causes[i] = cause;
            return true;
        }
        if (newIncident && levels[i] < max) {
            levels[i]++;
            causes[i] = cause;
            return true;
        }
        return false;
    }

    public void clear(Deprivation d) {
        levels[d.ordinal()] = 0;
        causes[d.ordinal()] = "";
    }

    public void clearAll() {
        for (Deprivation d : Deprivation.values()) clear(d);
    }

    public int[] levelsCopy() { return levels.clone(); }
    public String[] causesCopy() { return causes.clone(); }

    public void copyFrom(PlayerPain o) {
        System.arraycopy(o.levels, 0, levels, 0, COUNT);
        System.arraycopy(o.causes, 0, causes, 0, COUNT);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Levels", levels);
        ListTag list = new ListTag();
        for (String s : causes) list.add(StringTag.valueOf(s));
        tag.put("Causes", list);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        int[] l = tag.getIntArray("Levels");
        for (int i = 0; i < COUNT; i++) levels[i] = i < l.length ? Math.max(0, l[i]) : 0;
        ListTag list = tag.getList("Causes", Tag.TAG_STRING);
        for (int i = 0; i < COUNT; i++) causes[i] = i < list.size() ? list.getString(i) : "";
    }
}
