package com.fleet67.loadingvideo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Читает подряд склеенные JPEG-кадры (MJPEG) из потока: от FFD8 до FFD9. */
final class FrameReader {
    private final InputStream in;
    private final byte[] buf = new byte[1 << 16];
    private int pos = 0, len = 0;
    private final ByteArrayOutputStream cur = new ByteArrayOutputStream(1 << 17);

    FrameReader(InputStream in) {
        this.in = in;
    }

    /** @return байты одного JPEG-кадра или null в конце файла */
    byte[] next() throws IOException {
        cur.reset();
        int prev = -1;
        boolean started = false;
        while (true) {
            if (pos >= len) {
                len = in.read(buf);
                pos = 0;
                if (len <= 0) return null;
            }
            int b = buf[pos++] & 0xFF;
            if (!started) {
                if (prev == 0xFF && b == 0xD8) {
                    started = true;
                    cur.write(0xFF);
                    cur.write(0xD8);
                }
                prev = b;
                continue;
            }
            cur.write(b);
            if (prev == 0xFF && b == 0xD9) return cur.toByteArray();
            prev = b;
        }
    }
}
