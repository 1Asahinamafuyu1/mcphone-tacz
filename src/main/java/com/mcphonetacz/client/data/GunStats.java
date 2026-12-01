package com.mcphonetacz.client.data;

import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.ExtraDamage;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.google.common.collect.Multimap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * The numbers that actually apply to one concrete gun item.
 *
 * <p>Three layers, in the order a player cares about them:
 * <ol>
 *   <li>what the gun's data file says (no attachments);</li>
 *   <li>what TaCZ's own property cache says after the installed attachments —
 *       {@link AttachmentCacheProperty#eval} is the same call TaCZ makes when it shoots;</li>
 *   <li>attribute modifiers on the item, which is where Apotheosis affixes and the
 *       gun enchantments from its TaCZ compat module end up.</li>
 * </ol>
 *
 * <p>Only touched after {@link GunCatalog#taczLoaded()}.
 */
public final class GunStats {

    /** One row of the sheet: label, base value, value with attachments. */
    public record Row(String label, String base, String actual) {
    }

    /** One attribute modifier, already formatted. */
    public record Attr(String name, String value) {
    }

    public record Sheet(List<Row> rows, List<Attr> attributes) {
    }

    private GunStats() {
    }

    public static Sheet sheet(ItemStack gunStack, String gunId) {
        List<Row> rows = new ArrayList<>();
        List<Attr> attributes = new ArrayList<>();

        ResourceLocation id = ResourceLocation.tryParse(gunId);
        GunData data = data(id);
        if (data == null) {
            rows.add(new Row(tr("mcphone_tacz.guns.stat.damage"), "-", "-"));
        } else {
            BulletData bullet = data.getBulletData();
            AttachmentCacheProperty cache = eval(gunStack, data);

            rows.add(new Row(tr("mcphone_tacz.guns.stat.damage"),
                    bullet == null ? "-" : trim(bullet.getDamageAmount()),
                    trim(damage(cache, data))));
            rows.add(new Row(tr("mcphone_tacz.guns.stat.rpm"),
                    Integer.toString(data.getRoundsPerMinute()),
                    Integer.toString(rpm(cache, data))));
            rows.add(new Row(tr("mcphone_tacz.guns.stat.speed"),
                    bullet == null ? "-" : trim(bullet.getSpeed()),
                    trim(speed(cache, bullet))));
            rows.add(new Row(tr("mcphone_tacz.guns.stat.mag"),
                    Integer.toString(data.getAmmoAmount()),
                    Integer.toString(data.getAmmoAmount())));
        }

        collectAttributes(gunStack, attributes);
        return new Sheet(rows, attributes);
    }

    private static GunData data(ResourceLocation id) {
        if (id == null) {
            return null;
        }
        Optional<ClientGunIndex> index = TimelessAPI.getClientGunIndex(id);
        return index.map(ClientGunIndex::getGunData).orElse(null);
    }

    /** TaCZ's own attachment evaluation; any failure simply means "show the base value". */
    private static AttachmentCacheProperty eval(ItemStack gunStack, GunData data) {
        try {
            AttachmentCacheProperty cache = new AttachmentCacheProperty();
            cache.eval(gunStack, data);
            return cache;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static float damage(AttachmentCacheProperty cache, GunData data) {
        if (cache != null) {
            try {
                LinkedList<ExtraDamage.DistanceDamagePair> pairs = cache.getCache(GunProperties.DAMAGE);
                if (pairs != null && !pairs.isEmpty()) {
                    return pairs.getFirst().getDamage();
                }
            } catch (Throwable ignored) {
                // fall through to the base value
            }
        }
        BulletData bullet = data.getBulletData();
        return bullet == null ? 0f : bullet.getDamageAmount();
    }

    private static int rpm(AttachmentCacheProperty cache, GunData data) {
        if (cache != null) {
            try {
                Integer value = cache.getCache(GunProperties.ROUNDS_PER_MINUTE);
                if (value != null && value > 0) {
                    return value;
                }
            } catch (Throwable ignored) {
                // fall through
            }
        }
        return data.getRoundsPerMinute();
    }

    private static float speed(AttachmentCacheProperty cache, BulletData bullet) {
        if (cache != null) {
            try {
                Float value = cache.getCache(GunProperties.AMMO_SPEED);
                if (value != null && value > 0f) {
                    return value;
                }
            } catch (Throwable ignored) {
                // fall through
            }
        }
        return bullet == null ? 0f : bullet.getSpeed();
    }

    /** Attribute modifiers on the item: Apotheosis affixes and gun enchantments land here. */
    private static void collectAttributes(ItemStack gunStack, List<Attr> out) {
        try {
            Multimap<Attribute, AttributeModifier> modifiers =
                    gunStack.getAttributeModifiers(EquipmentSlot.MAINHAND);
            for (var entry : modifiers.entries()) {
                Attribute attribute = entry.getKey();
                AttributeModifier modifier = entry.getValue();
                ResourceLocation id = BuiltInRegistries.ATTRIBUTE.getKey(attribute);
                String name = attribute.getDescriptionId();
                String localized = Component.translatable(name).getString();
                String label = localized.equals(name) && id != null ? id.getPath() : localized;
                out.add(new Attr(label, formatModifier(modifier)));
                if (out.size() >= 64) {
                    return;
                }
            }
        } catch (Throwable ignored) {
            // No attributes to show; the sheet still has the gun's own numbers.
        }
    }

    private static String formatModifier(AttributeModifier modifier) {
        double amount = modifier.getAmount();
        String sign = amount >= 0 ? "+" : "";
        return switch (modifier.getOperation()) {
            case ADDITION -> sign + trim((float) amount);
            case MULTIPLY_BASE -> sign + trim((float) (amount * 100)) + "%";
            case MULTIPLY_TOTAL -> sign + trim((float) (amount * 100)) + "%";
        };
    }

    private static String trim(float value) {
        if (value == Math.round(value)) {
            return Integer.toString(Math.round(value));
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String tr(String key) {
        return Component.translatable(key).getString();
    }
}
