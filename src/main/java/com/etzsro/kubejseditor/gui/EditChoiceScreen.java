package com.etzsro.kubejseditor.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CraftingScreen;
import net.minecraft.network.chat.Component;

/**
 * 编辑配方选择：新增 / 改现有
 */
public class EditChoiceScreen extends Screen {

    private final Screen parent;

    public EditChoiceScreen(Screen parent) {
        super(Component.literal("选择编辑方式"));
        this.parent = parent;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);

        int boxW = 160, boxH = 70;
        int bx = (width - boxW) / 2, by = (height - boxH) / 2;

        g.fill(bx, by, bx + boxW, by + boxH, 0xEE1E1E1E);
        g.renderOutline(bx, by, boxW, boxH, 0xFFFFFFFF);

        g.drawCenteredString(font, "选择编辑方式", bx + boxW / 2, by + 8, 0xFFE090);

        int btnY = by + 28;
        int btnW = 68;
        // 新增
        boolean hov1 = mx >= bx + 6 && mx <= bx + 6 + btnW && my >= btnY && my <= btnY + 18;
        g.fill(bx + 6, btnY, bx + 6 + btnW, btnY + 18, hov1 ? 0xFF555577 : 0xFF333355);
        g.renderOutline(bx + 6, btnY, btnW, 18, 0xFF6666AA);
        g.drawCenteredString(font, "✏ 新增", bx + 6 + btnW / 2, btnY + 5, 0xFFFFFF);

        // 改现有
        boolean hov2 = mx >= bx + 6 + btnW + 10 && mx <= bx + 6 + btnW + 10 + btnW && my >= btnY && my <= btnY + 18;
        g.fill(bx + 6 + btnW + 10, btnY, bx + 6 + btnW + 10 + btnW, btnY + 18, hov2 ? 0xFF555577 : 0xFF333355);
        g.renderOutline(bx + 6 + btnW + 10, btnY, btnW, 18, 0xFF6666AA);
        g.drawCenteredString(font, "🔄 改现有", bx + 6 + btnW + 10 + btnW / 2, btnY + 4, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int boxW = 160, boxH = 70;
        int bx = (width - boxW) / 2, by = (height - boxH) / 2;
        int btnY = by + 28, btnW = 68;
        int imx = (int) mx, imy = (int) my;

        if (imy >= btnY && imy <= btnY + 18) {
            if (imx >= bx + 6 && imx <= bx + 6 + btnW) {
                WorkbenchButton.openNew(parent); return true;
            }
            if (imx >= bx + 6 + btnW + 10 && imx <= bx + 6 + btnW + 10 + btnW) {
                WorkbenchButton.openExisting(parent); return true;
            }
        }

        if (imx < bx || imx > bx + boxW || imy < by || imy > by + boxH)
            { onClose(); return true; }
        return true;
    }

    @Override
    public boolean keyPressed(int k, int s, int m) {
        if (k == 256) { onClose(); return true; }
        return super.keyPressed(k, s, m);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
