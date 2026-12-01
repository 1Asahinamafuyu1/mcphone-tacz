package com.mcphonetacz.client.data;

import java.util.List;

/**
 * One gun, already flattened into display strings.
 *
 * <p>Nothing here refers to a TaCZ type on purpose: the page layer must stay loadable
 * when TaCZ is absent, otherwise the whole App would fail to initialise instead of
 * telling the player what is missing.
 *
 * <p>{@code namespace} / {@code packName} come from the gun pack the entry was loaded
 * from, so a third-party pack is distinguishable from the built-in one.
 */
public record GunEntry(
        String id,
        String name,
        String type,
        String damage,
        String fireRate,
        String magazine,
        String bulletSpeed,
        String ammo,
        String fireModes,
        String feedType,
        List<String> slots,
        String namespace,
        String packName,
        String packVersion) {
}
