package com.mcphonetacz.client.data;

import com.mcphonetacz.compat.BackpackAccess;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads the player's own inventory through TaCZ's item interfaces. Client side, read-only.
 *
 * <p>Like {@link TaczGuns} this class is only touched after {@link GunCatalog#taczLoaded()}
 * says the mod is there.
 */
public final class TaczInventory {

    private TaczInventory() {
    }

    public record GunLine(String name, int loaded, int slot) {
    }

    public record SlotLine(String type, String label, String attachmentId, String attachmentName) {
    }

    public record AmmoLine(String ammo, int count) {
    }

    /**
     * A gun the player can pick from the modification page.
     *
     * <p>{@code holder} is always a player inventory slot; {@code inner} is {@code -1} for the
     * stack itself, or the slot index inside a backpack sitting in {@code holder}.
     */
    public record GunPick(int holder, int inner, String name, String id, int loaded, boolean backpack) {
    }

    /** Every gun in the inventory and in any Sophisticated Backpack the player carries. */
    public static List<GunPick> pickable(Player player) {
        List<GunPick> out = new ArrayList<>();
        int size = player.getInventory().getContainerSize();
        for (int i = 0; i < size; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            GunPick direct = pick(stack, i, -1, false);
            if (direct != null) {
                out.add(direct);
                continue;
            }
            if (!BackpackAccess.isBackpack(stack)) {
                continue;
            }
            int slots = BackpackAccess.slots(stack);
            for (int j = 0; j < slots; j++) {
                GunPick inner = pick(BackpackAccess.slot(stack, j), i, j, true);
                if (inner != null) {
                    out.add(inner);
                }
            }
        }
        return out;
    }

    private static GunPick pick(ItemStack stack, int holder, int inner, boolean backpack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        IGun gun = IGun.getIGunOrNull(stack);
        if (gun == null) {
            return null;
        }
        ResourceLocation gunId = gun.getGunId(stack);
        String name = gunId == null ? stack.getHoverName().getString() : gunName(gunId);
        return new GunPick(holder, inner, name, gunId == null ? "" : gunId.toString(),
                gun.getCurrentAmmoCount(stack), backpack);
    }

    /** Guns in the inventory, with the magazine already read out. */
    public static List<GunLine> guns(Player player) {
        List<GunLine> out = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            IGun gun = IGun.getIGunOrNull(stack);
            if (gun == null) {
                continue;
            }
            ResourceLocation gunId = gun.getGunId(stack);
            String name = gunId == null ? stack.getHoverName().getString() : gunName(gunId);
            out.add(new GunLine(name, gun.getCurrentAmmoCount(stack), i));
        }
        return out;
    }

    /** Ammo items in the inventory, summed per caliber. */
    public static List<AmmoLine> ammo(Player player) {
        Map<String, Integer> byAmmo = new LinkedHashMap<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
            if (ammo == null) {
                continue;
            }
            ResourceLocation id = ammo.getAmmoId(stack);
            String key = id == null ? "-" : id.getPath();
            byAmmo.merge(key, stack.getCount(), Integer::sum);
        }
        List<AmmoLine> out = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : byAmmo.entrySet()) {
            out.add(new AmmoLine(entry.getKey(), entry.getValue()));
        }
        out.sort((a, b) -> Integer.compare(b.count(), a.count()));
        return out;
    }

    /** The six attachment slots of one gun, filled or not. */
    public static List<SlotLine> slots(ItemStack gunStack) {
        IGun gun = IGun.getIGunOrNull(gunStack);
        List<SlotLine> out = new ArrayList<>();
        if (gun == null) {
            return out;
        }
        for (AttachmentType type : AttachmentType.values()) {
            if (type == AttachmentType.NONE || !gun.allowAttachmentType(gunStack, type)) {
                continue;
            }
            String key = "mcphone_tacz.slot." + type.name().toLowerCase(Locale.ROOT);
            String label = I18n.exists(key) ? I18n.get(key) : type.name();
            ItemStack attachment = gun.getAttachment(gunStack, type);
            if (attachment.isEmpty()) {
                out.add(new SlotLine(type.name(), label, "", ""));
            } else {
                IAttachment accessor = IAttachment.getIAttachmentOrNull(attachment);
                String id = accessor == null ? "" : String.valueOf(accessor.getAttachmentId(attachment));
                out.add(new SlotLine(type.name(), label, id, attachment.getHoverName().getString()));
            }
        }
        return out;
    }

    /** Attachment items in the inventory that fit the given slot type. */
    public static List<AttachmentChoice> choices(Player player, String typeName) {
        AttachmentType type;
        try {
            type = AttachmentType.valueOf(typeName);
        } catch (IllegalArgumentException e) {
            return List.of();
        }
        List<AttachmentChoice> out = new ArrayList<>();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            IAttachment attachment = IAttachment.getIAttachmentOrNull(stack);
            if (attachment == null || attachment.getType(stack) != type) {
                continue;
            }
            ResourceLocation id = attachment.getAttachmentId(stack);
            out.add(new AttachmentChoice(id == null ? "" : id.toString(), stack.getHoverName().getString(),
                    stack.getCount()));
        }
        return out;
    }

    public record AttachmentChoice(String id, String name, int count) {
    }

    public static int heldSlot(Player player) {
        return player.getInventory().selected;
    }

    private static String gunName(ResourceLocation gunId) {
        String key = gunId.getNamespace() + ".gun." + gunId.getPath() + ".name";
        return I18n.exists(key) ? I18n.get(key) : gunId.getPath();
    }
}
