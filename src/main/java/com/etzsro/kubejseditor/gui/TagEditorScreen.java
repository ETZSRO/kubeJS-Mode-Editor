package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.tag.TagStorage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.TagKey;

import java.util.ArrayList;
import java.util.List;

public class TagEditorScreen extends Screen {

    private EditBox itemInput;
    private EditBox tagInput;
    private List<TagStorage.TagEntry> customTags = new ArrayList<>();
    private List<String> existingTags = new ArrayList<>();
    private String currentItemId = "";
    private int scrollOffset = 0;
    private String statusMsg = "";
    private String pendingItemId = null;

    public TagEditorScreen() {
        super(Component.literal("标签编辑器"));
    }

    public void prefillItem(String itemId) {
        this.pendingItemId = itemId;
    }

    private void refresh() {
        customTags = TagStorage.loadAll();
        if (!currentItemId.isEmpty()) loadExistingTags();
    }

    private void loadExistingTags() {
        existingTags.clear();
        if (Minecraft.getInstance().level == null) return;
        ResourceLocation rl = ResourceLocation.tryParse(currentItemId);
        if (rl == null) return;
        Item item = BuiltInRegistries.ITEM.get(rl);
        var registry = Minecraft.getInstance().level.registryAccess().registryOrThrow(Registries.ITEM);
        registry.getTags().forEach(pair -> {
            if (pair.getSecond().contains(item.builtInRegistryHolder())) {
                existingTags.add(pair.getFirst().location().toString());
            }
        });
    }

    @Override
    protected void init() {
        itemInput = new EditBox(font, width / 2 - 200, 30, 180, 18, Component.literal("物品ID"));
        itemInput.setMaxLength(100);
        addRenderableWidget(itemInput);
        if (pendingItemId != null) {
            itemInput.setValue(pendingItemId);
            currentItemId = pendingItemId;
            pendingItemId = null;
            refresh();
        }

        tagInput = new EditBox(font, width / 2 + 10, 30, 140, 18, Component.literal("标签ID"));
        tagInput.setMaxLength(100);
        addRenderableWidget(tagInput);

        setFocused(itemInput);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);

