package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.recipe.RecipeData;
import com.etzsro.kubejseditor.recipe.RecipeStorage;
import com.etzsro.kubejseditor.gui.RecipeEditorScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class RecipeListScreen extends Screen {

    private List<RecipeData> recipes = new ArrayList<>();
    private int scrollOffset = 0;
    private RecipeData selectedRecipe = null;
    private boolean confirmClear = false;
    private boolean confirmSingleDelete = false;
    private int deletingIdx = -1;
    private Screen parentScreen = null;
    private static final int ITEM_H = 28;

    public RecipeListScreen() {
        super(Component.literal("已保存配方"));
        refresh();
    }

    public RecipeListScreen(Screen parent) {
        this();
        this.parentScreen = parent;
    }

    private void refresh() {
        recipes = RecipeStorage.loadRecipes();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);

        if (selectedRecipe != null) {
            renderDetail(g, mx, my);
        } else {
            renderList(g, mx, my);
        }
    }

    // ==================== 列表视图 ====================

    private void renderList(GuiGraphics g, int mx, int my) {
        int panelW = width * 3 / 4;
        int panelH = height * 3 / 4;
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE1E1E1E);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFFFFFFFF);

        int x = panelX + 8;
        int y = panelY + 6;
        g.drawString(font, "§l📋 已保存配方 (" + recipes.size() + ")", x, y, 0xFFE090);
        y += 18;
        g.fill(panelX + 4, y, panelX + panelW - 4, y + 1, 0xFF555555);
        y += 6;

        if (recipes.isEmpty()) {
            g.drawString(font, "§7(暂无配方)", x, y, 0x888888);
        }

        int visible = (panelH - 66) / ITEM_H;
        for (int i = 0; i < visible; i++) {
            int idx = scrollOffset + i;
            if (idx >= recipes.size()) break;

            RecipeData r = recipes.get(idx);
            int iy = y + i * ITEM_H;
            boolean hovered = mx >= x && mx <= panelX + panelW - 56 && my >= iy && my <= iy + ITEM_H - 2;
            if (hovered) g.fill(x, iy, panelX + panelW - 56, iy + ITEM_H - 2, 0x33FFFFFF);

            // 物品图标
            String[] parts = r.output.split(":", 2);
            Item item = parts.length == 2
                ? BuiltInRegistries.ITEM.get(new ResourceLocation(parts[0], parts[1]))
                : null;
            if (item != null) g.renderItem(new ItemStack(item), x + 2, iy + 4);

            String typeLabel = switch (r.type) {
                case "shaped" -> "有序"; case "shapeless" -> "无序";
                case "smelting" -> "熔炉"; case "blasting" -> "高炉";
                case "smoking" -> "烟熏"; case "stonecutting" -> "切石";
                default -> r.type;
            };
            String outName = r.output + (r.outputCount > 1 ? " x" + r.outputCount : "");
            g.drawString(font, "§7[" + typeLabel + "] §f" + outName, x + 24, iy + 3, 0xFFFFFF);
            g.drawString(font, "§7" + getInputSummary(r), x + 24, iy + 15, 0x888888);

            // 删除按钮（两步确认）
            int delX = panelX + panelW - 56;
            boolean dh = mx >= delX && mx <= delX + 40 && my >= iy && my <= iy + ITEM_H - 2;
            if (confirmSingleDelete && deletingIdx == idx) {
                g.fill(delX, iy + 2, delX + 40, iy + ITEM_H - 4, dh ? 0xFFCC3333 : 0xFF662222);
                g.renderOutline(delX, iy + 2, 40, ITEM_H - 4, 0xFF884444);
                g.drawCenteredString(font, "§c⚠确认?", delX + 20, iy + 5, 0xFFAAAA);
            } else {
                g.fill(delX, iy + 2, delX + 40, iy + ITEM_H - 4, dh ? 0xFF553333 : 0xFF333333);
                g.renderOutline(delX, iy + 2, 40, ITEM_H - 4, 0xFF444444);
                g.drawCenteredString(font, "§7✕", delX + 20, iy + 5, 0xAAAAAA);
            }
        }

        int btmY = panelY + panelH - 16;
        int midX = panelX + panelW / 2;
        if (recipes.size() > visible)
            g.drawCenteredString(font, "§7" + (scrollOffset + visible) + "/" + recipes.size(),
                panelX + panelW / 2, btmY - 12, 0x666666);

        int staged = RecipeEditorScreen.getStagedCount();
        // 底部按钮行
        if (confirmClear) {
            // 遮罩+弹窗
            g.fill(0, 0, width, height, 0x88000000);
            int pw = 220, ph = 55, px = (width - pw) / 2, py = (height - ph) / 2;
            g.fill(px, py, px + pw, py + ph, 0xEE1A1A2E);
            g.renderOutline(px, py, pw, ph, 0xFF884444);
            g.drawCenteredString(font, "§c⚠ 确认删除全部 " + recipes.size() + " 个配方？", px + pw / 2, py + 10, 0xFFAAAA);
            // [确认] 按钮
            boolean hovY = mouseIn(mx, my, px + 30, py + 30, 60, 16);
            g.fill(px + 30, py + 30, px + 90, py + 46, hovY ? 0xFF883333 : 0xFF663333);
            g.renderOutline(px + 30, py + 30, 60, 16, 0xFFAA4444);
            g.drawCenteredString(font, "确认删除", px + 60, py + 32, 0xFFFFFF);
            // [取消] 按钮
            boolean hovN = mouseIn(mx, my, px + 120, py + 30, 70, 16);
            g.fill(px + 120, py + 30, px + 190, py + 46, hovN ? 0xFF555577 : 0xFF333355);
            g.renderOutline(px + 120, py + 30, 70, 16, 0xFF6666AA);
            g.drawCenteredString(font, "取消", px + 155, py + 32, 0xFFFFFF);
        }

        // 清空按钮
        int clearX = panelX + 10, clearW = 70, clearY = btmY - 16;
        boolean hovC = mx >= clearX && mx <= clearX + clearW && my >= clearY && my <= clearY + 14;
        g.fill(clearX, clearY, clearX + clearW, clearY + 14, hovC ? 0xFF553333 : 0xFF333355);
        g.renderOutline(clearX, clearY, clearW, 14, 0xFF884444);
        g.drawCenteredString(font, "🗑 清空全部", clearX + clearW / 2, clearY + 1, 0xCC8888);

        if (staged > 0) {
            g.drawCenteredString(font, "§e📥" + staged + "个暂存待提交  §a[点击提交]  §7ESC返回",
                panelX + panelW / 2, btmY, 0xAAAAAA);
        } else {
            g.drawCenteredString(font, "§7点击查看详情  §c清空全部  §7ESC返回",
                panelX + panelW / 2, btmY, 0xAAAAAA);
        }
    }

    // ==================== 详情视图 ====================

    private void renderDetail(GuiGraphics g, int mx, int my) {
        RecipeData r = selectedRecipe;
        int panelW = 300;
        int panelH = 220;
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;

        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE1E1E1E);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFFFFFFFF);

        int x = panelX + 12;
        int y = panelY + 8;

        // 输出
        g.drawString(font, "§l输出物品", x, y, 0xFFE090);
        y += 14;
        String[] parts = r.output.split(":", 2);
        Item outItem = parts.length == 2
            ? BuiltInRegistries.ITEM.get(new ResourceLocation(parts[0], parts[1])) : null;
        if (outItem != null) {
            g.renderItem(new ItemStack(outItem), x, y);
            g.drawString(font, "§f" + r.output + (r.outputCount > 1 ? " §e x" + r.outputCount : ""),
                x + 22, y + 4, 0xFFFFFF);
        }
        y += 26;

        // 类型
        String typeLabel = switch (r.type) {
            case "shaped" -> "有序合成 (3×3)";
            case "shapeless" -> "无序合成";
            case "smelting" -> "熔炉烧炼";
            case "blasting" -> "高炉烧炼";
            case "smoking" -> "烟熏炉";
            case "stonecutting" -> "切石机";
            default -> r.type;
        };
        g.drawString(font, "§7类型: §f" + typeLabel, x, y, 0xAAAAAA);
        y += 16;

        // 输入物品
        g.drawString(font, "§l输入物品", x, y, 0xFFE090);
        y += 14;

        if (r.type.equals("shaped") && r.pattern != null && r.keys != null) {
            // 3×3 格子展示
            renderShapedGrid(g, panelX + 12, y, r, mx, my);
        } else {
            List<ItemStack> inputs = getInputStacks(r);
            for (ItemStack stack : inputs) {
                g.renderItem(stack, x, y);
                String name = stack.getHoverName().getString();
                g.drawString(font, "§f" + name, x + 22, y + 4, 0xFFFFFF);
                y += 20;
            }
        }
        y = panelY + panelH - 32;

        // 底部按钮
        int btnY = panelY + panelH - 26;
        // 删除 / 确认删除
        int delW = 80, backW = 60;
        boolean delHover = mx >= panelX + 12 && mx <= panelX + 12 + delW && my >= btnY && my <= btnY + 18;
        if (confirmSingleDelete) {
            g.fill(panelX + 12, btnY, panelX + 12 + delW + 40, btnY + 18,
                delHover ? 0xFFCC3333 : 0xFF883333);
            g.renderOutline(panelX + 12, btnY, delW + 40, 18, 0xFF884444);
            g.drawCenteredString(font, "⚠ 确认删除", panelX + 12 + (delW + 40) / 2, btnY + 3, 0xFFFFFF);
            g.drawCenteredString(font, "§7§o删除后输入 /kubejs reload 刷新",
                panelX + panelW / 2, btnY - 10, 0x666666);
        } else {
            g.fill(panelX + 12, btnY, panelX + 12 + delW, btnY + 18,
                delHover ? 0xFF555577 : 0xFF333355);
            g.renderOutline(panelX + 12, btnY, delW, 18, 0xFF884444);
            g.drawCenteredString(font, "🗑 删除", panelX + 12 + delW / 2, btnY + 3, 0xFFFFFF);
        }

        // 返回
        g.fill(panelX + panelW - backW - 12, btnY, panelX + panelW - 12, btnY + 18,
            (mx >= panelX + panelW - backW - 12 && mx <= panelX + panelW - 12 && my >= btnY && my <= btnY + 18)
            ? 0xFF555577 : 0xFF333355);
        g.renderOutline(panelX + panelW - backW - 12, btnY, backW, 18, 0xFF6666AA);
        g.drawCenteredString(font, "✕ 返回", panelX + panelW - backW / 2 - 12, btnY + 3, 0xFFFFFF);
    }

    private void renderShapedGrid(GuiGraphics g, int gx, int gy, RecipeData r, int mx, int my) {
        int size = 18;
        // 计算有效区域
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int row = 0; row < r.pattern.size(); row++) {
            String line = r.pattern.get(row);
            for (int col = 0; col < line.length(); col++) {
                if (line.charAt(col) != ' ') {
                    if (row < minR) minR = row;
                    if (row > maxR) maxR = row;
                    if (col < minC) minC = col;
                    if (col > maxC) maxC = col;
                }
            }
        }
        for (int row = minR; row <= maxR; row++) {
            String line = r.pattern.get(row);
            for (int col = minC; col <= maxC; col++) {
                int sx = gx + (col - minC) * (size + 2);
                int sy = gy + (row - minR) * (size + 2);
                g.fill(sx, sy, sx + size, sy + size, 0xFF444444);
                char key = col < line.length() ? line.charAt(col) : ' ';
                if (key != ' ') {
                    String id = r.keys.get(String.valueOf(key));
                    if (id != null) {
                        String[] parts = id.split(":", 2);
                        Item item = parts.length == 2
                            ? BuiltInRegistries.ITEM.get(new ResourceLocation(parts[0], parts[1]))
                            : null;
                        if (item != null) g.renderItem(new ItemStack(item), sx + 1, sy + 1);
                    }
                }
            }
        }
    }

    private List<ItemStack> getInputStacks(RecipeData r) {
        List<ItemStack> list = new ArrayList<>();
        if (r.type.equals("shaped") || r.type.equals("shapeless")) {
            if (r.keys != null) {
                for (String id : r.keys.values()) {
                    String[] p = id.split(":", 2);
                    Item item = p.length == 2 ? BuiltInRegistries.ITEM.get(new ResourceLocation(p[0], p[1])) : null;
                    if (item != null) list.add(new ItemStack(item));
                }
            }
            if (r.inputs != null) {
                for (String id : r.inputs) {
                    String[] p = id.split(":", 2);
                    Item item = p.length == 2 ? BuiltInRegistries.ITEM.get(new ResourceLocation(p[0], p[1])) : null;
                    if (item != null) {
                        // 合并统计
                        boolean found = false;
                        for (ItemStack s : list) {
                            if (s.getItem() == item) { s.grow(1); found = true; break; }
                        }
                        if (!found) list.add(new ItemStack(item));
                    }
                }
            }
        } else {
            if (r.input != null) {
                String[] p = r.input.split(":", 2);
                Item item = p.length == 2 ? BuiltInRegistries.ITEM.get(new ResourceLocation(p[0], p[1])) : null;
                if (item != null) list.add(new ItemStack(item));
            }
        }
        return list;
    }

    // ==================== 交互 ====================

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int panelW = selectedRecipe != null ? 300 : width * 3 / 4;
        int panelH = selectedRecipe != null ? 220 : height * 3 / 4;
        int panelX = (width - panelW) / 2;
        int panelY = (height - panelH) / 2;
        int ix = (int) mx, iy = (int) my;

        if (selectedRecipe != null) {
            // 详情视图
            int btnY = panelY + panelH - 26;
            if (iy >= btnY && iy <= btnY + 18) {
                // 删除按钮（含确认）
                int delRight = confirmSingleDelete ? panelX + 132 : panelX + 92;
                if (ix >= panelX + 12 && ix <= delRight) {
                    if (confirmSingleDelete) {
                        deleteRecipe(selectedRecipe);
                        selectedRecipe = null;
                        confirmSingleDelete = false;
                        refresh();
                    } else {
                        confirmSingleDelete = true;
                    }
                    return true;
                }
                // 返回按钮
                if (ix >= panelX + panelW - 72 && ix <= panelX + panelW - 12) {
                    selectedRecipe = null;
                    confirmSingleDelete = false;
                    return true;
                }
            }
            if (ix < panelX || ix > panelX + panelW || iy < panelY || iy > panelY + panelH) {
                selectedRecipe = null;
                confirmSingleDelete = false;
                return true;
            }
            return true;
        }

        // 列表视图
        int x = panelX + 8;
        int y = panelY + 30;
        int visible = (panelH - 66) / ITEM_H;

        // 底部按钮
        int btmY = panelY + panelH - 18;
        int midX = panelX + panelW / 2;
        int staged = RecipeEditorScreen.getStagedCount();
        // 弹窗确认/取消
        if (confirmClear) {
            int pw = 220, py = (height - 55) / 2, px = (width - pw) / 2;
            if (iy >= py + 30 && iy <= py + 46) {
                if (ix >= px + 30 && ix <= px + 90) { // 确认
                    RecipeStorage.clearAll(); confirmClear = false; refresh();
                } else if (ix >= px + 120 && ix <= px + 190) { // 取消
                    confirmClear = false;
                }
            }
            return true; // 弹窗时拦截所有点击
        }

        // 点击清空按钮 → 弹窗
        int clearX = panelX + 10, clearW = 70, clearY2 = panelY + panelH - 34;
        if (iy >= clearY2 && iy <= clearY2 + 14 && ix >= clearX && ix <= clearX + clearW) {
            confirmClear = true;
            return true;
        }

        // 提交暂存
        if (!confirmClear && staged > 0 && iy >= btmY - 14 && iy <= btmY && ix >= midX - 60 && ix <= midX + 60) {
            RecipeEditorScreen.commitStaged();
            refresh();
            return true;
        }

        for (int i = 0; i < visible; i++) {
            int idx = scrollOffset + i;
            if (idx >= recipes.size()) break;
            int iy2 = y + i * ITEM_H;

            // 快速删除（确认）
            int delX = panelX + panelW - 56;
            if (ix >= delX && ix <= delX + 40 && iy >= iy2 && iy <= iy2 + ITEM_H - 2) {
                if (confirmSingleDelete && deletingIdx == idx) {
                    deleteRecipe(recipes.get(idx));
                    confirmSingleDelete = false;
                    deletingIdx = -1;
                    refresh();
                } else {
                    confirmSingleDelete = true;
                    deletingIdx = idx;
                }
                return true;
            }
            // 点击行 → 详情
            if (ix >= x && ix <= panelX + panelW - 60 && iy >= iy2 && iy <= iy2 + ITEM_H - 2) {
                selectedRecipe = recipes.get(idx);
                confirmSingleDelete = false;
                return true;
            }
        }

        onClose();
        return true;
    }

    private void deleteRecipe(RecipeData r) {
        List<RecipeData> all = RecipeStorage.loadRecipes();
        all.removeIf(e -> e.output.equals(r.output) && e.type.equals(r.type));
        RecipeStorage.saveRecipes(all);
    }

    private String getInputSummary(RecipeData r) {
        return switch (r.type) {
            case "shaped", "shapeless" -> {
                if (r.inputs != null) yield String.join(", ", r.inputs);
                if (r.keys != null) yield String.join(", ", r.keys.values());
                yield "?";
            }
            default -> r.input != null ? r.input : "?";
        };
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        if (selectedRecipe != null) return true;
        int visible = (height * 3 / 4 - 66) / ITEM_H;
        int max = Math.max(0, recipes.size() - visible);
        scrollOffset = Math.max(0, Math.min(max, scrollOffset - (int) delta));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            if (selectedRecipe != null) { selectedRecipe = null; return true; }
            if (parentScreen != null) { minecraft.setScreen(parentScreen); return true; }
            onClose(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private boolean mouseIn(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
}
