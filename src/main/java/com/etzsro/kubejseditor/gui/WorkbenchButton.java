package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.DevModeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "kubejseditor", value = Dist.CLIENT)
public class WorkbenchButton {

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        if (!DevModeManager.isDevMode()) return;
        if (!(event.getScreen() instanceof CraftingScreen screen)) return;

        int x = screen.getGuiLeft() + screen.getXSize() / 2 - 80;
        int y = screen.getGuiTop() + screen.getYSize() + 2;

        event.addListener(
            Button.builder(Component.literal("✏ 编辑配方"), btn -> openMenu(screen))
                .bounds(x, y, 78, 20).build()
        );
        event.addListener(
            Button.builder(Component.literal("📋 查看"), btn -> onView(screen))
                .bounds(x + 82, y, 78, 20).build()
        );
    }

    private static void openMenu(CraftingScreen screen) {
        Minecraft.getInstance().setScreen(new EditChoiceScreen(screen));
    }

    static void openNew(Screen parent) {
        RecipeEditorScreen editor = new RecipeEditorScreen();
        editor.setReturnTo(parent);
        Minecraft.getInstance().setScreen(editor);
    }

    static void openExisting(Screen parent) {
        Minecraft.getInstance().setScreen(ItemSearchScreen.quickSelect(
            selected -> {
                String outId = net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getKey(selected.getItem()).toString();
                if (Minecraft.getInstance().level != null) {
                    var recipes = Minecraft.getInstance().level.getRecipeManager()
                        .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
                    for (var r : recipes) {
                        if (ItemStack.isSameItem(r.getResultItem(Minecraft.getInstance().level.registryAccess()), selected)) {
                            RecipeEditorScreen editor = RecipeEditorScreen.fromExisting(r, outId);
                            editor.setReturnTo(parent);
                            Minecraft.getInstance().setScreen(editor);
                            return;
                        }
                    }
                }
                if (Minecraft.getInstance().player != null)
                    Minecraft.getInstance().player.displayClientMessage(
                        Component.literal("§c未找到该物品的工作台配方"), false);
            },
            () -> Minecraft.getInstance().setScreen(parent)
        ));
    }

    static void onView(Screen parent) {
        Minecraft.getInstance().setScreen(new RecipeListScreen(parent));
    }
}
