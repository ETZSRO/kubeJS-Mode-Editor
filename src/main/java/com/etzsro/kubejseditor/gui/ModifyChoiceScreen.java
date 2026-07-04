package com.etzsro.kubejseditor.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;

/**
 * 改现有配方/标签的二级选择
 */
public class ModifyChoiceScreen extends Screen {

    private final Screen parent;
    private final ItemStack selectedItem;
    private final String itemId;

    public ModifyChoiceScreen(Screen parent, ItemStack item) {
        super(Component.literal("选择修改方式"));
        this.parent = parent;
        this.selectedItem = item;
        this.itemId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        int boxW = 180, boxH = 90;
        int bx = (width - boxW) / 2, by = (height - boxH) / 2;

        g.fill(bx, by, bx + boxW, by + boxH, 0xEE1A1A2E);
        g.renderOutline(bx, by, boxW, boxH, 0xFF6666AA);

        // 物品
        g.renderItem(selectedItem, bx + 10, by + 8);
        g.drawString(font, "§f" + selectedItem.getHoverName().getString(), bx + 32, by + 10, 0xFFFFFF);
        g.drawString(font, "§7" + itemId, bx + 32, by + 22, 0x888888);

        g.drawCenteredString(font, "选择操作", bx + boxW / 2, by + 38, 0xFFE090);

        int btnY = by + 54, btnW = 75;
        // 编辑配方
        boolean hov1 = mx >= bx + 8 && mx <= bx + 8 + btnW && my >= btnY && my <= btnY + 18;
        g.fill(bx + 8, btnY, bx + 8 + btnW, btnY + 18, hov1 ? 0xFF555577 : 0xFF333355);
        g.renderOutline(bx + 8, btnY, btnW, 18, 0xFF6666AA);
        g.drawCenteredString(font, "编辑配方", bx + 8 + btnW / 2, btnY + 4, 0xFFFFFF);

        // 编辑标签
        boolean hov2 = mx >= bx + 8 + btnW + 10 && mx <= bx + 8 + btnW + 10 + btnW && my >= btnY && my <= btnY + 18;
        g.fill(bx + 8 + btnW + 10, btnY, bx + 8 + btnW + 10 + btnW, btnY + 18, hov2 ? 0xFF555577 : 0xFF333355);
        g.renderOutline(bx + 8 + btnW + 10, btnY, btnW, 18, 0xFF6666AA);
        g.drawCenteredString(font, "编辑标签", bx + 8 + btnW + 10 + btnW / 2, btnY + 4, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int boxW = 180, boxH = 90;
        int bx = (width - boxW) / 2, by = (height - boxH) / 2;
        int btnY = by + 54, btnW = 75;
        int imx = (int) mx, imy = (int) my;

        if (imy >= btnY && imy <= btnY + 18) {
            if (imx >= bx + 8 && imx <= bx + 8 + btnW) {
                // 编辑配方——查找并打开
                lookupRecipe();
                return true;
            }
            if (imx >= bx + 8 + btnW + 10 && imx <= bx + 8 + btnW + 10 + btnW) {
                // 编辑标签——打开标签编辑器并预填
                TagEditorScreen tags = new TagEditorScreen();
                tags.prefillItem(itemId);
                minecraft.setScreen(tags);
                return true;
            }
        }

        if (imx < bx || imx > bx + boxW || imy < by || imy > by + boxH) {
            minecraft.setScreen(parent); return true;
        }
        return true;
    }

    private void lookupRecipe() {
        if (Minecraft.getInstance().level != null) {
            var recipes = Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(net.minecraft.world.item.crafting.RecipeType.CRAFTING);
            for (var r : recipes) {
                if (ItemStack.isSameItem(r.getResultItem(Minecraft.getInstance().level.registryAccess()), selectedItem)) {
                    RecipeEditorScreen editor = RecipeEditorScreen.fromExisting(r, itemId);
                    editor.setReturnTo(parent);
                    Minecraft.getInstance().setScreen(editor);
                    return;
                }
            }
        }
        if (Minecraft.getInstance().player != null)
            Minecraft.getInstance().player.displayClientMessage(
                Component.literal("§c未找到该物品的工作台配方"), false);
        minecraft.setScreen(parent);
    }

    @Override public boolean keyPressed(int k, int s, int m) {
        if (k == 256) { minecraft.setScreen(parent); return true; }
        return super.keyPressed(k, s, m);
    }
    @Override public boolean isPauseScreen() { return false; }
}
