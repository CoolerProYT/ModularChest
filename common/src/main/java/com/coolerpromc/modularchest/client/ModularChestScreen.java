package com.coolerpromc.modularchest.client;

import com.coolerpromc.modularchest.menu.ModularChestMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class ModularChestScreen extends AbstractContainerScreen<ModularChestMenu> {

    private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/container/generic_54.png");

    private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/creative_inventory/scroller");

    private static final int CHEST_GUI_WIDTH = 176;
    private static final int SCROLLBAR_AREA = 18;
    private static final int SCROLLBAR_W = 12;
    private static final int SCROLLBAR_X = CHEST_GUI_WIDTH - 1;
    private static final int SCROLLBAR_Y = 18;
    private static final int SCROLLBAR_TRACK_H = ModularChestMenu.VISIBLE_ROWS * 18;
    private static final int THUMB_HEIGHT = 15;

    private boolean isDraggingScroll = false;
    private double dragOffset;
    private int lastDragRow = -1;

    public ModularChestScreen(ModularChestMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, CHEST_GUI_WIDTH + (menu.getMaxOffset() > 0 ? SCROLLBAR_AREA : 0), 114 + menu.getVisibleRows() * 18);
        this.inventoryLabelY = this.imageHeight - 94;
    }

    private int getThumbTop() {
        int maxOffset = menu.getMaxOffset();
        if (maxOffset == 0) return 0;
        return Math.round((SCROLLBAR_TRACK_H - THUMB_HEIGHT) * (float) menu.getRowOffset() / maxOffset);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        if (scrollY != 0 && menu.getMaxOffset() > 0 && isHovering(0, 0, imageWidth, imageHeight, x, y)) {
            int buttonId = scrollY > 0 ? ModularChestMenu.BUTTON_SCROLL_UP : ModularChestMenu.BUTTON_SCROLL_DOWN;
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, buttonId);
            return true;
        }
        return super.mouseScrolled(x, y, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && menu.getMaxOffset() > 0 && isHovering(SCROLLBAR_X, SCROLLBAR_Y, SCROLLBAR_W, SCROLLBAR_TRACK_H, event.x(), event.y())) {
            isDraggingScroll = true;
            double offset = event.y() - topPos - SCROLLBAR_Y - getThumbTop();
            dragOffset = offset >= 0 && offset < THUMB_HEIGHT ? offset : THUMB_HEIGHT / 2.0;
            lastDragRow = menu.getRowOffset();
            jumpScrollbarToMouse(event.y());
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (isDraggingScroll) {
            jumpScrollbarToMouse(event.y());
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (isDraggingScroll) {
            isDraggingScroll = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    private void jumpScrollbarToMouse(double mouseY) {
        double offset = mouseY - topPos - SCROLLBAR_Y - dragOffset;
        double progress = Math.clamp(offset / (SCROLLBAR_TRACK_H - THUMB_HEIGHT), 0.0, 1.0);
        int row = (int) Math.round(progress * menu.getMaxOffset());
        if (row == lastDragRow) return;
        lastDragRow = row;
        this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, 2 + row);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor extractor, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(extractor, mouseX, mouseY, partialTick);
        int chestHeight = menu.getVisibleRows() * 18 + 17;
        extractor.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, CHEST_GUI_WIDTH, chestHeight, 256, 256);
        extractor.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos + chestHeight, 0, 126, CHEST_GUI_WIDTH, 96, 256, 256);

        if (menu.getMaxOffset() > 0) {
            int x = leftPos + SCROLLBAR_X;
            int y = topPos + SCROLLBAR_Y;
            int bottom = y + SCROLLBAR_TRACK_H;
            extractor.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x - 4, y - 8, 153, 0, 23, 8, 256, 256);
            extractor.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x - 4, bottom, 153, 214, 23, 8, 256, 256);
            extractor.fill(x - 4, y, x + SCROLLBAR_W, bottom, 0xFFC6C6C6);
            extractor.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, x + SCROLLBAR_W, y, 169, 18, 7, SCROLLBAR_TRACK_H, 256, 256);
            extractor.fill(x - 1, y - 1, x + SCROLLBAR_W + 1, bottom + 1, 0xFFFFFFFF);
            extractor.fill(x - 1, y - 1, x + SCROLLBAR_W, bottom, 0xFF373737);
            extractor.fill(x, y, x + SCROLLBAR_W, bottom, 0xFF8B8B8B);
            extractor.blitSprite(RenderPipelines.GUI_TEXTURED, SCROLLER, x, y + getThumbTop(), SCROLLBAR_W, THUMB_HEIGHT);
        }
    }
}
