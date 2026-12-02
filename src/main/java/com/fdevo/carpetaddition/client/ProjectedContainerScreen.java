package com.fdevo.carpetaddition.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * 「投影容器」界面：把投影里某个容器的物品按格子画出来，鼠标悬停高亮，左键点一下就把它设成
 * {@code /fsa replace} 的「被替换物」。
 *
 * <p>这个界面不产生任何物品：投影里的东西只是数据，点选只是把物品 id 记到
 * {@link ReplaceFillerClient#setPendingFrom(String)} 里，之后主手拿着替换物敲 {@code /fsa replace}
 * 就会用它。</p>
 *
 * <p>26.3 的界面是「先抽取渲染状态、再统一提交」的模型，所以这里覆写的是
 * {@code extractRenderState(GuiGraphicsExtractor, int, int, float)} 而不是老版本的 {@code render}。</p>
 */
public class ProjectedContainerScreen extends Screen {

    /** 一格 18×18（16 的图标 + 1 像素内边距）。 */
    private static final int SLOT = 18;
    private static final int PAD = 9;
    private static final int TITLE_H = 16;
    private static final int FOOT_H = 18;

    private final ProjectedContainers.View view;

    private int left;
    private int top;
    private int widthPx;
    private int heightPx;

    public ProjectedContainerScreen(ProjectedContainers.View view) {
        super(Component.literal(view.title()));
        this.view = view;
    }

    @Override
    protected void init() {
        this.widthPx = PAD * 2 + view.cols() * SLOT;
        this.heightPx = PAD * 2 + TITLE_H + view.rows() * SLOT + FOOT_H;
        this.left = (this.width - this.widthPx) / 2;
        this.top = (this.height - this.heightPx) / 2;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int right = left + widthPx;
        int bottom = top + heightPx;
        graphics.fill(left, top, right, bottom, 0xE610151E);
        graphics.fill(left, top, right, top + 1, 0xFF3A7BD5);
        graphics.fill(left, bottom - 1, right, bottom, 0xFF3A7BD5);
        graphics.centeredText(font, title, left + widthPx / 2, top + PAD, 0xFFFFFF);

        int hovered = slotIndexAt(mouseX, mouseY);
        String selected = ReplaceFillerClient.pendingFrom();
        int gridTop = top + PAD + TITLE_H;
        for (int i = 0; i < view.rows() * view.cols(); i++) {
            int sx = left + PAD + (i % view.cols()) * SLOT;
            int sy = gridTop + (i / view.cols()) * SLOT;
            int background = i == hovered ? 0xFF2F6FD0 : 0x55FFFFFF;
            graphics.fill(sx, sy, sx + 16, sy + 16, background);
            if (i >= view.items().size()) {
                continue;
            }
            ItemStack stack = view.items().get(i);
            String id = itemId(stack);
            if (id != null && id.equals(selected)) {
                graphics.fill(sx, sy, sx + 16, sy + 2, 0xFFFFC24B);
                graphics.fill(sx, sy + 14, sx + 16, sy + 16, 0xFFFFC24B);
            }
            graphics.item(stack, sx, sy);
            graphics.itemDecorations(font, stack, sx, sy);
        }

        String hint = selected == null
                ? "左键：设为被替换物   ESC：关闭"
                : "已选：" + selected + "   左键：换一个   ESC：关闭";
        graphics.centeredText(font, Component.literal(hint), left + widthPx / 2, bottom - FOOT_H, 0xFFAAB4C4);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            int index = slotIndexAt((int) event.x(), (int) event.y());
            if (index >= 0 && index < view.items().size()) {
                FcaProjectionApi.pick(view.items().get(index));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** 鼠标在哪个格子上，-1 表示不在。 */
    private int slotIndexAt(int mouseX, int mouseY) {
        int gridTop = top + PAD + TITLE_H;
        int localX = mouseX - left - PAD;
        int localY = mouseY - gridTop;
        if (localX < 0 || localY < 0) {
            return -1;
        }
        int col = localX / SLOT;
        int row = localY / SLOT;
        if (col >= view.cols() || row >= view.rows()) {
            return -1;
        }
        return row * view.cols() + col;
    }

    private static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }
}
