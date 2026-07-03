package com.etzsro.kubejseditor.compat;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

public class JEICompat {

    private static boolean checked = false;
    private static boolean available = false;
    private static Object ingredientFilter;

    private static void checkJEI() {
        if (checked) return;
        checked = true;

        if (!ModList.get().isLoaded("jei")) return;

        try {
            // 方法1: 直接拿 JEI mod 实例，翻它所有字段找 runtime/filter
            var container = ModList.get().getModContainerById("jei");
            if (container.isPresent()) {
                Object mod = container.get().getMod();
                ingredientFilter = findFilterInObject(mod);
            }

            // 方法2: mezz.jei.common.Internal 反射
            if (ingredientFilter == null) {
                for (String cls : new String[]{
                    "mezz.jei.common.Internal",
                    "mezz.jei.library.Internal",
                    "mezz.jei.core.Internal",
                }) {
                    try {
                        Class<?> c = Class.forName(cls);
                        Object rt = callMethod(c, null, "getRuntime");
                        if (rt != null) ingredientFilter = callMethod(rt, "getIngredientFilter");
                        if (ingredientFilter == null) ingredientFilter = callMethod(c, null, "getIngredientFilter");
                        if (ingredientFilter != null) break;
                    } catch (Exception ignored) {}
                }
            }

            available = ingredientFilter != null;
        } catch (Exception e) {
            available = false;
        }
    }

    /** 递归翻对象的字段和方法，找到 IngredientFilter */
    private static Object findFilterInObject(Object obj) {
        if (obj == null) return null;
        // 先看有没有 getIngredientFilter 方法
        Object f = callMethod(obj, "getIngredientFilter");
        if (f != null) return f;
        // 翻所有字段
        for (Field field : obj.getClass().getDeclaredFields()) {
            try {
                field.setAccessible(true);
                Object val = field.get(obj);
                if (val != null && val.getClass().getName().contains("IngredientFilter"))
                    return val;
            } catch (Exception ignored) {}
        }
        // 翻所有 getter 方法
        for (Method m : obj.getClass().getMethods()) {
            if (m.getParameterCount() == 0 && m.getName().startsWith("get")) {
                try {
                    Object result = m.invoke(obj);
                    if (result != null && result.getClass().getName().contains("IngredientFilter"))
                        return result;
                } catch (Exception ignored) {}
            }
        }
        return null;
    }

    private static Object callMethod(Object obj, String methodName) {
        try {
            Method m = obj.getClass().getMethod(methodName);
            return m.invoke(obj);
        } catch (Exception e) { return null; }
    }

    private static Object callMethod(Class<?> clz, Object obj, String methodName) {
        try {
            Method m = clz.getMethod(methodName);
            return m.invoke(obj);
        } catch (Exception e) { return null; }
    }

    public static boolean isAvailable() {
        checkJEI();
        return available;
    }

    @SuppressWarnings("unchecked")
    public static List<ItemStack> search(String query) {
        if (!isAvailable()) return new ArrayList<>();
        try {
            if (!query.isEmpty()) {
                ingredientFilter.getClass()
                    .getMethod("setFilterText", String.class)
                    .invoke(ingredientFilter, query);
            }
            return (List<ItemStack>) ingredientFilter.getClass()
                .getMethod("getFilteredIngredients", Class.class)
                .invoke(ingredientFilter, ItemStack.class);
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
