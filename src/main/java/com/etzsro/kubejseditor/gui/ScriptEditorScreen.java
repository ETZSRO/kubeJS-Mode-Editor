package com.etzsro.kubejseditor.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

public class ScriptEditorScreen extends Screen {

    // === 状态 ===
    private enum Mode { BROWSE, EDIT }
    private Mode mode = Mode.BROWSE;

    // 浏览
    private List<Path> jsFiles = new ArrayList<>();
    private int browseScroll = 0;
    private static final int ITEM_HEIGHT = 16;
    private static final int VISIBLE = 24;

    // 编辑
    private Path editingFile;
    private String editingFileName = "";
    private List<String> lines = new ArrayList<>();
    private int cursorLine = 0;
    private int cursorCol = 0;
    private int editScroll = 0;
    private boolean showCursor = true;
    private int tickCount = 0;

    // 布局
    private int panelX, panelY, panelW, panelH;

    public ScriptEditorScreen() {
        super(Component.literal("脚本编辑器"));
    }

    @Override
    protected void init() {
        panelW = width * 4 / 5;
        panelH = height * 4 / 5;
        panelX = (width - panelW) / 2;
        panelY = (height - panelH) / 2;
        if (mode == Mode.BROWSE) {
            refreshFileList();
        }
    }

    // === 刷新文件列表 ===
    private void refreshFileList() {
        jsFiles.clear();
        Path kubejsDir = Minecraft.getInstance().gameDirectory.toPath()
            .resolve("kubejs/server_scripts");
        if (Files.exists(kubejsDir)) {
            try (Stream<Path> stream = Files.walk(kubejsDir, 1)) {
                stream.filter(p -> p.toString().endsWith(".js"))
                    .forEach(jsFiles::add);
            } catch (IOException ignored) {}
        }
    }

    // === 渲染 ===
    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        tickCount++;
        if (tickCount % 20 == 0) showCursor = !showCursor;

