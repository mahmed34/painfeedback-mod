package com.painfeedback.common;

import java.util.Arrays;

/** Client-side mirror of the local player state (pure data, safe to load on any side). */
public final class PainCache {
    private static int[] levels = new int[PlayerPain.COUNT];
    private static String[] causes = emptyCauses();

    private static String[] emptyCauses() {
        String[] s = new String[PlayerPain.COUNT];
        Arrays.fill(s, "");
        return s;
    }

    public static int level(Deprivation d) { return levels[d.ordinal()]; }
    public static String cause(Deprivation d) { return causes[d.ordinal()]; }
    public static int[] levelsCopy() { return levels.clone(); }

    public static void set(int[] l, String[] c) {
        levels = l.clone();
        causes = c.clone();
    }

    public static void reset() {
        levels = new int[PlayerPain.COUNT];
        causes = emptyCauses();
    }

    private PainCache() {}
}
