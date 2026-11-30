package ru.znanie.next;

import android.content.Context;
import android.content.SharedPreferences;

/** Offline production and wallet rules for the Bot-Farmer mini-game. */
final class BotFarmerEconomy {
    static final long HOUR_MS = 60L * 60L * 1000L;
    static final int MINE = 0, FARM = 1, LAB = 2;
    static final int MAX_CAP_HOURS = 24;
    private static final String PREFS = "znayka_profile";
    private static final String LAST = "bot_farmer_last_collect";
    private static final String MASK = "bot_farmer_active_mask";
    private static final String SLOTS = "bot_farmer_slots";
    private static final String SPEED = "bot_farmer_speed";
    private static final String CAP = "bot_farmer_cap_hours";

    static final class State {
        final long elapsedMs, capMs, remainingMs;
        final int activeMask, slots, speedLevel, capHours;
        final int coins, xp, badges;
        State(long elapsed, long cap, int mask, int slots, int speed, int capHours,
              int coins, int xp, int badges) {
            this.elapsedMs = elapsed; this.capMs = cap;
            this.remainingMs = Math.max(0L, cap - elapsed);
            this.activeMask = mask; this.slots = slots; this.speedLevel = speed;
            this.capHours = capHours; this.coins = coins; this.xp = xp; this.badges = badges;
        }
        boolean active(int node) { return (activeMask & (1 << node)) != 0; }
    }

    private BotFarmerEconomy() {}

    static State calculate(long elapsedMs, int capHours, int speedLevel, int activeMask, int slots) {
        int safeCap = Math.max(1, Math.min(MAX_CAP_HOURS, capHours));
        int safeSpeed = Math.max(0, Math.min(5, speedLevel));
        int safeSlots = Math.max(1, Math.min(3, slots));
        int safeMask = activeMask & 7;
        long capMs = safeCap * HOUR_MS;
        long elapsed = Math.max(0L, Math.min(elapsedMs, capMs));
        double hours = elapsed / (double) HOUR_MS;
        double multiplier = 1.0 + safeSpeed * 0.20;
        int coins = (safeMask & 1) != 0 ? (int)Math.floor(hours * 12.0 * multiplier) : 0;
        int xp = (safeMask & 2) != 0 ? (int)Math.floor(hours * 20.0 * multiplier) : 0;
        int badges = (safeMask & 4) != 0 ? (int)Math.floor(hours * 1.0 * multiplier) : 0;
        return new State(elapsed, capMs, safeMask, safeSlots, safeSpeed, safeCap, coins, xp, badges);
    }

    static State state(Context context, long now) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        long last = p.getLong(LAST, 0L);
        if (last <= 0L) {
            last = now;
            p.edit().putLong(LAST, now).putInt(MASK, 1).putInt(SLOTS, 1).putInt(CAP, 8).apply();
        }
        return calculate(now - last, p.getInt(CAP, 8), p.getInt(SPEED, 0),
                p.getInt(MASK, 1), p.getInt(SLOTS, 1));
    }

    static State collect(Context context, long now) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        State s = state(context, now);
        if (s.coins > 0 || s.xp > 0 || s.badges > 0) {
            p.edit()
                .putInt("points", p.getInt("points", 0) + s.coins)
                .putInt("experience", p.getInt("experience", 0) + s.xp)
                .putInt("bot_farmer_badges", p.getInt("bot_farmer_badges", 0) + s.badges)
                .putLong(LAST, now)
                .apply();
        } else {
            p.edit().putLong(LAST, now).apply();
        }
        return s;
    }

    static boolean toggleNode(Context context, int node) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        int mask = p.getInt(MASK, 1);
        boolean wasActive = (mask & (1 << node)) != 0;
        if (wasActive) {
            if (Integer.bitCount(mask) <= 1) return false;
            p.edit().putInt(MASK, mask & ~(1 << node)).apply();
            return true;
        }
        if (Integer.bitCount(mask) >= p.getInt(SLOTS, 1)) {
            // With a full roster, reassign the oldest active slot to the tapped location.
            mask &= ~Integer.lowestOneBit(mask);
        }
        p.edit().putInt(MASK, mask | (1 << node)).apply();
        return true;
    }

    static int speedUpgradeCost(int level) { return 150 + Math.max(0, level) * 150; }
    static int capUpgradeCost(int capHours) { return 250 + Math.max(0, capHours - 8) * 100; }
    static int slotUpgradeCost(int slots) { return slots == 1 ? 500 : 1500; }

    static boolean buySpeed(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        collect(context, System.currentTimeMillis());
        int level = p.getInt(SPEED, 0), balance = p.getInt("points", 0);
        int cost = speedUpgradeCost(level);
        if (level >= 5 || balance < cost) return false;
        p.edit().putInt("points", balance - cost).putInt(SPEED, level + 1).apply();
        return true;
    }

    static boolean buyCap(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        collect(context, System.currentTimeMillis());
        int cap = p.getInt(CAP, 8), balance = p.getInt("points", 0);
        int cost = capUpgradeCost(cap);
        if (cap >= MAX_CAP_HOURS || balance < cost) return false;
        p.edit().putInt("points", balance - cost).putInt(CAP, Math.min(MAX_CAP_HOURS, cap + 2)).apply();
        return true;
    }

    static boolean buySlot(Context context) {
        SharedPreferences p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        collect(context, System.currentTimeMillis());
        int slots = p.getInt(SLOTS, 1), balance = p.getInt("points", 0);
        int cost = slotUpgradeCost(slots);
        if (slots >= 3 || balance < cost) return false;
        p.edit().putInt("points", balance - cost).putInt(SLOTS, slots + 1).apply();
        return true;
    }
}
