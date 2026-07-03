package com.etzsro.kubejseditor.overlay;

import com.etzsro.kubejseditor.DevModeManager;
import com.etzsro.kubejseditor.gui.RecipeEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "kubejseditor", value = Dist.CLIENT)
public class DevModeOverlay {

    private static final int COLOR_PRIMARY = 0xFFE090;
    private static final int COLOR_SECONDARY = 0xAAAAAA;
    private static final int COLOR_WARN = 0xFFAA44;

    @SubscribeEvent
    public static void onRenderOverlay(RenderGuiOverlayEvent.Post event) {
        if (!DevModeManager.isDevMode()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = mc.font;

        int x = 10;
        int y = 10;

        graphics.drawString(font, "§6§l🔧 开发模式", x, y, COLOR_PRIMARY);
        y += 14;

        int staged = RecipeEditorScreen.getStagedCount();
        if (staged > 0) {
            graphics.drawString(font, "§e📥 待提交: " + staged + "  §7Ctrl+Enter提交", x, y, COLOR_WARN);
            y += 14;
        } else {
            graphics.drawString(font, "§7按K编辑脚本", x, y, COLOR_SECONDARY);
        }
        y += 12;

        graphics.drawString(font, "§7/jsdev 退出", x, y, COLOR_SECONDARY);
    }
}
