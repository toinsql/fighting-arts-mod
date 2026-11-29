package fightingarts.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Displays a fixed-scale atlas piece, repeating and cropping it to fill a region. */
record HudTile(ResourceLocation texture, int sheetWidth, int sheetHeight, int u, int v,
               int sourceWidth, int sourceHeight, int scale) {
    HudTile {
        if (scale <= 0 || sourceWidth < scale || sourceHeight < scale)
            throw new IllegalArgumentException("HUD tile must occupy at least one GUI pixel per axis");
    }

    int width() { return sourceWidth / scale; }
    int height() { return sourceHeight / scale; }

    void draw(GuiGraphics graphics, int x, int y, boolean mirror) {
        fill(graphics, x, y, width(), height(), mirror);
    }

    void fill(GuiGraphics graphics, int x, int y, int width, int height, boolean mirror) {
        int tileWidth = width();
        int tileHeight = height();
        for (int offsetY = 0; offsetY < height; offsetY += tileHeight) {
            int rows = Math.min(tileHeight, height - offsetY);
            for (int offsetX = 0; offsetX < width; offsetX += tileWidth) {
                int columns = Math.min(tileWidth, width - offsetX);
                graphics.blit(texture, x + offsetX, y + offsetY, columns, rows, mirror ? u + sourceWidth : u, v,
                        (mirror ? -columns : columns) * scale, rows * scale, sheetWidth, sheetHeight);
            }
        }
    }
}
