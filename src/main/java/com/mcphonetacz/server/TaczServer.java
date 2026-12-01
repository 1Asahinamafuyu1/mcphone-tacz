package com.mcphonetacz.server;

import com.mcphonetacz.compat.BackpackAccess;
import com.mcphonetacz.net.Net;
import com.tacz.guns.api.event.common.EntityHurtByGunEvent;
import com.tacz.guns.api.event.common.EntityKillByGunEvent;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fml.LogicalSide;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server side of the App: attachment swaps, armory scans and stat counters.
 *
 * <p>Only reached when TaCZ is loaded (see {@link Net}); every request re-validates
 * against the inventory, because the client is never trusted with item changes.
 */
public final class TaczServer {

    private static final int SCAN_RADIUS_XZ = 6;
    private static final int SCAN_RADIUS_Y = 4;
    private static final int MAX_ARMORY_LINES = 48;
    private static final long MODIFY_COOLDOWN_MS = 250L;

    private static final Map<UUID, Long> LAST_MODIFY = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_SCAN = new ConcurrentHashMap<>();

    private TaczServer() {
    }

    // ---- attachments ----

    public static void modifyAttachment(ServerPlayer player, Net.C2SModifyAttachment msg) {
        long now = System.currentTimeMillis();
        Long last = LAST_MODIFY.get(player.getUUID());
        if (last != null && now - last < MODIFY_COOLDOWN_MS) {
            return;
        }
        LAST_MODIFY.put(player.getUUID(), now);

        if (msg.holder() < 0 || msg.holder() >= player.getInventory().getContainerSize()) {
            return;
        }
        ItemStack holderStack = player.getInventory().getItem(msg.holder());
        boolean inBackpack = msg.inner() >= 0;
        ItemStack gunStack = inBackpack ? BackpackAccess.slot(holderStack, msg.inner()) : holderStack;
        if (gunStack.isEmpty()) {
            return;
        }
        IGun gun = IGun.getIGunOrNull(gunStack);
        if (gun == null) {
            tell(player, "mcphone_tacz.msg.not_a_gun");
            return;
        }

        AttachmentType type;
        try {
            type = AttachmentType.valueOf(msg.type().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return;
        }
        if (type == AttachmentType.NONE || !gun.allowAttachmentType(gunStack, type)) {
            tell(player, "mcphone_tacz.msg.slot_not_allowed");
            return;
        }
        if (gun.hasAttachmentLock(gunStack)) {
            tell(player, "mcphone_tacz.msg.locked");
            return;
        }

        if (msg.attachmentId().isEmpty()) {
            ItemStack current = gun.getAttachment(gunStack, type);
            if (current.isEmpty()) {
                return;
            }
            gun.unloadAttachment(gunStack, type);
            writeBack(player, msg, holderStack, gunStack, inBackpack);
            player.getInventory().placeItemBackInInventory(current);
            tell(player, "mcphone_tacz.msg.removed");
            return;
        }

        ItemStack candidate = findAttachment(player, msg.attachmentId(), type);
        if (candidate.isEmpty()) {
            tell(player, "mcphone_tacz.msg.missing");
            return;
        }
        if (!gun.allowAttachment(gunStack, candidate)) {
            tell(player, "mcphone_tacz.msg.attachment_not_allowed");
            return;
        }

        ItemStack previous = gun.getAttachment(gunStack, type);
        if (!previous.isEmpty()) {
            gun.unloadAttachment(gunStack, type);
            player.getInventory().placeItemBackInInventory(previous);
        }
        ItemStack installing = candidate.copy();
        installing.setCount(1);
        gun.installAttachment(gunStack, installing);
        candidate.shrink(1);
        writeBack(player, msg, holderStack, gunStack, inBackpack);
        tell(player, "mcphone_tacz.msg.installed");
    }

    /** A gun inside a backpack is a copied stack in some handlers, so put it back explicitly. */
    private static void writeBack(ServerPlayer player, Net.C2SModifyAttachment msg,
                                  ItemStack holderStack, ItemStack gunStack, boolean inBackpack) {
        if (inBackpack) {
            BackpackAccess.setSlot(holderStack, msg.inner(), gunStack);
        }
    }

    private static ItemStack findAttachment(ServerPlayer player, String attachmentId, AttachmentType type) {
        ResourceLocation wanted = ResourceLocation.tryParse(attachmentId);
        if (wanted == null) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            IAttachment attachment = IAttachment.getIAttachmentOrNull(stack);
            if (attachment == null) {
                continue;
            }
            if (attachment.getType(stack) != type) {
                continue;
            }
            if (wanted.equals(attachment.getAttachmentId(stack))) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static void tell(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    // ---- armory ----

    public static void scanArmory(ServerPlayer player) {
        long now = System.currentTimeMillis();
        Long last = LAST_SCAN.get(player.getUUID());
        if (last != null && now - last < 400L) {
            return;
        }
        LAST_SCAN.put(player.getUUID(), now);

        BlockPos center = player.blockPosition();
        BlockPos from = center.offset(-SCAN_RADIUS_XZ, -SCAN_RADIUS_Y, -SCAN_RADIUS_XZ);
        BlockPos to = center.offset(SCAN_RADIUS_XZ, SCAN_RADIUS_Y, SCAN_RADIUS_XZ);

        List<String> lines = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            if (lines.size() >= MAX_ARMORY_LINES) {
                break;
            }
            BlockEntity entity = player.level().getBlockEntity(pos);
            if (!(entity instanceof Container container)) {
                continue;
            }
            List<String> found = new ArrayList<>();
            for (int i = 0; i < container.getContainerSize() && found.size() < 4; i++) {
                ItemStack stack = container.getItem(i);
                if (stack.isEmpty()) {
                    continue;
                }
                String label = describe(stack);
                if (label != null) {
                    found.add(label + " x" + stack.getCount());
                }
            }
            if (found.isEmpty()) {
                continue;
            }
            String blockName = entity.getBlockState().getBlock().getName().getString();
            lines.add("[" + (pos.getX() - center.getX()) + ", " + (pos.getY() - center.getY()) + ", "
                    + (pos.getZ() - center.getZ()) + "] " + blockName);
            for (String item : found) {
                if (lines.size() >= MAX_ARMORY_LINES) {
                    break;
                }
                lines.add("  " + item);
            }
        }

        if (lines.isEmpty()) {
            lines.add(Component.translatable("mcphone_tacz.armory.empty").getString());
        }
        Net.toClient(player, new Net.S2CArmoryResult(lines));
    }

    /** Gun / attachment / ammo only; anything else in the box is ignored. */
    private static String describe(ItemStack stack) {
        String name = stack.getHoverName().getString();
        if (IGun.getIGunOrNull(stack) != null) {
            return name;
        }
        IAttachment attachment = IAttachment.getIAttachmentOrNull(stack);
        if (attachment != null) {
            AttachmentType type = attachment.getType(stack);
            String slot = type == null ? "" : Component.translatable(
                    "mcphone_tacz.slot." + type.name().toLowerCase(Locale.ROOT)).getString();
            return name + " (" + slot + ")";
        }
        if (IAmmo.getIAmmoOrNull(stack) != null) {
            return name + " (" + Component.translatable("mcphone_tacz.armory.ammo").getString() + ")";
        }
        return null;
    }

    // ---- stats ----

    public static void sendStats(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        StatsData data = StatsData.get(level);
        StatsData.PlayerStats stats = data.player(player.getUUID());
        Net.toClient(player, new Net.S2CStatsResult(stats.shots, stats.hits, stats.headshots,
                stats.kills, (int) Math.round(stats.damage), stats.topGuns()));
    }

    public static void onFire(GunFireEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER) {
            return;
        }
        if (!(event.getShooter() instanceof ServerPlayer player)) {
            return;
        }
        StatsData.get(player.serverLevel()).player(player.getUUID()).shots++;
    }

    public static void onHurt(EntityHurtByGunEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER) {
            return;
        }
        if (!(event.getAttacker() instanceof ServerPlayer player)) {
            return;
        }
        StatsData.PlayerStats stats = StatsData.get(player.serverLevel()).player(player.getUUID());
        stats.hits++;
        stats.damage += event.getAmount();
        if (event.isHeadShot()) {
            stats.headshots++;
        }
    }

    public static void onKill(EntityKillByGunEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER) {
            return;
        }
        if (!(event.getAttacker() instanceof ServerPlayer player)) {
            return;
        }
        StatsData.PlayerStats stats = StatsData.get(player.serverLevel()).player(player.getUUID());
        stats.kills++;
        stats.killedWith(event.getGunId());
    }
}
