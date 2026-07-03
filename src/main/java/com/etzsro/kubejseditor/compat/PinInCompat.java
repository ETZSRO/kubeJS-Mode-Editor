package com.etzsro.kubejseditor.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

/**
 * 直接使用 Just Enough Characters 内置的 PinIn 拼音引擎
 * API: pinIn.contains(物品名, 搜索词) → boolean
 */
public class PinInCompat {

    private static boolean checked = false;
    private static boolean available = false;
    private static Object pinIn;

    private static void check() {
        if (checked) return;
        checked = true;
        if (!ModList.get().isLoaded("jecharacters")) return;
        try {
            Class<?> pinInClass = Class.forName("me.towdium.pinin.PinIn");
            pinIn = pinInClass.getConstructor().newInstance();
            available = true;
        } catch (Exception e) {
            available = false;
        }
    }

    public static boolean isAvailable() {
        check();
        return available;
    }

    public static boolean matches(ItemStack stack, String query) {
        if (!isAvailable() || query.isEmpty()) return false;
        try {
            String name = stack.getHoverName().getString();
            Object result = pinIn.getClass()
                .getMethod("contains", String.class, String.class)
                .invoke(pinIn, name, query);
            return result instanceof Boolean && (Boolean) result;
        } catch (Exception e) {
            return false;
        }
    }
}
