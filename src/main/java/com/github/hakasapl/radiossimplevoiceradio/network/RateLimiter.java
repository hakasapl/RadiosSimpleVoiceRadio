package com.github.hakasapl.radiossimplevoiceradio.network;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.minecraft.util.Util;

/**
 * Limits how often each player may do something: a number of times in a row,
 * and after that once per interval. Works like the limit vanilla has on chat
 * messages and commands.
 */
final class RateLimiter {
    private final long intervalMillis;
    private final long burstMillis;

    // when everything a player did so far is paid off
    private final Map<UUID, Long> paidOffAt = new HashMap<>();

    RateLimiter(int burst, long intervalMillis) {
        this.intervalMillis = intervalMillis;
        this.burstMillis = burst * intervalMillis;
    }

    boolean tryAcquire(UUID player) {
        final long now = Util.getMillis();
        final long newPaidOffAt = Math.max(paidOffAt.getOrDefault(player, now), now) + intervalMillis;
        if (newPaidOffAt - now > burstMillis) {
            return false;
        }

        paidOffAt.put(player, newPaidOffAt);
        return true;
    }

    void forget(UUID player) {
        paidOffAt.remove(player);
    }
}
