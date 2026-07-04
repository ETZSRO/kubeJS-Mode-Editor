package com.etzsro.kubejseditor.gui;

import com.etzsro.kubejseditor.compat.PinInCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ItemSearchScreen extends Screen {

    // 回调：选中物品后调用
    private final Consumer<ItemStack> onFill;   // 全部模式：直接填入
    private final Consumer<ItemStack> onPickup; // 背包模式：放到手上
    private final Runnable onClose;
    private boolean quickSelect = false;

    // 状态
    private boolean showBackpack = false; // false=全部物品, true=背包
    private ItemStack selectedItem = null;
    private int selectedCount = 1;

    // 搜索
    private EditBox searchBox;
    private String lastSearch = "";
    private List<ItemStack> allItems;
    private List<ItemStack> filteredItems = new ArrayList<>();
    private int scrollOffset = 0;

    // 布局常量
    private static final int SEARCH_Y = 12;
    private static final int SEARCH_HEIGHT = 20;
    private static final int LIST_TOP = 38;
    private static final int ITEM_HEIGHT = 22;
    private static final int VISIBLE_ITEMS = 16;
    private static final int OVERLAY_ALPHA = 0xB0;

    public ItemSearchScreen(Consumer<ItemStack> onFill, Consumer<ItemStack> onPickup, Runnable onClose) {
        super(Component.literal("选择物品"));
        this.onFill = onFill;
        this.onPickup = onPickup;
        this.onClose = onClose;
        this.quickSelect = false;
    }

    /** 快速选择模式（改现有配方）：点物品直接触发，不选数量 */
    public static ItemSearchScreen quickSelect(Consumer<ItemStack> onPickup, Runnable onClose) {
        ItemSearchScreen s = new ItemSearchScreen(i -> {}, onPickup, onClose);
        s.quickSelect = true;
        return s;
    }

    @Override
    protected void init() {
        super.init();
        buildItemCache();

        int searchWidth = 200;
        int searchX = (width - searchWidth) / 2;

        this.searchBox = new EditBox(
            this.font, searchX, SEARCH_Y, searchWidth, SEARCH_HEIGHT,
            Component.literal("搜索物品...")
        );
        this.searchBox.setMaxLength(50);
        this.searchBox.setResponder(this::onSearchChanged);
        this.addRenderableWidget(searchBox);
        this.setFocused(searchBox);
        searchBox.setFocused(true);

        updateFilteredItems();
    }

    private void buildItemCache() {
        if (allItems != null) return;
        allItems = new ArrayList<>();
        BuiltInRegistries.ITEM.forEach(item -> {
            if (item == Items.AIR) return;
            ItemStack stack = new ItemStack(item);
            if (stack.getHoverName().getString().isEmpty()) return;
            allItems.add(stack);
        });
    }

    private List<ItemStack> getCurrentSource() {
        if (showBackpack) {
            return getBackpackItems();
        }
        return allItems;
    }

    private List<ItemStack> getBackpackItems() {
        List<ItemStack> result = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return result;
        Inventory inv = mc.player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty()) {
                // 去重合并
                boolean found = false;
                for (ItemStack existing : result) {
                    if (ItemStack.isSameItemSameTags(existing, stack)) {
                        existing.grow(stack.getCount());
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    result.add(stack.copy());
                }
            }
        }
        return result;
    }

    private void onSearchChanged(String text) {
        if (!text.equals(lastSearch)) {
            lastSearch = text;
            scrollOffset = 0;
            updateFilteredItems();
        }
    }

    private void updateFilteredItems() {
        List<ItemStack> source = getCurrentSource();
        if (lastSearch.isEmpty()) {
            filteredItems = new ArrayList<>(source);
        } else {
            String lower = lastSearch.toLowerCase();
            String[] tokens = lower.split("\\s+");
            boolean usePinyin = PinInCompat.isAvailable();
            filteredItems = source.stream()
                .filter(s -> {
                    // 先做快速文本匹配
                    String name = s.getHoverName().getString().toLowerCase();
                    String id = BuiltInRegistries.ITEM.getKey(s.getItem()).toString().toLowerCase();
                    String combined = name + " " + id;
                    for (String token : tokens) {
                        if (combined.contains(token)) return true;
                    }
                    // 拼音匹配（jei拼音模组已安装时）
                    if (usePinyin) {
                        return PinInCompat.matches(s, lastSearch);
                    }
                    return false;
                })
                .toList();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // 全屏暗化遮罩
        graphics.fill(0, 0, width, height, 0x88000000);

        // 搜索栏背景
        int searchWidth = 200;
        int searchX = (width - searchWidth) / 2;
        int tabAreaEnd = searchX - 65; // 标签在搜索框左侧

        // 标签背景
        graphics.fill(tabAreaEnd - 4, SEARCH_Y - 2,
            searchX - 2, SEARCH_Y + SEARCH_HEIGHT + 2, 0xCC222222);
        // 搜索框背景
        graphics.fill(searchX - 2, SEARCH_Y - 2,
            searchX + searchWidth + 2, SEARCH_Y + SEARCH_HEIGHT + 2, 0xCC222222);

        // 标签切换按钮（渲染在搜索框之前，被 super.render 覆盖，所以放后面）
        // 先渲染 EditBox（super.render）
        super.render(graphics, mouseX, mouseY, partialTick);

        // 再渲染标签（盖在搜索框上方）
        renderTab(graphics, searchX - 128, SEARCH_Y, 60, !showBackpack, "全部");
        renderTab(graphics, searchX - 66, SEARCH_Y, 60, showBackpack, "背包");

        // 物品列表
        if (showBackpack) {
            renderBackpackGrid(graphics, mouseX, mouseY);
        } else {
            renderItemList(graphics, mouseX, mouseY);
        }

        // 选中物品的底部确认栏（快速选择模式跳过）
        if (selectedItem != null && !quickSelect) {
            renderSelectionBar(graphics, mouseX, mouseY);
        }
    }

    private void renderTab(GuiGraphics g, int x, int y, int w, boolean active, String label) {
        int bg = active ? 0xFF555555 : 0xFF333333;
        int fg = active ? 0xFFFFFF : 0x888888;
        g.fill(x, y, x + w, y + SEARCH_HEIGHT, bg);
        g.drawCenteredString(font, label, x + w / 2, y + 4, fg);
    }

    /** 背包模式：直接显示物品格子，点击即选 */
    private void renderBackpackGrid(GuiGraphics g, int mx, int my) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var inv = player.getInventory();
        int cols = 9;
        int size = 18;
        int startX = (width - cols * (size + 2)) / 2;
        int startY = LIST_TOP;

        // 主物品栏（36格：热键栏9 + 背包27）
        for (int i = 0; i < 36; i++) {
            int col = i % cols;
            int row = i / cols;
            int sx = startX + col * (size + 2);
            int sy = startY + row * (size + 2);
            ItemStack stack = inv.getItem(i);
            boolean hovered = mx >= sx && mx <= sx + size && my >= sy && my <= sy + size;
            g.fill(sx, sy, sx + size, sy + size, hovered ? 0xFF888888 : 0xFF444444);
            if (!stack.isEmpty()) {
                g.renderItem(stack, sx + 1, sy + 1);
                g.renderItemDecorations(font, stack, sx + 1, sy + 1);
            }
        }

        // 底部提示
        g.drawCenteredString(font, "§7点击背包物品直接填入",
            width / 2, startY + 4 * (size + 2) + 8, 0x666666);
    }

    private void renderItemList(GuiGraphics graphics, int mouseX, int mouseY) {
        int startY = LIST_TOP;
        int maxVisible = Math.min(VISIBLE_ITEMS,
            (height - 80 - startY) / ITEM_HEIGHT);

        for (int i = 0; i < maxVisible; i++) {
            int idx = scrollOffset + i;
            if (idx >= filteredItems.size()) break;

            ItemStack stack = filteredItems.get(idx);
            int y = startY + i * ITEM_HEIGHT;
            int x = (width - 300) / 2;

            // 高亮悬停行
            boolean hovered = mouseX >= x && mouseX <= x + 300
                && mouseY >= y && mouseY <= y + ITEM_HEIGHT;
            if (hovered) {
                graphics.fill(x, y, x + 300, y + ITEM_HEIGHT, 0x44FFFFFF);
            }

            // 物品图标
            graphics.renderItem(stack, x + 2, y + 2);
            graphics.renderItemDecorations(font, stack, x + 2, y + 2);

            // 中文名
            String name = stack.getHoverName().getString();
            graphics.drawString(font, name, x + 24, y + 2, 0xFFFFFF);

            // 英文 ID（灰色斜体效果）
            String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            graphics.drawString(font, "§7§o" + id, x + 24, y + 14, 0x888888);
        }

        // 滚动提示
        if (filteredItems.size() > maxVisible) {
            String hint = (scrollOffset + maxVisible) + " / " + filteredItems.size();
            graphics.drawCenteredString(font, hint, width / 2, height - 75, 0x666666);
        }
    }

    private void renderSelectionBar(GuiGraphics graphics, int mx, int my) {
        int barY = height - 62;
        int barW = 300;
        int barX = (width - barW) / 2;

        // 半透明圆角背景
        graphics.fill(barX, barY, barX + barW, barY + 46, 0xDD1A1A2E);
        graphics.renderOutline(barX, barY, barW, 46, 0xFF444466);

        // 物品
        graphics.renderItem(selectedItem, barX + 10, barY + 8);
        graphics.renderItemDecorations(font, selectedItem, barX + 10, barY + 8);
        graphics.drawString(font, "§f" + selectedItem.getHoverName().getString(), barX + 34, barY + 6, 0xFFFFFF);
        graphics.drawString(font, "§7数量", barX + 34, barY + 24, 0x888888);

        // [-] 按钮
        int btnX = barX + 80, btnY = barY + 20;
        int btnH = 16, btnGap = 4, numW = 24;
        boolean hovMinus = mouseOver(mx, my, btnX, btnY, 16, btnH);
        graphics.fill(btnX, btnY, btnX + 16, btnY + btnH, hovMinus ? 0xFF555577 : 0xFF333355);
        graphics.renderOutline(btnX, btnY, 16, btnH, 0xFF6666AA);
        graphics.drawCenteredString(font, "§f−", btnX + 8, btnY + 2, 0xFFFFFF);

        // 数量
        graphics.drawCenteredString(font, "§e" + selectedCount, btnX + 20 + numW / 2, btnY + 2, 0xFFFF00);

        // [+] 按钮
        int plusX = btnX + 20 + numW + btnGap;
        boolean hovPlus = mouseOver(mx, my, plusX, btnY, 16, btnH);
        graphics.fill(plusX, btnY, plusX + 16, btnY + btnH, hovPlus ? 0xFF555577 : 0xFF333355);
        graphics.renderOutline(plusX, btnY, 16, btnH, 0xFF6666AA);
        graphics.drawCenteredString(font, "§f+", plusX + 8, btnY + 2, 0xFFFFFF);

        // [确认] 按钮
        int okX = barX + barW - 68, okW = 58, okH = 34;
        boolean hovOk = mouseOver(mx, my, okX, barY + 6, okW, okH);
        graphics.fill(okX, barY + 6, okX + okW, barY + 6 + okH, hovOk ? 0xFF337733 : 0xFF225522);
        graphics.renderOutline(okX, barY + 6, okW, okH, 0xFF44AA44);
        graphics.drawCenteredString(font, "§a✓ 确认", okX + okW / 2, barY + 14, 0xAAFFAA);
    }

    private boolean mouseOver(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }
    private int mx, my; // 缓存鼠标坐标

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int mx = (int) mouseX;
        int my = (int) mouseY;

        // === 底部确认栏优先判断（避免被搜索框抢走事件） ===
        if (selectedItem != null) {
            int barY = height - 65;
            int barX = (width - 300) / 2;

            if (my >= barY && my <= barY + 50 && mx >= barX && mx <= barX + 300) {
                // [-] 按钮
                int btnX = barX + 80, btnY = barY + 20, btnH = 16;
                if (mx >= btnX && mx <= btnX + 16 && my >= btnY && my <= btnY + btnH) {
                    if (selectedCount > 1) selectedCount--;
                    return true;
                }
                // [+] 按钮
                int plusX = btnX + 20 + 24 + 4;
                if (mx >= plusX && mx <= plusX + 16 && my >= btnY && my <= btnY + btnH) {
                    if (selectedCount < 64) selectedCount++;
                    return true;
                }
                // [确认] 按钮
                if (mx >= barX + 300 - 68 && mx <= barX + 300 - 10 && my >= barY + 6 && my <= barY + 40) {
                    ItemStack result = selectedItem.copy();
                    result.setCount(selectedCount);
                    onFill.accept(result);
                    onClose.run();
                    return true;
                }
                return true; // 点击底部栏其他位置也不穿透
            }
        }

        if (super.mouseClicked(mouseX, mouseY, button)) return true;

        // 标签切换
        int searchX = (width - 200) / 2;
        if (my >= SEARCH_Y && my <= SEARCH_Y + SEARCH_HEIGHT) {
            if (mx >= searchX - 128 && mx <= searchX - 68) {
                showBackpack = false; scrollOffset = 0; updateFilteredItems(); return true;
            }
            if (mx >= searchX - 66 && mx <= searchX - 6) {
                showBackpack = true; scrollOffset = 0; updateFilteredItems(); return true;
            }
        }

        // 背包格子点击（直接选物品）
        if (showBackpack) {
            handleBackpackClick(mx, my);
            return true;
        }

        // 物品列表点击
        if (my >= LIST_TOP && my <= LIST_TOP + VISIBLE_ITEMS * ITEM_HEIGHT) {
            int listX = (width - 300) / 2;
            if (mx >= listX && mx <= listX + 300) {
                int idx = scrollOffset + (my - LIST_TOP) / ITEM_HEIGHT;
                if (idx < filteredItems.size()) {
                    if (quickSelect) {
                        ItemStack pick = filteredItems.get(idx).copy();
                        pick.setCount(1);
                        onPickup.accept(pick);
                        // 不调用 onClose，由 onPickup 内部控制跳转
                    } else {
                        selectItem(filteredItems.get(idx).copy());
                    }
                    return true;
                }
            }
        }

        // 点击外部区域关闭
        if (my < SEARCH_Y - 4 || my > height - 40) {
            onClose.run();
            return true;
        }

        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int maxOffset = Math.max(0, filteredItems.size() - VISIBLE_ITEMS);
        scrollOffset = Math.max(0, Math.min(maxOffset, scrollOffset - (int) delta));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) { // ESC
            onClose.run();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void handleBackpackClick(int mx, int my) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        var inv = player.getInventory();
        int cols = 9, size = 18;
        int startX = (width - cols * (size + 2)) / 2;
        int startY = LIST_TOP;
        for (int i = 0; i < 36; i++) {
            int col = i % cols, row = i / cols;
            int sx = startX + col * (size + 2);
            int sy = startY + row * (size + 2);
            if (mx >= sx && mx <= sx + size && my >= sy && my <= sy + size) {
                ItemStack stack = inv.getItem(i);
                if (!stack.isEmpty()) {
                    ItemStack pickup = stack.copy();
                    pickup.setCount(1);
                    if (quickSelect) {
                        onPickup.accept(pickup);
                    } else {
                        onFill.accept(pickup);
                    }
                    onClose.run();
                    return;
                }
            }
        }
    }

    private void selectItem(ItemStack stack) {
        this.selectedItem = stack;
        this.selectedCount = stack.getMaxStackSize() > 0
            ? Math.min(1, stack.getMaxStackSize()) : 1;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
