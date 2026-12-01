package com.mcphonetacz.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.IItemHandlerModifiable;

import java.lang.reflect.Method;

/**
 * Reads and writes the contents of a Sophisticated Backpacks item, if that mod is loaded.
 *
 * <p>Reflection on purpose: the backpack is an optional companion, and a hard compile
 * dependency would make this mod refuse to build — and load — without it. Only the
 * capability holder and one interface method are looked up, both from public types.
 */
public final class BackpackAccess {

    private static boolean checked;
    private static Method capabilityInstance;
    private static Method inventoryMethod;

    private BackpackAccess() {
    }

    private static void init() {
        if (checked) {
            return;
        }
        checked = true;
        try {
            Class<?> capabilityClass = Class.forName(
                    "net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper");
            capabilityInstance = capabilityClass.getMethod("getCapabilityInstance");
            Class<?> storageClass = Class.forName("net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper");
            inventoryMethod = storageClass.getMethod("getInventoryForInputOutput");
        } catch (Throwable ignored) {
            capabilityInstance = null;
            inventoryMethod = null;
        }
    }

    public static boolean available() {
        init();
        return capabilityInstance != null && inventoryMethod != null;
    }

    /** The backpack's item handler, or {@code null} when the stack is not a backpack. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static IItemHandler inventory(ItemStack stack) {
        init();
        if (capabilityInstance == null || inventoryMethod == null || stack == null || stack.isEmpty()) {
            return null;
        }
        try {
            Object capability = capabilityInstance.invoke(null);
            if (!(capability instanceof Capability<?> cap)) {
                return null;
            }
            Object wrapper = stack.getCapability((Capability) cap).resolve().orElse(null);
            if (wrapper == null) {
                return null;
            }
            Object handler = inventoryMethod.invoke(wrapper);
            return handler instanceof IItemHandler items ? items : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isBackpack(ItemStack stack) {
        return inventory(stack) != null;
    }

    public static int slots(ItemStack stack) {
        IItemHandler handler = inventory(stack);
        return handler == null ? 0 : handler.getSlots();
    }

    public static ItemStack slot(ItemStack stack, int index) {
        IItemHandler handler = inventory(stack);
        if (handler == null || index < 0 || index >= handler.getSlots()) {
            return ItemStack.EMPTY;
        }
        return handler.getStackInSlot(index);
    }

    public static void setSlot(ItemStack stack, int index, ItemStack value) {
        IItemHandler handler = inventory(stack);
        // Only a modifiable handler can be written back; the plain one is read-only by design.
        if (handler instanceof IItemHandlerModifiable modifiable
                && index >= 0 && index < modifiable.getSlots()) {
            modifiable.setStackInSlot(index, value);
        }
    }
}
