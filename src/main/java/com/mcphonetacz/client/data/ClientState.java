package com.mcphonetacz.client.data;

import java.util.List;

/**
 * Server answers that the phone page draws: the armory scan and the stat sheet.
 *
 * <p>Plain strings and ints only — the page has no business parsing TaCZ data.
 */
public final class ClientState {

    private static List<String> armory = List.of();
    private static boolean armoryPending;
    private static long armoryStamp;

    private static int shots;
    private static int hits;
    private static int headshots;
    private static int kills;
    private static int damage;
    private static List<String> statGuns = List.of();
    private static boolean statsPending;
    private static long statsStamp;

    private ClientState() {
    }

    public static List<String> armory() {
        return armory;
    }

    public static void setArmory(List<String> lines) {
        armory = lines == null ? List.of() : lines;
        armoryPending = false;
        armoryStamp = System.currentTimeMillis();
    }

    public static void requestArmory() {
        armoryPending = true;
    }

    public static boolean armoryPending() {
        return armoryPending;
    }

    public static long armoryStamp() {
        return armoryStamp;
    }

    public static int shots() {
        return shots;
    }

    public static int hits() {
        return hits;
    }

    public static int headshots() {
        return headshots;
    }

    public static int kills() {
        return kills;
    }

    public static int damage() {
        return damage;
    }

    public static List<String> statGuns() {
        return statGuns;
    }

    public static void setStats(int shotsIn, int hitsIn, int headshotsIn, int killsIn, int damageIn,
                                List<String> guns) {
        shots = shotsIn;
        hits = hitsIn;
        headshots = headshotsIn;
        kills = killsIn;
        damage = damageIn;
        statGuns = guns == null ? List.of() : guns;
        statsPending = false;
        statsStamp = System.currentTimeMillis();
    }

    public static void requestStats() {
        statsPending = true;
    }

    public static boolean statsPending() {
        return statsPending;
    }

    public static long statsStamp() {
        return statsStamp;
    }

    /** Cleared on disconnect so the next server's numbers never show the old ones. */
    public static void reset() {
        armory = List.of();
        statGuns = List.of();
        shots = hits = headshots = kills = damage = 0;
        armoryPending = false;
        statsPending = false;
        armoryStamp = 0L;
        statsStamp = 0L;
    }
}
