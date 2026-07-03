package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.recipe.RecipeData;
import com.etzsro.kubejseditor.recipe.RecipeStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class RecipeEditorScreen extends Screen {

    enum RecipeType { SHAPED, SHAPELESS, FURNACE, BLASTING, SMOKING, STONECUTTER, SMITHING }

    private RecipeType recipeType = RecipeType.SHAPED;
    private boolean isShapeless = false;
    private boolean typeMenuOpen = false;
    private String removeOriginal = null;
    private Screen returnTo = null;

    public void setReturnTo(Screen s) { this.returnTo = s; } // 编辑现有配方时，要移除的原配方输出ID

    private final ItemStack[] inputSlots = new ItemStack[9];
    private ItemStack outputSlot = ItemStack.EMPTY;
    private ItemStack carried = ItemStack.EMPTY; // 手上拿的物品
    private int outputCount = 1;
    private int editingSlot = -1;

    private int guiLeft, guiTop;
    private static final int GUI_W = 220;
    private static final int GUI_H = 200;
    private static final int SLOT_SIZE = 18;

    private static final List<RecipeData> stagedRecipes = new ArrayList<>();

    public RecipeEditorScreen() {
        super(Component.literal("编辑配方"));
        for (int i = 0; i < 9; i++) inputSlots[i] = ItemStack.EMPTY;
    }

    public static int getStagedCount() { return stagedRecipes.size(); }

    /** 从现有配方创建编辑器（预填数据） */
    public static RecipeEditorScreen fromExisting(Recipe<?> recipe, String outputId) {
        RecipeEditorScreen editor = new RecipeEditorScreen();
        editor.removeOriginal = outputId;

        if (recipe instanceof net.minecraft.world.item.crafting.ShapedRecipe shaped) {
            editor.recipeType = RecipeType.SHAPED;
            editor.isShapeless = false;
            int w = shaped.getWidth();
            int h = shaped.getHeight();
            var ings = shaped.getIngredients();
            for (int r = 0; r < h && r < 3; r++)
                for (int c = 0; c < w && c < 3; c++) {
                    int idx = r * w + c;
                    if (idx < ings.size()) {
                        var items = ings.get(idx).getItems();
                        if (items.length > 0) editor.inputSlots[r * 3 + c] = items[0].copy();
                    }
                }
        } else if (recipe instanceof net.minecraft.world.item.crafting.ShapelessRecipe shapeless) {
            editor.recipeType = RecipeType.SHAPED;
            editor.isShapeless = true;
            var ingredients = shapeless.getIngredients();
            for (int i = 0; i < ingredients.size() && i < 9; i++) {
                var items = ingredients.get(i).getItems();
                if (items.length > 0) editor.inputSlots[i] = items[0].copy();
            }
        } else if (recipe instanceof net.minecraft.world.item.crafting.SmeltingRecipe smelt) {
            editor.recipeType = RecipeType.FURNACE;
            var items = smelt.getIngredients().get(0).getItems();
            if (items.length > 0) editor.inputSlots[0] = items[0].copy();
        } else if (recipe instanceof net.minecraft.world.item.crafting.BlastingRecipe blast) {
            editor.recipeType = RecipeType.BLASTING;
            var items = blast.getIngredients().get(0).getItems();
            if (items.length > 0) editor.inputSlots[0] = items[0].copy();
        } else if (recipe instanceof net.minecraft.world.item.crafting.SmokingRecipe smoke) {
            editor.recipeType = RecipeType.SMOKING;
            var items = smoke.getIngredients().get(0).getItems();
            if (items.length > 0) editor.inputSlots[0] = items[0].copy();
        } else if (recipe instanceof net.minecraft.world.item.crafting.StonecutterRecipe stone) {
            editor.recipeType = RecipeType.STONECUTTER;
            var items = stone.getIngredients().get(0).getItems();
            if (items.length > 0) editor.inputSlots[0] = items[0].copy();
        } else if (recipe instanceof net.minecraft.world.item.crafting.SmithingTransformRecipe smith) {
            editor.recipeType = RecipeType.SMITHING;
            var all = smith.getIngredients();
            if (all.size() > 1) {
                var base = all.get(1).getItems();
                if (base.length > 0) editor.inputSlots[0] = base[0].copy();
            }
            if (all.size() > 2) {
                var add = all.get(2).getItems();
                if (add.length > 0) editor.inputSlots[1] = add[0].copy();
            }
        }

        // 输出
        editor.outputSlot = recipe.getResultItem(Minecraft.getInstance().level.registryAccess()).copy();
        editor.outputCount = editor.outputSlot.getCount();
        return editor;
    }

    @Override
    protected void init() {
        guiLeft = (width - GUI_W) / 2;
        guiTop = (height - GUI_H) / 2;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        g.fill(guiLeft, guiTop, guiLeft + GUI_W, guiTop + GUI_H, 0xDD222222);
        g.renderOutline(guiLeft, guiTop, GUI_W, GUI_H, 0xFFFFFFFF);

        int x = guiLeft + 8;
        int y = guiTop + 8;

        // === 有序/无序切换（工作台模式时显示） ===
        if (recipeType == RecipeType.SHAPED || recipeType == RecipeType.SHAPELESS) {
            renderToggle(g, x, y, "≡ 有序", !isShapeless);
            renderToggle(g, x + 56, y, "≈ 无序", isShapeless);
        } else {
            g.drawString(font, "§8输入:", x, y + 3, 0x666666);
        }
        y += 18;

        // === 类型下拉 ===
        String[] typeNames = {"工作台", "熔炉", "高炉", "烟熏炉", "切石机", "锻造台"};
        RecipeType[] typeVals = {RecipeType.SHAPED, RecipeType.FURNACE, RecipeType.BLASTING,
            RecipeType.SMOKING, RecipeType.STONECUTTER, RecipeType.SMITHING};
        int btnW = 72;
        boolean btnHov = mx >= x && mx <= x + btnW && my >= y && my <= y + 16;
        g.fill(x, y, x + btnW, y + 16, btnHov ? 0xFF555555 : 0xFF444444);
        String curName = switch (recipeType) {
            case SHAPED, SHAPELESS -> "工作台"; case FURNACE -> "熔炉"; case BLASTING -> "高炉";
            case SMOKING -> "烟熏炉"; case STONECUTTER -> "切石机"; case SMITHING -> "锻造台";};
        g.drawCenteredString(font, curName + " ▼", x + btnW / 2, y + 3, 0xFFFFFF);

        if (typeMenuOpen) {
            int mw = 72, mh = typeNames.length * 15 + 4;
            g.fill(x, y + 18, x + mw, y + 18 + mh, 0xEE333333);
            g.renderOutline(x, y + 18, mw, mh, 0xFF888888);
            int iy = y + 20;
            for (int i = 0; i < typeNames.length; i++) {
                boolean hov = mx >= x + 2 && mx <= x + mw - 2 && my >= iy && my <= iy + 14;
                if (hov) g.fill(x + 2, iy, x + mw - 2, iy + 14, 0x44FFFFFF);
                g.drawString(font, (recipeType == typeVals[i] ? "§e> " : "  ") + typeNames[i],
                    x + 4, iy + 1, recipeType == typeVals[i] ? 0xFFFF00 : 0xCCCCCC);
                iy += 15;
            }
        }
        y += 20;

        // === 输入 + 输出（箭头连接，整体居中） ===
        if (recipeType == RecipeType.SHAPED || recipeType == RecipeType.SHAPELESS) {
            int blockW = 3 * (SLOT_SIZE + 2) + 22 + SLOT_SIZE; // 3x3 + 箭头 + 输出
            int cx = guiLeft + (GUI_W - blockW) / 2;
            if (isShapeless) renderShapelessSlots(g, cx, y, mx, my);
            else renderShapedSlots(g, cx, y, mx, my);
            int arrowX = cx + 3 * (SLOT_SIZE + 2) + 4;
            int slotMidY = y + SLOT_SIZE + 2;
            g.drawString(font, "→", arrowX, slotMidY + 3, 0xFFAA00);
            renderSlot(g, arrowX + 14, slotMidY, outputSlot, 9, mx, my, outputCount);
        } else if (recipeType == RecipeType.SMITHING) {
            int blockW = 100 + 22 + SLOT_SIZE;
            int cx = guiLeft + (GUI_W - blockW) / 2;
            renderSmithingSlots(g, cx, y, mx, my);
            int arrowX = cx + 100;
            g.drawString(font, "→", arrowX, y + 3, 0xFFAA00);
            renderSlot(g, arrowX + 14, y, outputSlot, 9, mx, my, outputCount);
        } else {
            int blockW = SLOT_SIZE + 6 + 14 + SLOT_SIZE;
            int cx = guiLeft + (GUI_W - blockW) / 2;
            renderSingleSlot(g, cx, y + 10, 0, mx, my);
            int arrowX = cx + SLOT_SIZE + 2;
            g.drawString(font, "→", arrowX, y + 12, 0xFFAA00);
            renderSlot(g, arrowX + 14, y + 10, outputSlot, 9, mx, my, outputCount);
        }

        // === 底部 ===
        int btnY = guiTop + GUI_H - 24;
        renderButton(g, guiLeft + 8, btnY, 50, "💾 保存", false);
        renderButton(g, guiLeft + 62, btnY, 50, "📥 暂存", false);
        renderButton(g, guiLeft + 116, btnY, 44, "🗑 清空", false);
        renderButton(g, guiLeft + 164, btnY, 48, "✕ 退出", true);

        // 手上物品
        if (!carried.isEmpty()) {
            g.renderItem(carried, mx - 8, my - 8);
            g.renderItemDecorations(font, carried, mx - 8, my - 8);
        }

        // 垃圾桶（右下角）
        int trashX = guiLeft + GUI_W - 24;
        int trashY = guiTop + GUI_H - 42;
        boolean trashHov = mx >= trashX && mx <= trashX + 16 && my >= trashY && my <= trashY + 16;
        g.fill(trashX, trashY, trashX + 16, trashY + 16, trashHov ? 0xFF884444 : 0xFF443333);
        g.drawCenteredString(font, "🗑", trashX + 8, trashY + 2, 0xFFAAAA);
        if (!carried.isEmpty())
            g.drawString(font, "§7§o点此丢弃", trashX - 50, trashY + 3, 0x555555);
    }

    private void renderShapedSlots(GuiGraphics g, int x, int y, int mx, int my) {
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                renderSlot(g, x + col * (SLOT_SIZE + 2), y + row * (SLOT_SIZE + 2), inputSlots[idx], idx, mx, my, 0);
            }
    }

    private void renderShapelessSlots(GuiGraphics g, int x, int y, int mx, int my) {
        for (int i = 0; i < 9; i++) {
            int row = i / 3, col = i % 3;
            renderSlot(g, x + col * (SLOT_SIZE + 2), y + row * (SLOT_SIZE + 2), inputSlots[i], i, mx, my, 0);
        }
    }

    private void renderSmithingSlots(GuiGraphics g, int x, int y, int mx, int my) {
        g.drawString(font, "基底:", x, y + 4, 0xAAAAAA);
        renderSlot(g, x + 28, y, inputSlots[0], 0, mx, my, 0);
        g.drawString(font, "材料:", x + 50, y + 4, 0xAAAAAA);
        renderSlot(g, x + 78, y, inputSlots[1], 1, mx, my, 0);
    }

    private void renderSingleSlot(GuiGraphics g, int x, int y, int idx, int mx, int my) {
        renderSlot(g, x, y, inputSlots[idx], idx, mx, my, 0);
    }

    private void renderSlot(GuiGraphics g, int sx, int sy, ItemStack st, int si, int mx, int my, int cntOvr) {
        boolean hov = mx >= sx && mx <= sx + SLOT_SIZE && my >= sy && my <= sy + SLOT_SIZE;
        g.fill(sx, sy, sx + SLOT_SIZE, sy + SLOT_SIZE, hov ? 0xFF888888 : 0xFF444444);
        if (!st.isEmpty()) {
            g.renderItem(st, sx + 1, sy + 1);
            int cnt = cntOvr > 0 ? cntOvr : st.getCount();
            if (cnt > 1) g.renderItemDecorations(font, st, sx + 1, sy + 1);
        }
    }

    private void renderToggle(GuiGraphics g, int x, int y, String label, boolean active) {
        g.fill(x, y, x + 52, y + 16, active ? 0xFF444466 : 0xFF333355);
        g.renderOutline(x, y, 52, 16, active ? 0xFF6666AA : 0xFF444466);
        g.drawCenteredString(font, label, x + 26, y + 5, active ? 0xFFFFFF : 0x888888);
    }

    private void renderButton(GuiGraphics g, int x, int y, int w, String t, boolean red) {
        int bg = red ? 0xFF333355 : 0xFF333355;
        int outline = red ? 0xFF884444 : 0xFF6666AA;
        g.fill(x, y, x + w, y + 16, bg);
        g.renderOutline(x, y, w, 16, outline);
        g.drawCenteredString(font, t, x + w / 2, y + 4, 0xFFFFFF);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int x = guiLeft + 8, y = guiTop + 8;
        int imx = (int) mx, imy = (int) my;

        // 有序/无序切换
        if ((recipeType == RecipeType.SHAPED || recipeType == RecipeType.SHAPELESS)
            && imy >= y && imy <= y + 16) {
            if (imx >= x && imx <= x + 52) { isShapeless = false; recipeType = RecipeType.SHAPED; return true; }
            if (imx >= x + 56 && imx <= x + 108) { isShapeless = true; recipeType = RecipeType.SHAPED; return true; }
        }

        // 类型下拉按钮
        y += 18;
        if (imy >= y && imy <= y + 16 && imx >= x && imx <= x + 72) { typeMenuOpen = !typeMenuOpen; return true; }

        // 下拉选项
        if (typeMenuOpen) {
            RecipeType[] tvs = {RecipeType.SHAPED, RecipeType.FURNACE, RecipeType.BLASTING,
                RecipeType.SMOKING, RecipeType.STONECUTTER, RecipeType.SMITHING};
            int iy2 = y + 20;
            for (RecipeType tv : tvs) {
                if (imy >= iy2 && imy <= iy2 + 14 && imx >= x && imx <= x + 72) {
                    recipeType = tv; isShapeless = false; typeMenuOpen = false; return true;
                }
                iy2 += 15;
            }
            typeMenuOpen = false; return true;
        }

        // 输入格子（居中）
        int slotY = guiTop + 46; // 与渲染 y 值对齐
        if (recipeType == RecipeType.SHAPED || recipeType == RecipeType.SHAPELESS) {
            int blockW = 3 * (SLOT_SIZE + 2) + 22 + SLOT_SIZE;
            int cx = guiLeft + (GUI_W - blockW) / 2;
            int maxSlots = (recipeType == RecipeType.SMITHING) ? 2 : 9;
            for (int r = 0; r < 3; r++)
                for (int c = 0; c < 3; c++) {
                    int sx = cx + c * (SLOT_SIZE + 2), sy = slotY + r * (SLOT_SIZE + 2);
                    if (imx >= sx && imx <= sx + SLOT_SIZE && imy >= sy && imy <= sy + SLOT_SIZE) {
                        int idx = r * 3 + c;
                        handleSlotClick(idx, button);
                        return true;
                    }
                }
            // 输出
            int outX2 = cx + 3 * (SLOT_SIZE + 2) + 18;
            if (imx >= outX2 && imx <= outX2 + SLOT_SIZE && imy >= slotY + SLOT_SIZE + 2 && imy <= slotY + SLOT_SIZE + 2 + SLOT_SIZE)
                { openItemSearch(9); return true; }
        } else if (recipeType == RecipeType.SMITHING) {
            int blockW = 100 + 22 + SLOT_SIZE;
            int cx = guiLeft + (GUI_W - blockW) / 2;
            int sx0 = cx + 28;
            if (imx >= sx0 && imx <= sx0 + SLOT_SIZE && imy >= slotY && imy <= slotY + SLOT_SIZE)
                { handleSlotClick(0, button); return true; }
            int sx1 = cx + 78;
            if (imx >= sx1 && imx <= sx1 + SLOT_SIZE && imy >= slotY && imy <= slotY + SLOT_SIZE)
                { handleSlotClick(1, button); return true; }
            int outX2 = cx + 114;
            if (imx >= outX2 && imx <= outX2 + SLOT_SIZE && imy >= slotY && imy <= slotY + SLOT_SIZE)
                { openItemSearch(9); return true; }
        } else {
            int blockW = SLOT_SIZE + 6 + 14 + SLOT_SIZE;
            int cx = guiLeft + (GUI_W - blockW) / 2;
            if (imx >= cx && imx <= cx + SLOT_SIZE && imy >= slotY + 10 && imy <= slotY + 10 + SLOT_SIZE)
                { handleSlotClick(0, button); return true; }
            int outX2 = cx + SLOT_SIZE + 16;
            if (imx >= outX2 && imx <= outX2 + SLOT_SIZE && imy >= slotY + 10 && imy <= slotY + 10 + SLOT_SIZE)
                { openItemSearch(9); return true; }
        }

        // 底部
        int btnY = guiTop + GUI_H - 24;
        if (imy >= btnY && imy <= btnY + 16) {
            if (imx >= guiLeft + 8 && imx <= guiLeft + 58) { saveRecipe(); return true; }
            if (imx >= guiLeft + 62 && imx <= guiLeft + 112) { stageRecipe(); return true; }
            if (imx >= guiLeft + 116 && imx <= guiLeft + 160) { clearAll(); return true; }
            if (imx >= guiLeft + 164 && imx <= guiLeft + 212) { closeEditor(); return true; }
        }

        // 垃圾桶
        int trashX = guiLeft + GUI_W - 24, trashY = guiTop + GUI_H - 42;
        if (imx >= trashX && imx <= trashX + 16 && imy >= trashY && imy <= trashY + 16) {
            carried = ItemStack.EMPTY;
            return true;
        }

        if (imx < guiLeft || imx > guiLeft + GUI_W || imy < guiTop || imy > guiTop + GUI_H)
            { onClose(); return true; }
        return true;
    }

    /** 格子点击处理 — 手上物品永不消耗（创造模式） */
    private void handleSlotClick(int slotIdx, int button) {
        if (slotIdx < 0 || slotIdx >= inputSlots.length) return;
        ItemStack slot = inputSlots[slotIdx];

        if (button == 0) { // 左键
            if (!carried.isEmpty()) {
                // 手上物品放置到格子，手上保留1个
                inputSlots[slotIdx] = carried.copy();
            } else if (!slot.isEmpty()) {
                // 拿起格子里已有的物品
                carried = slot.copyWithCount(1);
                inputSlots[slotIdx] = ItemStack.EMPTY;
            } else {
                openItemSearch(slotIdx);
            }
        } else if (button == 1) { // 右键
            if (!carried.isEmpty()) {
                inputSlots[slotIdx] = carried.copy();
            } else if (!slot.isEmpty()) {
                inputSlots[slotIdx] = ItemStack.EMPTY;
            }
        }
    }

    private void openItemSearch(int slotIdx) {
        editingSlot = slotIdx;
        Minecraft mc = Minecraft.getInstance();

        // 背包模式：选中的物品放到手上
        Consumer<ItemStack> onPickup = selected -> carried = selected;
        // 全部模式：直接填入格子
        Consumer<ItemStack> onFill = selected -> {
            if (editingSlot == 9) { outputSlot = selected; outputCount = selected.getCount(); }
            else if (editingSlot < inputSlots.length) inputSlots[editingSlot] = selected;
            editingSlot = -1;
        };

        mc.setScreen(new ItemSearchScreen(onFill, onPickup, () -> mc.setScreen(this)));
    }

    private void saveRecipe() {
        RecipeData d = buildRecipeData();
        if (d == null) { showMsg("§c请先填写配方"); return; }
        if (removeOriginal != null) d.removeOutput = removeOriginal;
        RecipeStorage.addRecipe(d);
        showMsg("§a✅ 已保存" + (removeOriginal != null ? "（已移除原配方）" : "") + " → 重载中...");
        reloadKubeJS();
    }

    private void stageRecipe() {
        RecipeData d = buildRecipeData();
        if (d == null) { showMsg("§c请先填写配方"); return; }
        stagedRecipes.add(d);
        showMsg("§e📥 已暂存 (" + stagedRecipes.size() + "个)");
        clearAll();
    }

    public static void commitStaged() {
        if (stagedRecipes.isEmpty()) return;
        RecipeStorage.addRecipes(new ArrayList<>(stagedRecipes));
        int n = stagedRecipes.size(); stagedRecipes.clear();
        showStaticMsg("§a✅ 已保存 " + n + " 个配方 → 重载中...");
        reloadKubeJS();
    }

    private RecipeData buildRecipeData() {
        if (outputSlot.isEmpty()) return null;
        String outId = BuiltInRegistries.ITEM.getKey(outputSlot.getItem()).toString();
        if (recipeType == RecipeType.SHAPED) {
            if (isShapeless) {
                List<String> in = new ArrayList<>();
                for (ItemStack s : inputSlots) if (!s.isEmpty()) in.add(BuiltInRegistries.ITEM.getKey(s.getItem()).toString());
                if (in.isEmpty()) return null;
                return RecipeData.shapeless(outId, outputCount, in);
            }
            return buildShaped(outId);
        }
        if (inputSlots[0].isEmpty()) return null;
        String inId = BuiltInRegistries.ITEM.getKey(inputSlots[0].getItem()).toString();
        return switch (recipeType) {
            case FURNACE -> RecipeData.furnace("smelting", inId, outId, outputCount, 200, 0.7f);
            case BLASTING -> RecipeData.furnace("blasting", inId, outId, outputCount, 100, 0.7f);
            case SMOKING -> RecipeData.furnace("smoking", inId, outId, outputCount, 100, 0.7f);
            case STONECUTTER -> RecipeData.stonecutting(inId, outId, outputCount);
            case SMITHING -> {
                if (inputSlots[1].isEmpty()) yield null;
                String addId = BuiltInRegistries.ITEM.getKey(inputSlots[1].getItem()).toString();
                yield RecipeData.smithing(inId, addId, outId, outputCount);
            }
            default -> null;
        };
    }

    private RecipeData buildShaped(String outId) {
        int mr = 3, Mxr = -1, mc = 3, Mxc = -1;
        for (int r = 0; r < 3; r++) for (int c = 0; c < 3; c++) {
            if (!inputSlots[r * 3 + c].isEmpty()) {
                if (r < mr) mr = r; if (r > Mxr) Mxr = r;
                if (c < mc) mc = c; if (c > Mxc) Mxc = c;
            }
        }
        if (Mxr < 0) return null;
        List<String> pat = new ArrayList<>(); Map<String, String> keys = new LinkedHashMap<>(); char kc = 'A';
        for (int r = mr; r <= Mxr; r++) {
            StringBuilder row = new StringBuilder();
            for (int c = mc; c <= Mxc; c++) {
                ItemStack s = inputSlots[r * 3 + c];
                if (s.isEmpty()) { row.append(' '); continue; }
                String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString();
                char ek = findKey(keys, id);
                if (ek != 0) row.append(ek);
                else { char nk = kc++; keys.put(String.valueOf(nk), id); row.append(nk); }
            }
            pat.add(row.toString());
        }
        return RecipeData.shaped(outId, outputCount, pat, keys);
    }

    private char findKey(Map<String, String> keys, String id) {
        for (var e : keys.entrySet()) if (e.getValue().equals(id)) return e.getKey().charAt(0);
        return 0;
    }

    private void clearAll() {
        for (int i = 0; i < 9; i++) inputSlots[i] = ItemStack.EMPTY;
        outputSlot = ItemStack.EMPTY; outputCount = 1;
    }

    private void showMsg(String m) { var p = Minecraft.getInstance().player; if (p != null) p.displayClientMessage(Component.literal(m), false); }
    private static void showStaticMsg(String m) { var p = Minecraft.getInstance().player; if (p != null) p.displayClientMessage(Component.literal(m), false); }
    private static void reloadKubeJS() { var p = Minecraft.getInstance().player; if (p != null) try { p.connection.sendCommand("kubejs reload server_scripts"); } catch (Exception ignored) {} }

    @Override public boolean keyPressed(int k, int s, int m) {
        if (k == 256) { closeEditor(); return true; }
        if (k == 257 && (m & 2) != 0) { commitStaged(); return true; }
        return super.keyPressed(k, s, m);
    }

    private void closeEditor() {
        if (returnTo != null) minecraft.setScreen(returnTo);
        else onClose();
    }
    @Override public boolean isPauseScreen() { return false; }
}
