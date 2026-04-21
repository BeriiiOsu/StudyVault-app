package com.beriii.studyvault.utils;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;

public final class ImportFormatDetector {

    public enum Format {
        V1_JSON,
        V2_ZIP,
        UNKNOWN
    }

    private ImportFormatDetector() { }

    public static Format detect(InputStream in) throws IOException {
        if (!in.markSupported()) {
            throw new IOException("Stream does not support mark/reset — wrap with BufferedInputStream first");
        }
        in.mark(8);
        try {
            byte[] head = new byte[4];
            int read = 0;
            while (read < head.length) {
                int n = in.read(head, read, head.length - read);
                if (n < 0) break;
                read += n;
            }
            if (read >= 4 && head[0] == 0x50 && head[1] == 0x4B
                    && (head[2] == 0x03 || head[2] == 0x05 || head[2] == 0x07)
                    && (head[3] == 0x04 || head[3] == 0x06 || head[3] == 0x08)) {
                return Format.V2_ZIP;
            }
            for (int i = 0; i < read; i++) {
                byte b = head[i];
                if (b == ' ' || b == '\t' || b == '\n' || b == '\r') continue;
                if (b == '{' || b == '[') return Format.V1_JSON;
                break;
            }
            return Format.UNKNOWN;
        } finally {
            in.reset();
        }
    }
}
