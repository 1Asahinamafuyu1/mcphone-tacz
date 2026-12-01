package com.mcphonetacz.client.app;

import com.november.mcphone.api.cost.IAppPriceProvider;
import com.november.mcphone.api.cost.ICost;
import com.november.mcphone.api.cost.ItemCost;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;

/**
 * The App is sold in the phone store for one TaCZ gun smith table.
 *
 * <p>The table is looked up in the item registry by id rather than held as a static
 * {@code Item} reference: a missing TaCZ must leave the App simply unbuyable, not crash
 * the phone.
 */
public final class GunIndexPrice implements IAppPriceProvider {

    private static Item table;
    private static boolean lookedUp;

    @Override
    public Map<ResourceLocation, ICost> prices() {
        return Map.of(GunIndexApp.ID, new ItemCost(GunIndexPrice::isGunSmithTable, 1,
                Component.translatable("mcphone_tacz.price.gunsmith")));
    }

    private static boolean isGunSmithTable(ItemStack stack) {
        Item smithTable = table();
        return smithTable != null && !stack.isEmpty() && stack.getItem() == smithTable;
    }

    private static Item table() {
        if (!lookedUp) {
            lookedUp = true;
            table = BuiltInRegistries.ITEM.getOptional(new ResourceLocation("tacz", "gun_smith_table"))
                    .orElse(null);
        }
        return table;
    }
}
