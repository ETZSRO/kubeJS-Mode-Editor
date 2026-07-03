package com.etzsro.kubejseditor.input;

import com.etzsro.kubejseditor.DevModeManager;
import com.etzsro.kubejseditor.gui.RecipeEditorScreen;
import com.etzsro.kubejseditor.gui.ScriptEditorScreen;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "kubejseditor", value = Dist.CLIENT)
public class KeyHandler {

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (!DevModeManager.isDevMode()) return;
        if (event.getAction() != GLFW.GLFW_PRESS) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;

        int key = event.getKey();
        int mods = event.getModifiers();

        if (key == GLFW.GLFW_KEY_K) {
            mc.setScreen(new ScriptEditorScreen());
        }

        // Ctrl+Enter: 提交所有暂存配方
        if (key == GLFW.GLFW_KEY_ENTER && (mods & GLFW.GLFW_MOD_CONTROL) != 0) {
            RecipeEditorScreen.commitStaged();
        }
    }
}
