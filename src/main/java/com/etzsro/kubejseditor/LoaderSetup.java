package com.etzsro.kubejseditor;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 启动时清理旧版 loader 文件
 */
@Mod.EventBusSubscriber(modid = "kubejseditor", value = Dist.CLIENT)
public class LoaderSetup {

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        try {
            Path gameDir = Minecraft.getInstance().gameDirectory.toPath();
            // 删掉旧版 loader（0.1.x 遗留下来的）
            Path oldLoader = gameDir.resolve("kubejs/server_scripts/_generated_loader.js");
            Files.deleteIfExists(oldLoader);

            // 确保 _generated_recipes.js 存在（即使为空）
            Path newFile = gameDir.resolve("kubejs/server_scripts/_generated_recipes.js");
            if (!Files.exists(newFile)) {
                Files.createDirectories(newFile.getParent());
                Files.writeString(newFile,
                    "// 配方列表为空\nServerEvents.recipes(event => {});\n");
            }
        } catch (IOException ignored) {}
    }
}
