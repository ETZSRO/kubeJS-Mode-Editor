package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.recipe.RecipeData;
import com.etzsro.kubejseditor.recipe.RecipeStorage;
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
    private static final int ITEM_H = 28;

    public RecipeListScreen() {
        super(Component.literal("已保存配方"));
        refresh();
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

            // 快速删除
            int delX = panelX + panelW - 56;
            boolean dh = mx >= delX && mx <= delX + 40 && my >= iy && my <= iy + ITEM_H - 2;
            g.fill(delX, iy + 2, delX + 40, iy + ITEM_H - 4, dh ? 0xFF884444 : 0xFF443333);
            g.drawCenteredString(font, "✕", delX + 20, iy + 5, 0xFFAAAA);
        }

        int btmY = panelY + panelH - 16;
        if (recipes.size() > visible)
            g.drawCenteredString(font, "§7" + (scrollOffset + visible) + "/" + recipes.size(),
                panelX + panelW / 2, btmY - 12, 0x666666);

        if (confirmClear) {
            g.drawCenteredString(font, "§c⚠ 确认清空全部配方？ §a[Y]确认  §7[N]取消",
                panelX + panelW / 2, btmY, 0xFFFFAA);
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
            g.drawCenteredString(font, "⚠ 确认删除", panelX + 12 + (delW + 40) / 2, btnY + 3, 0xFFFFFF);

            // tip
            g.drawCenteredString(font, "§7§o删除后输入 /kubejs reload 刷新",
                panelX + panelW / 2, btnY - 10, 0x666666);
        } else {
            g.fill(panelX + 12, btnY, panelX + 12 + delW, btnY + 18,
                delHover ? 0xFFAA3333 : 0xFF663333);
            g.drawCenteredString(font, "🗑 删除", panelX + 12 + delW / 2, btnY + 3, 0xFFFFFF);
        }

        // 返回
        g.fill(panelX + panelW - backW - 12, btnY, panelX + panelW - 12, btnY + 18,
            (mx >= panelX + panelW - backW - 12 && mx <= panelX + panelW - 12 && my >= btnY && my <= btnY + 18)
            ? 0xFF555555 : 0xFF333333);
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

        // 底部清空（含确认）
        int btmY = panelY + panelH - 18;
        int midX = panelX + panelW / 2;
        if (confirmClear && iy >= btmY - 14 && iy <= btmY && ix >= midX - 80 && ix <= midX + 80) {
            RecipeStorage.clearAll();
            confirmClear = false;
            refresh();
            return true;
        }
        if (iy >= btmY - 14 && iy <= btmY && ix >= midX - 40 && ix <= midX + 40) {
            if (!confirmClear) { confirmClear = true; return true; }
        }
        if (iy >= btmY - 14 && iy <= btmY && ix >= midX + 50 && ix <= midX + 100) {
            confirmClear = false;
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
            onClose(); return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