        renderBackground(g);
        // 面板
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE1E1E1E);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFFFFFFFF);

        if (mode == Mode.BROWSE) {
            renderBrowse(g, mx, my);
        } else {
            renderEditor(g, mx, my);
        }
    }

    // === 浏览模式 ===
    private void renderBrowse(GuiGraphics g, int mx, int my) {
        int x = panelX + 6;
        int y = panelY + 6;

        g.drawString(font, "§l📁 kubejs/server_scripts/", x, y, 0xFFFFFF);
        y += 20;

        if (jsFiles.isEmpty()) {
            g.drawString(font, "§7(暂无脚本文件)", x, y, 0x888888);
            y += ITEM_HEIGHT;
        }

        int maxVisible = Math.min(VISIBLE, (panelH - 40) / ITEM_HEIGHT);
        for (int i = 0; i < maxVisible; i++) {
            int idx = browseScroll + i;
            if (idx >= jsFiles.size()) break;
            Path file = jsFiles.get(idx);
            String name = file.getFileName().toString();
            boolean hovered = mx >= x && mx <= x + panelW - 20
                && my >= y && my <= y + ITEM_HEIGHT;
            if (hovered) g.fill(x, y, x + panelW - 20, y + ITEM_HEIGHT, 0x33FFFFFF);
            g.drawString(font, "§e📄 " + name, x + 6, y + 2, hovered ? 0xFFFFAA : 0xCCCCCC);
            y += ITEM_HEIGHT;
        }

        // 底部提示
        g.drawCenteredString(font, "§7点击文件编辑 | ESC 关闭",
            panelX + panelW / 2, panelY + panelH - 14, 0x888888);
    }

    // === 编辑模式 ===
    private void renderEditor(GuiGraphics g, int mx, int my) {
        int x = panelX + 6;
        int y = panelY + 4;

        // 文件名
        g.drawString(font, "§l📝 " + editingFileName, x, y, 0xFFE090);
        y += 14;
        g.fill(panelX + 2, y + 1, panelX + panelW - 2, y + 2, 0xFF555555);
        y += 5;

        int lineH = 12;
        int maxLines = (panelH - 70) / lineH;
        int gutterW = 28;

        for (int i = 0; i < maxLines; i++) {
            int lineIdx = editScroll + i;
            if (lineIdx >= lines.size()) break;
            int ly = y + i * lineH;

            // 行号
            String num = String.valueOf(lineIdx + 1);
            g.drawString(font, "§8" + num,
                x + gutterW - font.width(num) - 2, ly, 0x666666);

            // 行内容
            String line = lines.get(lineIdx);
            if (line.isEmpty() && lineIdx == cursorLine && showCursor) {
                g.drawString(font, "§7|", x + gutterW, ly, 0x888888);
            } else {
                // 光标前文本 + 光标 + 光标后文本
                if (lineIdx == cursorLine && showCursor) {
                    String before = line.substring(0, Math.min(cursorCol, line.length()));
                    String after = line.substring(Math.min(cursorCol, line.length()));
                    int bx = x + gutterW;
                    g.drawString(font, before, bx, ly, 0xEEEEEE);
                    int cx = bx + font.width(before);
                    g.drawString(font, "§a|", cx, ly, 0x00FF00);
                    g.drawString(font, after, cx + font.width("|"), ly, 0xEEEEEE);
                } else {
                    g.drawString(font, line, x + gutterW, ly, 0xEEEEEE);
                }
            }
        }

        // 底部提示
        int hintY = panelY + panelH - 28;
        g.drawString(font, "§7Ctrl+S 保存  |  Ctrl+Z 撤销  |  ESC 退出编辑",
            panelX + 8, hintY, 0x888888);
        g.drawCenteredString(font, "§8行 " + (cursorLine + 1) + ":" + cursorCol,
            panelX + panelW / 2, hintY + 14, 0x666666);
    }

    // === 鼠标 ===
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int ix = (int) mx, iy = (int) my;

        if (mode == Mode.BROWSE) {
            int sy = panelY + 26;
            int maxVisible = Math.min(VISIBLE, (panelH - 40) / ITEM_HEIGHT);
            for (int i = 0; i < maxVisible; i++) {
                int idx = browseScroll + i;
                if (idx >= jsFiles.size()) break;
                if (iy >= sy && iy <= sy + ITEM_HEIGHT
                    && ix >= panelX + 6 && ix <= panelX + panelW - 20) {
                    openFile(idx);
                    return true;
                }
                sy += ITEM_HEIGHT;
            }
        }

        return true;
    }

    private void openFile(int idx) {
        Path file = jsFiles.get(idx);
        try {
            lines = new ArrayList<>(Files.readAllLines(file));
        } catch (IOException e) {
            lines = new ArrayList<>();
        }
        if (lines.isEmpty()) lines.add("");
        editingFile = file;
        editingFileName = file.getFileName().toString();
        cursorLine = 0;
        cursorCol = 0;
        editScroll = 0;
        mode = Mode.EDIT;
    }

    // === 键盘 ===
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            if (mode == Mode.EDIT) {
                // 返回浏览
                mode = Mode.BROWSE;
                refreshFileList();
                return true;
            } else {
                onClose();
                return true;
            }
        }

        if (mode == Mode.EDIT) {
            return handleEditorKey(keyCode, scanCode, modifiers);
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (mode == Mode.EDIT && chr >= 32) {
            String line = lines.get(cursorLine);
            String newLine = line.substring(0, Math.min(cursorCol, line.length()))
                + chr
                + line.substring(Math.min(cursorCol, line.length()));
            lines.set(cursorLine, newLine);
            cursorCol++;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    private boolean handleEditorKey(int keyCode, int scanCode, int modifiers) {
        boolean ctrl = (modifiers & 2) != 0;

        switch (keyCode) {
            case 257: // Enter
                return insertNewline();
            case 259: // Backspace
                return deleteChar();
            case 261: // Delete
                return deleteForward();
            case 263: // Left arrow
                if (cursorCol > 0) cursorCol--;
                else if (cursorLine > 0) {
                    cursorLine--;
                    cursorCol = lines.get(cursorLine).length();
                }
                return true;
            case 262: // Right arrow
                if (cursorCol < lines.get(cursorLine).length()) cursorCol++;
                else if (cursorLine < lines.size() - 1) {
                    cursorLine++;
                    cursorCol = 0;
                }
                return true;
            case 264: // Down arrow
                if (cursorLine < lines.size() - 1) {
                    cursorLine++;
                    cursorCol = Math.min(cursorCol, lines.get(cursorLine).length());
                }
                return true;
            case 265: // Up arrow
                if (cursorLine > 0) {
                    cursorLine--;
                    cursorCol = Math.min(cursorCol, lines.get(cursorLine).length());
                }
                return true;
            default:
                if (ctrl && keyCode == 47) return saveFile(); // Ctrl+S
                return false;
        }
    }

    private boolean insertNewline() {
        String line = lines.get(cursorLine);
        String after = line.substring(Math.min(cursorCol, line.length()));
        String before = line.substring(0, Math.min(cursorCol, line.length()));
        lines.set(cursorLine, before);
        lines.add(cursorLine + 1, after);
        cursorLine++;
        cursorCol = 0;
        return true;
    }

    private boolean deleteChar() {
        if (cursorCol > 0) {
            String line = lines.get(cursorLine);
            lines.set(cursorLine,
                line.substring(0, cursorCol - 1) + line.substring(cursorCol));
            cursorCol--;
        } else if (cursorLine > 0) {
            String current = lines.get(cursorLine);
            cursorCol = lines.get(cursorLine - 1).length();
            lines.set(cursorLine - 1, lines.get(cursorLine - 1) + current);
            lines.remove(cursorLine);
            cursorLine--;
        }
        return true;
    }

    private boolean deleteForward() {
        String line = lines.get(cursorLine);
        if (cursorCol < line.length()) {
            lines.set(cursorLine,
                line.substring(0, cursorCol) + line.substring(cursorCol + 1));
        } else if (cursorLine < lines.size() - 1) {
            lines.set(cursorLine, line + lines.get(cursorLine + 1));
            lines.remove(cursorLine + 1);
        }
        return true;
    }

    private boolean saveFile() {
        try {
            Files.write(editingFile, lines);
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(
                    Component.literal("§a✅ 已保存: " + editingFileName + " → 重载中..."), false
                );
                try {
                    Minecraft.getInstance().player.connection
                        .sendCommand("kubejs reload server_scripts");
                } catch (Exception ignored) {}
            }
        } catch (IOException e) {
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(
                    Component.literal("§c❌ 保存失败!"), false
                );
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (mode == Mode.BROWSE) {
            int max = Math.max(0, jsFiles.size() - VISIBLE);
            browseScroll = Math.max(0, Math.min(max, browseScroll - (int) delta));
        } else {
            int max = Math.max(0, lines.size() - (panelH - 70) / 12);
            editScroll = Math.max(0, Math.min(max, editScroll - (int) delta));
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