        int panelW = width * 3 / 4, panelH = height * 3 / 4;
        int panelX = (width - panelW) / 2, panelY = (height - panelH) / 2;
        g.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0xEE1A1A2E);
        g.renderOutline(panelX, panelY, panelW, panelH, 0xFF6666AA);

        g.drawString(font, "§l🏷 标签编辑器", panelX + 8, panelY + 6, 0xFFE090);
        g.drawString(font, "§7物品ID:", width / 2 - 200, 18, 0xAAAAAA);
        g.drawString(font, "§7标签ID:", width / 2 + 10, 18, 0xAAAAAA);

        super.render(g, mx, my, partial);

        // 添加按钮
        int btnX = width / 2 + 155, btnY = 30;
        boolean hov = mx >= btnX && mx <= btnX + 50 && my >= btnY && my <= btnY + 18;
        g.fill(btnX, btnY, btnX + 50, btnY + 18, hov ? 0xFF555577 : 0xFF333355);
        g.renderOutline(btnX, btnY, 50, 18, 0xFF6666AA);
        g.drawCenteredString(font, "添加", btnX + 25, btnY + 4, 0xFFFFFF);

        // 查找按钮
        int findX = width / 2 + 210;
        boolean fHov = mx >= findX && mx <= findX + 50 && my >= btnY && my <= btnY + 18;
        g.fill(findX, btnY, findX + 50, btnY + 18, fHov ? 0xFF555577 : 0xFF333355);
        g.renderOutline(findX, btnY, 50, 18, 0xFF6666AA);
        g.drawCenteredString(font, "查找", findX + 25, btnY + 4, 0xFFFFFF);

        if (!statusMsg.isEmpty())
            g.drawCenteredString(font, statusMsg, width / 2, 56, 0xFFAA44);

        // 列表
        int listY = 72, itemH = 20;
        int visible = (panelY + panelH - listY - 40) / itemH;
        int total = existingTags.size() + customTags.size();

        for (int i = 0; i < visible; i++) {
            int idx = scrollOffset + i;
            if (idx >= total) break;
            int iy = listY + i * itemH;
            int delX = panelX + panelW - 30;

            if (idx < existingTags.size()) {
                String tag = existingTags.get(idx);
                g.drawString(font, "§c● §7" + tag, panelX + 8, iy + 4, 0x888888);
                boolean dHov = mx >= delX && mx <= delX + 16 && my >= iy && my <= iy + itemH;
                g.fill(delX, iy + 2, delX + 16, iy + itemH - 2, dHov ? 0xFF884444 : 0xFF443333);
                g.renderOutline(delX, iy + 2, 16, itemH - 2, 0xFF884444);
                g.drawCenteredString(font, "✕", delX + 8, iy + 4, 0xAA6666);
            } else {
                var entry = customTags.get(idx - existingTags.size());
                g.drawString(font, "§a● §7" + entry.tagId + " §f← " + entry.itemId, panelX + 8, iy + 4, 0xCCCCCC);
                boolean dHov = mx >= delX && mx <= delX + 16 && my >= iy && my <= iy + itemH;
                g.fill(delX, iy + 2, delX + 16, iy + itemH - 2, dHov ? 0xFF884444 : 0xFF443333);
                g.renderOutline(delX, iy + 2, 16, itemH - 2, 0xFF884444);
                g.drawCenteredString(font, "✕", delX + 8, iy + 4, 0xAA6666);
            }
        }

        int btmY = panelY + panelH - 18;
        g.drawCenteredString(font, "§c清空全部  §7|  §eESC返回", panelX + panelW / 2, btmY, 0xAAAAAA);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int imx = (int) mx, imy = (int) my;

        // 添加按钮
        if (imy >= 30 && imy <= 48 && imx >= width / 2 + 155 && imx <= width / 2 + 205) {
            String tag = tagInput.getValue().trim();
            String item = itemInput.getValue().trim();
            if (!tag.isEmpty() && !item.isEmpty()) {
                TagStorage.addTag(tag, item);
                currentItemId = item;
                refresh();
                statusMsg = "§a✅ 已添加 " + tag;
            }
            return true;
        }

        // 查找按钮
        if (imy >= 30 && imy <= 48 && imx >= width / 2 + 210 && imx <= width / 2 + 260) {
            currentItemId = itemInput.getValue().trim();
            refresh();
            statusMsg = existingTags.isEmpty() ? "§7该物品无标签" : "§a找到 " + existingTags.size() + " 个标签";
            return true;
        }

        int panelW = width * 3 / 4, panelH = height * 3 / 4;
        int panelX = (width - panelW) / 2, panelY = (height - panelH) / 2;
        int listY = 72, itemH = 20;
        int visible = (panelY + panelH - listY - 40) / itemH;

        for (int i = 0; i < visible; i++) {
            int idx = scrollOffset + i;
            int iy = listY + i * itemH;
            int delX = panelX + panelW - 30;
            if (imx >= delX && imx <= delX + 16 && imy >= iy && imy <= iy + itemH) {
                if (idx < existingTags.size()) {
                    // 删除原标签 → 生成 remove JS
                    String tag = existingTags.get(idx);
                    TagStorage.removeTag(tag, currentItemId); // 生成 remove
                    statusMsg = "§c已移除: " + tag;
                } else if (idx - existingTags.size() < customTags.size()) {
                    var e = customTags.get(idx - existingTags.size());
                    TagStorage.removeTag(e.tagId, e.itemId);
                    statusMsg = "§c已删除: " + e.tagId;
                }
                refresh();
                return true;
            }
        }

        int btmY = panelY + panelH - 22;
        int midX = panelX + panelW / 2;
        if (imy >= btmY && imy <= btmY + 14 && imx >= midX - 40 && imx <= midX + 40) {
            TagStorage.clearAll();
            refresh();
            return true;
        }
        return false;
    }

    @Override public boolean keyPressed(int k, int s, int m) {
        if (k == 256) { onClose(); return true; }
        return super.keyPressed(k, s, m);
    }
    @Override public boolean mouseScrolled(double mx, double my, double delta) {
        int visible = (height * 3 / 4 - 72 - 40) / 20;
        int max = Math.max(0, existingTags.size() + customTags.size() - visible);
        scrollOffset = Math.max(0, Math.min(max, scrollOffset - (int) delta));
        return true;
    }
    @Override public boolean isPauseScreen() { return false; }
}
