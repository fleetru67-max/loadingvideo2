package com.fleet67.loadingvideo;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Экран настройки: перетащи видеофайл в окно игры - оно сконвертируется и будет играть на загрузке. */
public class VideoScreen extends Screen {
    private final Screen parent;
    private StringWidget statusWidget;
    private volatile String statusText;
    private volatile boolean busy;

    public VideoScreen(Screen parent) {
        super(Component.literal("Видео на экране загрузки"));
        this.parent = parent;
        this.statusText = VideoPlayer.available()
                ? "Видео установлено. Чтобы заменить - перетащи другой файл."
                : "Видео не выбрано.";
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        addRenderableWidget(new StringWidget(cx - 200, 30, 400, 12,
                Component.literal("Видео на экране загрузки"), this.font).alignCenter());
        addRenderableWidget(new StringWidget(cx - 200, 60, 400, 12,
                Component.literal("Перетащи видеофайл (mp4, mov, mkv...) прямо в окно игры"), this.font).alignCenter());
        statusWidget = addRenderableWidget(new StringWidget(cx - 200, 90, 400, 12,
                Component.literal(statusText), this.font).alignCenter());

        addRenderableWidget(Button.builder(Component.literal("Удалить видео"), b -> deleteVideo())
                .bounds(cx - 100, this.height / 2 + 20, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Готово"), b -> onClose())
                .bounds(cx - 100, this.height / 2 + 50, 200, 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (statusWidget != null) statusWidget.setMessage(Component.literal(statusText));
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        if (busy || files.isEmpty()) return;
        Path input = files.get(0);
        busy = true;
        statusText = "Получил файл: " + input.getFileName();
        Thread t = new Thread(() -> {
            try {
                Path dir = VideoPlayer.dir();
                VideoPlayer.stop();
                VideoConverter.convert(input, dir, s -> statusText = s);
                VideoPlayer.reset();
                statusText = "Готово! Видео появится при следующей загрузке (или нажми F3+T).";
            } catch (Throwable e) {
                statusText = "Ошибка: " + e.getMessage();
            } finally {
                busy = false;
            }
        }, "loadingvideo-converter");
        t.setDaemon(true);
        t.start();
    }

    private void deleteVideo() {
        if (busy) return;
        try {
            Path dir = VideoPlayer.dir();
            Files.deleteIfExists(dir.resolve("frames.mjpg"));
            Files.deleteIfExists(dir.resolve("audio.wav"));
            VideoPlayer.reset();
            statusText = "Видео удалено. Будет обычная загрузка.";
        } catch (Exception e) {
            statusText = "Ошибка: " + e.getMessage();
        }
    }
}
