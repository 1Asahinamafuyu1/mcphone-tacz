package com.mcphonetacz.client.data;

import net.minecraftforge.fml.ModList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Cache between TaCZ's index and the phone page.
 *
 * <p>Rebuilt only when the page asks for it; TaCZ's index is plain memory after the
 * client resource reload, so a rebuild is a walk over a few hundred entries.
 */
public final class GunCatalog {

    private static List<GunEntry> cache = List.of();
    private static List<PackEntry> packs = List.of();
    private static boolean built;
    private static String failure;

    private GunCatalog() {
    }

    public static boolean taczLoaded() {
        ModList list = ModList.get();
        return list != null && list.isLoaded("tacz");
    }

    public static List<GunEntry> entries() {
        return cache;
    }

    /** Gun packs that actually contributed a gun, built from the loaded entries. */
    public static List<PackEntry> packs() {
        return packs;
    }

    public static boolean built() {
        return built;
    }

    public static String failure() {
        return failure;
    }

    /** Safe to call every time the page opens; cheap, and it picks up reloaded gun packs. */
    public static void reload() {
        built = true;
        failure = null;
        if (!taczLoaded()) {
            cache = List.of();
            packs = List.of();
            return;
        }
        try {
            cache = TaczGuns.collect();
            packs = aggregate(cache);
        } catch (Throwable t) {
            cache = List.of();
            packs = List.of();
            failure = t.getClass().getSimpleName() + ": " + t.getMessage();
        }
    }

    private static List<PackEntry> aggregate(List<GunEntry> guns) {
        Map<String, PackEntry> byNamespace = new LinkedHashMap<>();
        for (GunEntry gun : guns) {
            PackEntry existing = byNamespace.get(gun.namespace());
            if (existing == null) {
                byNamespace.put(gun.namespace(), new PackEntry(gun.namespace(), gun.packName(), gun.packVersion(), 1));
            } else {
                byNamespace.put(gun.namespace(), new PackEntry(existing.namespace(), existing.name(),
                        existing.version(), existing.count() + 1));
            }
        }
        List<PackEntry> out = new ArrayList<>(byNamespace.values());
        out.sort(Comparator.comparing(PackEntry::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }
}
