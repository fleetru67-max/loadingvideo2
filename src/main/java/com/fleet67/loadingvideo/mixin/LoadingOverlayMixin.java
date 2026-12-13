package com.fleet67.loadingvideo.mixin;

import com.fleet67.loadingvideo.McBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow
    private float currentProgress;

    // В конце ванильной отрисовки рисуем поверх своё видео и тонкую полоску.
    // Если в 26.3 метод называется иначе (например extractRenderState) - поменяй имя здесь и тип первого аргумента.
    @Inject(method = "render", at = @At("TAIL"))
    private void loadingvideo$render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        McBridge.render(graphics, this.currentProgress);
    }
}
