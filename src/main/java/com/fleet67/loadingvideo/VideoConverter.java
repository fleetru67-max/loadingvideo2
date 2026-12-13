package com.fleet67.loadingvideo;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Превращает любое видео в frames.mjpg + audio.wav через ffmpeg. Не зависит от Minecraft. */
public final class VideoConverter {
    private VideoConverter() {}

    public static String findFfmpeg(Path dir) {
        String[] candidates = {
            dir.resolve("ffmpeg.exe").toString(),
            dir.resolve("ffmpeg").toString(),
            "ffmpeg"
        };
        for (String c : candidates) {
            try {
                Process p = new ProcessBuilder(c, "-version").redirectErrorStream(true).start();
                p.getInputStream().readAllBytes();
                if (p.waitFor() == 0) return c;
            } catch (Exception ignored) {}
        }
        return null;
    }

    public static void convert(Path input, Path dir, Consumer<String> status) throws Exception {
        Files.createDirectories(dir);
        String ff = findFfmpeg(dir);
        if (ff == null) {
            throw new IOException("ffmpeg не найден. Положи ffmpeg.exe в папку " + dir + " и попробуй снова.");
        }

        status.accept("Ищу чёрные края...");
        String crop = detectCrop(ff, input);
        String vf = (crop != null ? crop + "," : "") + "fps=" + (int) VideoPlayer.FPS + ",scale=1280:-2";

        Path framesTmp = dir.resolve("frames.tmp");
        Path audioTmp = dir.resolve("audio.tmp.wav");

        status.accept("Конвертирую картинку (1/2)... это может занять минуту");
        run(List.of(ff, "-y", "-v", "error", "-i", input.toString(), "-an", "-vf", vf,
                "-c:v", "mjpeg", "-q:v", "5", "-f", "mjpeg", framesTmp.toString()));

        status.accept("Конвертирую звук (2/2)...");
        boolean hasAudio = true;
        try {
            run(List.of(ff, "-y", "-v", "error", "-i", input.toString(), "-vn", "-ac", "2", "-ar", "44100",
                    "-c:a", "pcm_s16le", "-f", "wav", audioTmp.toString()));
        } catch (IOException e) {
            hasAudio = false; // у видео может не быть звука
        }

        Files.move(framesTmp, dir.resolve("frames.mjpg"), StandardCopyOption.REPLACE_EXISTING);
        if (hasAudio) {
            Files.move(audioTmp, dir.resolve("audio.wav"), StandardCopyOption.REPLACE_EXISTING);
        } else {
            Files.deleteIfExists(dir.resolve("audio.wav"));
            Files.deleteIfExists(audioTmp);
        }
    }

    private static String detectCrop(String ff, Path input) {
        try {
            List<String> cmd = List.of(ff, "-v", "info", "-ss", "2", "-t", "20", "-i", input.toString(),
                    "-vf", "cropdetect=24:2:0", "-f", "null", "-");
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            Pattern pat = Pattern.compile("crop=(\\d+:\\d+:\\d+:\\d+)");
            Map<String, Integer> counts = new HashMap<>();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = r.readLine()) != null) {
                    Matcher m = pat.matcher(line);
                    if (m.find()) counts.merge(m.group(1), 1, Integer::sum);
                }
            }
            p.waitFor();
            String best = null;
            int bestN = 0;
            for (Map.Entry<String, Integer> e : counts.entrySet()) {
                if (e.getValue() > bestN) { best = e.getKey(); bestN = e.getValue(); }
            }
            return best == null ? null : "crop=" + best;
        } catch (Exception e) {
            return null;
        }
    }

    private static void run(List<String> cmd) throws IOException, InterruptedException {
        Process p = new ProcessBuilder(new ArrayList<>(cmd)).redirectErrorStream(true).start();
        String out = new String(p.getInputStream().readAllBytes());
        int code = p.waitFor();
        if (code != 0) throw new IOException("ffmpeg завершился с ошибкой " + code + ": " + out);
    }
}
