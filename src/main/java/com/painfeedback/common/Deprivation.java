package com.painfeedback.common;

/** Every sense/capability that can be lost. Icons are 8x8 pixel bitmaps drawn procedurally by the client. */
public enum Deprivation {
    HEARING("hearing", new String[] {
        "..XXXX..", ".X....X.", "X..XX..X", "X.X..X.X", "X.X..X.X", "X..XX.X.", ".X...X..", "..XXX..." }),
    COLOR("color", new String[] {
        "...XX...", "...XX...", "..XXXX..", ".XXXXXX.", ".XXXXXX.", ".XXXXXX.", "..XXXX..", "...XX..." }),
    INVENTORY("inventory", new String[] {
        "..XXXX..", ".XX..XX.", "XXXXXXXX", "X......X", "X..XX..X", "X..XX..X", "X......X", "XXXXXXXX" }),
    TUNNEL_VISION("tunnel_vision", new String[] {
        "..XXXX..", ".X....X.", "X..XX..X", "X.XXXX.X", "X.XXXX.X", "X..XX..X", ".X....X.", "..XXXX.." }),
    HUD_FUZZ("hud_fuzz", new String[] {
        "XXXX.XX.", "........", "XX.XXXX.", "........", "XXXXX.XX", "........", "X.XX.XXX", "........" }),
    NUMB_LIMBS("numb_limbs", new String[] {
        "..XX....", "..XX....", "..XX....", "..XX....", "..XXXX..", "..XXXXX.", ".XXXXXXX", ".XXXXXXX" }),
    LOST_BEARINGS("lost_bearings", new String[] {
        "...XX...", "..X..X..", ".X.XX.X.", "X..XX..X", "X..XX..X", ".X.XX.X.", "..X..X..", "...XX..." }),
    TREMORS("tremors", new String[] {
        ".XX.....", "..XX....", "...XX...", "..XX....", ".XX.....", "..XX....", "...XX...", "..XX...." });

    public final String id;
    public final String[] icon;

    Deprivation(String id, String[] icon) {
        this.id = id;
        this.icon = icon;
    }

    public String nameKey() { return "painfeedback.deprivation." + id; }
    public String descKey() { return "painfeedback.deprivation." + id + ".desc"; }
    public String causeKey() { return "painfeedback.cause." + id; }
    public String lostKey() { return "painfeedback.lost." + id; }
    public String restoredKey() { return "painfeedback.restored." + id; }
}
