package com.example.vestra;

import org.junit.Test;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;

public class AnalyzeSuit525Test {

    @Test
    public void analyze525Vertices() throws Exception {
        File f = new File("src/main/assets/riley-3d-person-woman-standing.glb");
        if (!f.exists()) f = new File("app/src/main/assets/riley-3d-person-woman-standing.glb");

        byte[] data = new byte[(int) f.length()];
        try (FileInputStream fis = new FileInputStream(f)) {
            int read = 0;
            while (read < data.length) {
                int r = fis.read(data, read, data.length - read);
                if (r == -1) break;
                read += r;
            }
        }

        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int jsonLen = buf.getInt(12);
        int binHeaderPos = 20 + jsonLen;
        int binDataPos = binHeaderPos + 8;

        // Accessor 12 -> bufferView 15 (offset=4487364, length=6300 -> 525 VEC3 floats = 525 * 12 bytes = 6300 bytes)
        // Accessor 15 -> bufferView 18 (offset=4504164, length=5454 -> 2727 short indices = 2727 * 2 bytes = 5454 bytes)

        FloatBuffer posBuf = ByteBuffer.wrap(data, binDataPos + 4487364, 6300).order(ByteOrder.LITTLE_ENDIAN).asFloatBuffer();
        ShortBuffer idxBuf = ByteBuffer.wrap(data, binDataPos + 4504164, 5454).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();

        File outFile = new File("build/suit_525_analysis.txt");
        outFile.getParentFile().mkdirs();

        try (PrintWriter out = new PrintWriter(new FileWriter(outFile))) {
            int vertexCount = posBuf.remaining() / 3;
            int triCount = idxBuf.remaining() / 3;
            out.println("Vertex count: " + vertexCount + ", Triangles count: " + triCount);

            int[] bins = new int[20]; // Y from 0.0 to 1.0 in steps of 0.05

            for (int t = 0; t < triCount; t++) {
                short i0 = idxBuf.get(t * 3);
                short i1 = idxBuf.get(t * 3 + 1);
                short i2 = idxBuf.get(t * 3 + 2);

                int u0 = i0 & 0xFFFF;
                int u1 = i1 & 0xFFFF;
                int u2 = i2 & 0xFFFF;

                float y0 = posBuf.get(u0 * 3 + 1);
                float y1 = posBuf.get(u1 * 3 + 1);
                float y2 = posBuf.get(u2 * 3 + 1);

                float avgY = (y0 + y1 + y2) / 3.0f;

                int binIdx = (int) (avgY / 0.05f);
                if (binIdx >= 0 && binIdx < bins.length) {
                    bins[binIdx]++;
                }
            }

            out.println("Triangle Y-distribution (0.00m to 1.00m):");
            for (int b = 0; b < bins.length; b++) {
                float yStart = b * 0.05f;
                float yEnd = yStart + 0.05f;
                out.printf("  [%.2f - %.2f]: %d triangles%n", yStart, yEnd, bins[b]);
            }
        }
    }
}
