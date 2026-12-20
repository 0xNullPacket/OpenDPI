package com.opendpi.android;

import java.io.IOException;
import java.io.OutputStream;

public class PacketSplitter {

    public static boolean isTlsClientHello(byte[] data, int length) {
        if (length < 6) return false;
        return (data[0] & 0xFF) == 0x16
                && (data[1] & 0xFF) == 0x03
                && (data[5] & 0xFF) == 0x01;
    }

    public static void sendFragmented(OutputStream out, byte[] buffer, int length, int splitPos) throws IOException {
        if (splitPos <= 0 || splitPos >= length) {
            out.write(buffer, 0, length);
            out.flush();
            return;
        }

        out.write(buffer, 0, splitPos);
        out.flush();

        try {
            Thread.sleep(5);
        } catch (InterruptedException ignored) {
        }

        out.write(buffer, splitPos, length - splitPos);
        out.flush();
    }
}
