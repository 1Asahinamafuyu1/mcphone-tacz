package com.mcphonetacz.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player gun statistics, stored on the overworld's data storage.
 *
 * <p>Counters only: no item copies, no per-shot history. TaCZ fires an event per bullet,
 * so the numbers are incremented on the server thread and nothing else happens there.
 */
public class StatsData extends SavedData {

    public static final String NAME = "mcphone_tacz_stats";

    private final Map<UUID, PlayerStats> players = new HashMap<>();

    public static StatsData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage()
                .computeIfAbsent(StatsData::load, StatsData::new, NAME);
    }

    public PlayerStats player(UUID id) {
        return players.computeIfAbsent(id, key -> new PlayerStats());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag all = new CompoundTag();
        for (Map.Entry<UUID, PlayerStats> entry : players.entrySet()) {
            all.put(entry.getKey().toString(), entry.getValue().save());
        }
        tag.put("players", all);
        return tag;
    }

    private static StatsData load(CompoundTag tag) {
        StatsData data = new StatsData();
        CompoundTag all = tag.getCompound("players");
        for (String key : all.getAllKeys()) {
            try {
                data.players.put(UUID.fromString(key), PlayerStats.load(all.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
                // A malformed uuid costs one player's stats, not the file.
            }
        }
        return data;
    }

    /** Mutable counters for one player. */
    public static final class PlayerStats {

        public int shots;
        public int hits;
        public int headshots;
        public int kills;
        public double damage;
        private final Map<ResourceLocation, Integer> killsByGun = new HashMap<>();

        public void killedWith(ResourceLocation gunId) {
            if (gunId != null) {
                killsByGun.merge(gunId, 1, Integer::sum);
            }
        }

        /** Top guns by kills, formatted for the phone: {@code "id kills"}. */
        public List<String> topGuns() {
            List<Map.Entry<ResourceLocation, Integer>> entries = new ArrayList<>(killsByGun.entrySet());
            entries.sort(Comparator.comparingInt((Map.Entry<ResourceLocation, Integer> e) -> e.getValue()).reversed());
            List<String> out = new ArrayList<>();
            for (int i = 0; i < entries.size() && i < 8; i++) {
                Map.Entry<ResourceLocation, Integer> entry = entries.get(i);
                out.add(entry.getKey().toString() + " " + entry.getValue());
            }
            return out;
        }

        CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("shots", shots);
            tag.putInt("hits", hits);
            tag.putInt("headshots", headshots);
            tag.putInt("kills", kills);
            tag.putDouble("damage", damage);
            CompoundTag guns = new CompoundTag();
            for (Map.Entry<ResourceLocation, Integer> entry : killsByGun.entrySet()) {
                guns.putInt(entry.getKey().toString(), entry.getValue());
            }
            tag.put("guns", guns);
            return tag;
        }

        static PlayerStats load(CompoundTag tag) {
            PlayerStats stats = new PlayerStats();
            stats.shots = tag.getInt("shots");
            stats.hits = tag.getInt("hits");
            stats.headshots = tag.getInt("headshots");
            stats.kills = tag.getInt("kills");
            stats.damage = tag.getDouble("damage");
            CompoundTag guns = tag.getCompound("guns");
            for (String key : guns.getAllKeys()) {
                ResourceLocation id = ResourceLocation.tryParse(key);
                if (id != null) {
                    stats.killsByGun.put(id, guns.getInt(key));
                }
            }
            return stats;
        }
    }
}
