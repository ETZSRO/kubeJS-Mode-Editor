package com.etzsro.kubejseditor;

/**
 * 管理开发模式开关状态
 */
public class DevModeManager {
    private static boolean devMode = false;

    public static boolean isDevMode() {
        return devMode;
    }

    public static void toggle() {
        devMode = !devMode;
    }

    public static void enable() {
        devMode = true;
    }

    public static void disable() {
        devMode = false;
    }
}
