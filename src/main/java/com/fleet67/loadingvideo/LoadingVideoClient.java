package com.fleet67.loadingvideo;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;

public class LoadingVideoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        // Файлы видео: <папка игры>/config/loadingvideo/frames.mjpg и audio.wav
        VideoPlayer.setDir(FabricLoader.getInstance().getConfigDir().resolve("loadingvideo"));

        // Кнопка "Видео загрузки" в левом верхнем углу главного меню
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof TitleScreen) {
                Screens.getButtons(screen).add(
                        Button.builder(Component.literal("Видео загрузки"), b -> client.setScreen(new VideoScreen(screen)))
                                .bounds(6, 6, 110, 20).build());
            }
        });

        // Когда загрузочный оверлей исчез - останавливаем видео и звук
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.getOverlay() == null) {
                VideoPlayer.stop();
            }
        });
    }
}
