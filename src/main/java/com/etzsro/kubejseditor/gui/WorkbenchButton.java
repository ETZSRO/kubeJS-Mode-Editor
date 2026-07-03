package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.DevModeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = "kubejseditor", value = Dist.CLIENT)
public class WorkbenchButton {

    private static final int BTN_W = 78;

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!DevModeManager.isDevMode()) return;
        if (!(event.getScreen() instanceof CraftingScreen screen)) return;

        int centerX = screen.getGuiLeft() + screen.getXSize() / 2;
        int y = screen.getGuiTop() + screen.getYSize() + 2;

        event.addListener(
            Button.builder(Component.literal("✏编辑新增"), btn -> onEdit(screen, false))
                .bounds(centerX - BTN_W - 4, y, BTN_W, 20).build()
        );
        event.addListener(
            Button.builder(Component.literal("🔄改现有"), btn -> onEdit(screen, true))
                .bounds(centerX + 4, y, BTN_W - 6, 20).build()
        );
        event.addListener(
            Button.builder(Component.literal("📋查看"), btn -> onView(screen))
                .bounds(centerX + BTN_W, y, BTN_W - 6, 20).build()
        );
    }

    private static void onEdit(CraftingScreen screen, boolean existing) {
        var mc = screen.getMinecraft();
        if (existing) {
            // 搜索要修改的现有配方输出物
            mc.setScreen(new ItemSearchScreen(
                selected -> fillExisting(mc, selected),
                selected -> {},
                () -> mc.setScreen(screen)
            ));
        } else {
            mc.setScreen(new RecipeEditorScreen());
        }
    }

    private static void fillExisting(Minecraft mc, ItemStack output) {
        if (mc.level == null) return;
        String outId = net.minecraft.core.registries.BuiltInRegistries.ITEM
            .getKey(output.getItem()).toString();

        // 查找该输出物的配方
        var craftingRecipes = mc.level.getRecipeManager()
            .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
        
        Recipe<?> found = null;
        for (var r : craftingRecipes) {
            if (ItemStack.isSameItem(r.getResultItem(mc.level.registryAccess()), output)) {
                found = r;
                break;
            }
        }

        if (found == null) {
            if (mc.player != null) mc.player.displayClientMessage(
                Component.literal("§c未找到该物品的配方"), false);
            return;
        }

        RecipeEditorScreen editor = RecipeEditorScreen.fromExisting(found, outId);
        mc.setScreen(editor);
    }

    private static void onView(CraftingScreen screen) {
        screen.getMinecraft().setScreen(new RecipeListScreen());
    }
}
