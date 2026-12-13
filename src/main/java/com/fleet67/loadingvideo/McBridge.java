package com.fleet67.loadingvideo;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.awt.image.BufferedImage;

/**
 * ВСЁ, что трогает код Minecraft, лежит здесь.
 * Если после обновления игры что-то не компилируется (имена классов/методов) - правится только этот файл
 * и LoadingOverlayMixin.
 */
public final class McBridge {
    private static final Identifier ID = Identifier.fromNamespaceAndPath("loadingvideo", "frame");
    private static final int BAR_HEIGHT = 1;          // толщина полоски в GUI-пикселях (1 = очень тонкая)
    private static final int BAR_COLOR = 0xFFFFD83A;  // жёлтая
    private static final int BAR_TRACK = 0x33000000;  // еле заметная дорожка

    private static NativeImage image;
    private static DynamicTexture texture;
    private static long uploadedIndex = -1;

    private McBridge() {}

    public static void render(GuiGraphics g, float progress) {
        if (!VideoPlayer.available()) return; // файлов нет - остаётся ванильная загрузка
        VideoPlayer.ensureStarted();

        int sw = g.guiWidth();
        int sh = g.guiHeight();
        BufferedImage f = VideoPlayer.latest();

        g.fill(0, 0, sw, sh, 0xFF000000);

        if (f != null) {
            int vw = f.getWidth();
            int vh = f.getHeight();
            if (image == null || image.getWidth() != vw || image.getHeight() != vh) {
                image = new NativeImage(vw, vh, false);
                texture = new DynamicTexture(() -> "loadingvideo", image);
                Minecraft.getInstance().getTextureManager().register(ID, texture);
                uploadedIndex = -1;
            }
            long idx = VideoPlayer.latestIndex();
            if (idx != uploadedIndex) {
                int[] px = f.getRGB(0, 0, vw, vh, null, 0, vw);
                for (int y = 0; y < vh; y++) {
                    for (int x = 0; x < vw; x++) {
                        int argb = px[y * vw + x];
                        int abgr = (argb & 0xFF00FF00) | ((argb & 0xFF) << 16) | ((argb >> 16) & 0xFF);
                        image.setPixelABGR(x, y, abgr);
                    }
                }
                texture.upload();
                uploadedIndex = idx;
            }

            // "cover": заполняем весь экран, лишнее по краям обрезаем (никаких чёрных полос)
            double screenAspect = (double) sw / sh;
            double videoAspect = (double) vw / vh;
            float u0 = 0, v0 = 0, uw = vw, vhh = vh;
            if (screenAspect > videoAspect) {          // экран шире видео - режем сверху/снизу
                vhh = (float) (vw / screenAspect);
                v0 = (vh - vhh) / 2f;
            } else {                                   // экран уже видео - режем слева/справа
                uw = (float) (vh * screenAspect);
                u0 = (vw - uw) / 2f;
            }
            g.blit(RenderPipelines.GUI_TEXTURED, ID, 0, 0, u0, v0, sw, sh, Math.round(uw), Math.round(vhh), vw, vh);
        }

        // тонкая полоска загрузки снизу
        g.fill(0, sh - BAR_HEIGHT, sw, sh, BAR_TRACK);
        int filled = Math.round(sw * Math.max(0f, Math.min(1f, progress)));
        g.fill(0, sh - BAR_HEIGHT, filled, sh, BAR_COLOR);
    }
}
