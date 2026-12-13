package com.fleet67.loadingvideo;

import javax.imageio.ImageIO;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Не зависит от Minecraft: декодирует кадры в фоне и играет звук через javax.sound. */
public final class VideoPlayer {
    public static final double FPS = 24.0;

    private static final Object LOCK = new Object();
    private static volatile boolean running;
    private static volatile boolean failed;
    private static volatile BufferedImage latest;
    private static volatile long latestIndex = -1;
    private static volatile Clip clip;
    private static volatile long startNanos;
    private static Path dir;

    private VideoPlayer() {}

    public static void setDir(Path d) {
        dir = d;
    }

    public static Path dir() {
        return dir;
    }

    /** Сбросить после замены/удаления файлов. */
    public static void reset() {
        stop();
        failed = false;
    }

    public static boolean available() {
        return dir != null && !failed && Files.isRegularFile(dir.resolve("frames.mjpg"));
    }

    public static BufferedImage latest() {
        return latest;
    }

    public static long latestIndex() {
        return latestIndex;
    }

    public static void ensureStarted() {
        if (running || !available()) return;
        synchronized (LOCK) {
            if (running || !available()) return;
            running = true;
            startAudio();
            startNanos = System.nanoTime();
            Thread t = new Thread(VideoPlayer::decodeLoop, "loadingvideo-decoder");
            t.setDaemon(true);
            t.start();
        }
    }

    public static void stop() {
        if (!running) return;
        synchronized (LOCK) {
            running = false;
            Clip c = clip;
            clip = null;
            if (c != null) {
                try { c.stop(); c.close(); } catch (Throwable ignored) {}
            }
            latest = null;
            latestIndex = -1;
        }
    }

    private static void startAudio() {
        try {
            Path wav = dir.resolve("audio.wav");
            if (!Files.isRegularFile(wav)) return;
            AudioInputStream in = AudioSystem.getAudioInputStream(wav.toFile());
            Clip c = AudioSystem.getClip();
            c.open(in);
            c.setFramePosition(0);
            c.start();
            clip = c;
        } catch (Throwable t) {
            System.err.println("[loadingvideo] audio failed: " + t);
            clip = null;
        }
    }

    private static long clockMicros() {
        Clip c = clip;
        if (c != null && c.isRunning()) return c.getMicrosecondPosition();
        return (System.nanoTime() - startNanos) / 1000L;
    }

    private static void decodeLoop() {
        while (running) {
            try (InputStream in = new FileInputStream(dir.resolve("frames.mjpg").toFile())) {
                FrameReader fr = new FrameReader(in);
                startNanos = System.nanoTime();
                Clip c = clip;
                if (c != null) { c.setFramePosition(0); c.start(); }
                long idx = 0;
                byte[] data;
                while (running && (data = fr.next()) != null) {
                    long targetUs = (long) (idx * 1_000_000L / FPS);
                    if (clockMicros() - targetUs > 80_000L) { idx++; continue; } // отстаём - пропускаем кадр
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(data));
                    long waitUs = targetUs - clockMicros();
                    if (waitUs > 1000) Thread.sleep(waitUs / 1000L);
                    latest = img;
                    latestIndex = idx;
                    idx++;
                }
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) {
                System.err.println("[loadingvideo] decode failed: " + t);
                failed = true;
                running = false;
                return;
            }
        }
    }
}
