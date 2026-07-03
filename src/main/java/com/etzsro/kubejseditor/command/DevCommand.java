package com.etzsro.kubejseditor.command;

import com.etzsro.kubejseditor.DevModeManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "kubejseditor")
public class DevCommand {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();

        dispatcher.register(
            Commands.literal("jsdev")
                .requires(source -> source.hasPermission(2))
                .executes(ctx -> {
                    DevModeManager.toggle();
                    String msg = DevModeManager.isDevMode()
                        ? "§a§l开发模式已开启 §7— 按 K 编辑脚本"
                        : "§c开发模式已关闭";
                    ctx.getSource().sendSuccess(
                        () -> Component.literal(msg), true
                    );
                    return 1;
                })
        );
    }
}
