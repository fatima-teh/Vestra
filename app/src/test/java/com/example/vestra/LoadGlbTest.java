package com.example.vestra;

import org.junit.Test;
import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class LoadGlbTest {

    @Test
    public void testExtensions() throws Exception {
        File dir = new File("src/main/assets");
        File[] files = dir.listFiles((d, name) -> name.endsWith(".glb"));
        if (files == null) return;

        for (File f : files) {
            byte[] data = new byte[(int) f.length()];
            try (FileInputStream fis = new FileInputStream(f)) {
                int readBytes = 0;
                while (readBytes < data.length) {
                    readBytes += fis.read(data, readBytes, data.length - readBytes);
                }
            }
            ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
            int jsonLen = buf.getInt(12);
            String json = new String(data, 20, jsonLen, StandardCharsets.UTF_8);
            System.out.println("=== " + f.getName() + " ===");
            int extIdx = json.indexOf("extensionsUsed");
            if (extIdx != -1) {
                System.out.println("  " + json.substring(extIdx, Math.min(json.length(), extIdx + 120)));
            } else {
                System.out.println("  No extensionsUsed");
            }
        }
    }
}
