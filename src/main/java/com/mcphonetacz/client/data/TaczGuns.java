package com.mcphonetacz.client.data;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.resource.ClientAssetsManager;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.client.resource.pojo.PackInfo;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.resource.pojo.data.gun.GunReloadData;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The only class that names a TaCZ type.
 *
 * <p>Loading it while TaCZ is missing would throw {@link NoClassDefFoundError}, so
 * {@link GunCatalog} checks the mod list before it ever touches this class.
 *
 * <p>Two sources are merged on purpose. The client index only keeps guns whose
 * {@code display} also loaded, so a third-party pack that ships guns without models
 * disappears from it entirely; the common index is built from {@code data} alone. Reading
 * both means a pack shows up as soon as its stats are loaded, whatever its models do.
 */
final class TaczGuns {

    private TaczGuns() {
    }

    static List<GunEntry> collect() {
        Map<ResourceLocation, GunEntry> byId = new LinkedHashMap<>();

        try {
            CommonAssetsManager common = CommonAssetsManager.getInstance();
            if (common != null) {
                for (Map.Entry<ResourceLocation, CommonGunIndex> entry : common.getAllGuns()) {
                    try {
                        CommonGunIndex index = entry.getValue();
                        GunEntry gun = build(entry.getKey(), index.getPojo() == null ? null : index.getPojo().getName(),
                                index.getType(), index.getGunData(), index.getBulletData());
                        if (gun != null) {
                            byId.put(entry.getKey(), gun);
                        }
                    } catch (Throwable ignored) {
                        // One broken gun pack must not blank the whole index.
                    }
                }
            }
        } catch (Throwable ignored) {
            // Common assets not up yet: the client pass below still fills what it can.
        }

        for (Map.Entry<ResourceLocation, ClientGunIndex> entry : TimelessAPI.getAllClientGunIndex()) {
            if (byId.containsKey(entry.getKey())) {
                continue;
            }
            try {
                ClientGunIndex index = entry.getValue();
                GunData data = index.getGunData();
                GunEntry gun = build(entry.getKey(), index.getName(), index.getType(), data,
                        data == null ? null : data.getBulletData());
                if (gun != null) {
                    byId.put(entry.getKey(), gun);
                }
            } catch (Throwable ignored) {
                // Same as above, per entry.
            }
        }

        List<GunEntry> out = new ArrayList<>(byId.values());
        out.sort(Comparator.comparing(GunEntry::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }

    private static GunEntry build(ResourceLocation id, String rawName, String type,
                                  GunData data, BulletData bullet) {
        if (data == null) {
            return null;
        }

        float damage = bullet == null ? 0f : bullet.getDamageAmount();
        float speed = bullet == null ? 0f : bullet.getSpeed();
        int rpm = data.getRoundsPerMinute();
        int mag = data.getAmmoAmount();
        int[] extended = data.getExtendedMagAmmoAmount();
        if (extended != null && extended.length > 0) {
            int max = mag;
            for (int value : extended) {
                max = Math.max(max, value);
            }
            if (max > mag) {
                mag = max;
            }
        }

        ResourceLocation ammoId = data.getAmmoId();
        String ammo = ammoId == null ? "-" : ammoId.getPath();
        List<String> slots = new ArrayList<>();
        List<AttachmentType> allowed = data.getAllowAttachments();
        if (allowed != null) {
            for (AttachmentType attachment : allowed) {
                if (attachment != null && attachment != AttachmentType.NONE) {
                    slots.add(Component.translatable("mcphone_tacz.slot." + attachment.name().toLowerCase(Locale.ROOT)).getString());
                }
            }
        }

        String namespace = id.getNamespace();
        PackInfo pack = packOf(id);

        return new GunEntry(
                id.toString(),
                displayName(rawName, id),
                typeLabel(type),
                trim(damage),
                Integer.toString(rpm),
                Integer.toString(mag),
                trim(speed),
                ammo,
                fireModes(data.getFireModeSet()),
                feedType(data.getReloadData()),
                slots,
                namespace,
                packName(pack, namespace),
                packVersion(pack));
    }

    /** The pack a gun came from: its display name when TaCZ knows one, else the namespace. */
    private static PackInfo packOf(ResourceLocation id) {
        try {
            return ClientAssetsManager.INSTANCE.getPackInfo(id);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String packName(PackInfo pack, String namespace) {
        if (pack == null) {
            return namespace;
        }
        String name = pack.getName();
        return name == null || name.isBlank() ? namespace : name;
    }

    private static String packVersion(PackInfo pack) {
        if (pack == null || pack.getVersion() == null) {
            return "";
        }
        return pack.getVersion();
    }

    private static String displayName(String raw, ResourceLocation id) {
        if (raw == null || raw.isBlank()) {
            return id.getPath();
        }
        return I18n.exists(raw) ? I18n.get(raw) : raw;
    }

    /** Gun packs invent their own types, so an unknown one is shown verbatim. */
    private static String typeLabel(String type) {
        if (type == null || type.isBlank()) {
            return "-";
        }
        String key = "mcphone_tacz.type." + type.toLowerCase(Locale.ROOT);
        String label = Component.translatable(key).getString();
        return label.equals(key) ? type : label;
    }

    private static String fireModes(List<FireMode> modes) {
        if (modes == null || modes.isEmpty()) {
            return "-";
        }
        StringBuilder sb = new StringBuilder();
        for (FireMode mode : modes) {
            if (mode == null || mode == FireMode.UNKNOWN) {
                continue;
            }
            if (sb.length() > 0) {
                sb.append('/');
            }
            sb.append(Component.translatable("mcphone_tacz.mode." + mode.name().toLowerCase(Locale.ROOT)).getString());
        }
        return sb.length() == 0 ? "-" : sb.toString();
    }

    private static String feedType(GunReloadData reload) {
        if (reload == null) {
            return "-";
        }
        FeedType type = reload.getType();
        return type == null
                ? "-"
                : Component.translatable("mcphone_tacz.feed." + type.name().toLowerCase(Locale.ROOT)).getString();
    }

    /** 12.0 -> "12", 12.50 -> "12.5": one decimal is plenty on a 120px screen. */
    private static String trim(float value) {
        if (value == Math.round(value)) {
            return Integer.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
