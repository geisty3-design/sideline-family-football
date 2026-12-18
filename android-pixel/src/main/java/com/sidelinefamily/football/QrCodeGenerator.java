package com.sidelinefamily.football;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.nio.charset.StandardCharsets;

/**
 * Pure Java zero-dependency ISO/IEC 18004 Version 4-L (33x33, up to 78 UTF-8 bytes) QR Code
 * encoder & Bitmap renderer so parents and grandparents in the bleachers can scan the Pixel screen
 * with their camera to open the live Bleacher Cast scoreboard (even offline).
 */
public final class QrCodeGenerator {

    private static final int VERSION = 4;
    private static final int SIZE = 33; // 17 + 4 * VERSION
    private static final int DATA_CODEWORDS = 80;
    private static final int EC_CODEWORDS = 20;

    private QrCodeGenerator() {}

    public static Bitmap renderQrBitmap(String text, int pixelSize, int darkColor, int lightColor) {
        boolean[][] modules = encodeVersion4L(text == null ? "" : text);
        int quiet = 3;
        int total = SIZE + quiet * 2;
        int outPx = Math.max(160, pixelSize);
        Bitmap bmp = Bitmap.createBitmap(outPx, outPx, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint p = new Paint();
        p.setStyle(Paint.Style.FILL);
        p.setColor(lightColor);
        canvas.drawRect(0, 0, outPx, outPx, p);

        float cell = outPx / (float) total;
        p.setColor(darkColor);
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (modules[r][c]) {
                    float left = (c + quiet) * cell;
                    float top = (r + quiet) * cell;
                    canvas.drawRect(left, top, left + cell + 0.45f, top + cell + 0.45f, p);
                }
            }
        }
        return bmp;
    }

    public static boolean[][] encodeVersion4L(String payload) {
        byte[] utf8 = payload.getBytes(StandardCharsets.UTF_8);
        int len = Math.min(utf8.length, 78);

        // 1. Pack Byte-mode data stream (80 data codewords = 640 bits)
        int[] bits = new int[DATA_CODEWORDS * 8];
        int bitPos = 0;
        // Mode indicator: Byte = 0100
        bitPos = appendBits(bits, bitPos, 0b0100, 4);
        // Character count (8 bits for Version 1-9 Byte mode)
        bitPos = appendBits(bits, bitPos, len, 8);
        for (int i = 0; i < len; i++) {
            bitPos = appendBits(bits, bitPos, utf8[i] & 0xFF, 8);
        }
        // Terminator (up to 4 zeros)
        int rem = bits.length - bitPos;
        bitPos = appendBits(bits, bitPos, 0, Math.min(4, rem));
        while (bitPos % 8 != 0) {
            bits[bitPos++] = 0;
        }
        int[] dataBytes = new int[DATA_CODEWORDS];
        for (int i = 0; i < bitPos / 8; i++) {
            int val = 0;
            for (int b = 0; b < 8; b++) {
                val = (val << 1) | bits[i * 8 + b];
            }
            dataBytes[i] = val;
        }
        int padIdx = 0;
        for (int i = bitPos / 8; i < DATA_CODEWORDS; i++) {
            dataBytes[i] = (padIdx++ % 2 == 0) ? 0xEC : 0x11;
        }

        // 2. Compute 20 Reed-Solomon EC codewords over GF(256) (poly 0x11D)
        int[] ecBytes = computeReedSolomon(dataBytes, EC_CODEWORDS);
        int[] allCodewords = new int[DATA_CODEWORDS + EC_CODEWORDS];
        System.arraycopy(dataBytes, 0, allCodewords, 0, DATA_CODEWORDS);
        System.arraycopy(ecBytes, 0, allCodewords, DATA_CODEWORDS, EC_CODEWORDS);

        // 3. Build 33x33 matrix & reserve function patterns
        boolean[][] grid = new boolean[SIZE][SIZE];
        boolean[][] isFunc = new boolean[SIZE][SIZE];

        placeFinder(grid, isFunc, 0, 0);
        placeFinder(grid, isFunc, 0, SIZE - 7);
        placeFinder(grid, isFunc, SIZE - 7, 0);
        placeAlignment(grid, isFunc, 26, 26);

        // Timing patterns
        for (int i = 8; i < SIZE - 8; i++) {
            boolean dark = (i % 2 == 0);
            if (!isFunc[6][i]) {
                grid[6][i] = dark;
                isFunc[6][i] = true;
            }
            if (!isFunc[i][6]) {
                grid[i][6] = dark;
                isFunc[i][6] = true;
            }
        }

        // Dark module & reserve format info slots
        grid[4 * VERSION + 9][8] = true;
        isFunc[4 * VERSION + 9][8] = true;
        reserveFormatSlots(isFunc);

        // 4. Zigzag data + EC bits placement
        int totalBits = allCodewords.length * 8;
        int k = 0;
        boolean upward = true;
        for (int right = SIZE - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5; // skip vertical timing column
            for (int step = 0; step < SIZE; step++) {
                int r = upward ? (SIZE - 1 - step) : step;
                for (int dx = 0; dx < 2; dx++) {
                    int c = right - dx;
                    if (!isFunc[r][c]) {
                        boolean dark = false;
                        if (k < totalBits) {
                            int byteVal = allCodewords[k / 8];
                            dark = ((byteVal >>> (7 - (k % 8))) & 1) == 1;
                            k++;
                        }
                        // Mask 0: (r + c) % 2 == 0
                        if ((r + c) % 2 == 0) {
                            dark = !dark;
                        }
                        grid[r][c] = dark;
                    }
                }
            }
            upward = !upward;
        }

        // 5. Write BCH Format Information for Level L (01) + Mask 0 (000)
        writeFormatBits(grid, 0b01, 0);
        return grid;
    }

    private static int appendBits(int[] arr, int pos, int val, int count) {
        for (int i = count - 1; i >= 0 && pos < arr.length; i--) {
            arr[pos++] = (val >>> i) & 1;
        }
        return pos;
    }

    private static void placeFinder(boolean[][] grid, boolean[][] isFunc, int top, int left) {
        for (int dy = -1; dy <= 7; dy++) {
            for (int dx = -1; dx <= 7; dx++) {
                int r = top + dy;
                int c = left + dx;
                if (r < 0 || r >= SIZE || c < 0 || c >= SIZE) continue;
                boolean dark = (dx >= 0 && dx <= 6 && dy >= 0 && dy <= 6)
                        && (dx == 0 || dx == 6 || dy == 0 || dy == 6
                                || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
                grid[r][c] = dark;
                isFunc[r][c] = true;
            }
        }
    }

    private static void placeAlignment(boolean[][] grid, boolean[][] isFunc, int cr, int cc) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                int r = cr + dy;
                int c = cc + dx;
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                grid[r][c] = (dist != 1);
                isFunc[r][c] = true;
            }
        }
    }

    private static void reserveFormatSlots(boolean[][] isFunc) {
        for (int i = 0; i <= 8; i++) {
            if (i != 6) {
                isFunc[8][i] = true;
                isFunc[i][8] = true;
            }
        }
        for (int i = 0; i < 8; i++) {
            isFunc[8][SIZE - 1 - i] = true;
        }
        for (int i = 0; i < 7; i++) {
            isFunc[SIZE - 1 - i][8] = true;
        }
    }

    private static void writeFormatBits(boolean[][] grid, int ecBits, int mask) {
        int data = (ecBits << 3) | mask;
        int rem = data << 10;
        for (int i = 14; i >= 10; i--) {
            if (((rem >>> i) & 1) == 1) {
                rem ^= (0x537 << (i - 10));
            }
        }
        int format = ((data << 10) | rem) ^ 0x5412;

        // Top-left copy (MSB bit 14 -> LSB bit 0)
        int[] tlCols = {0, 1, 2, 3, 4, 5, 7, 8};
        for (int i = 0; i < 8; i++) {
            grid[8][tlCols[i]] = ((format >>> (14 - i)) & 1) == 1;
        }
        int[] tlRows = {7, 5, 4, 3, 2, 1, 0};
        for (int i = 0; i < 7; i++) {
            grid[tlRows[i]][8] = ((format >>> (6 - i)) & 1) == 1;
        }

        // Bottom-left & top-right copy
        for (int i = 0; i < 7; i++) {
            grid[SIZE - 1 - i][8] = ((format >>> (14 - i)) & 1) == 1;
        }
        for (int i = 0; i < 8; i++) {
            grid[8][SIZE - 8 + i] = ((format >>> (7 - i)) & 1) == 1;
        }
    }

    private static int[] computeReedSolomon(int[] data, int degree) {
        int[] exp = new int[512];
        int[] log = new int[256];
        int x = 1;
        for (int i = 0; i < 255; i++) {
            exp[i] = x;
            log[x] = i;
            x <<= 1;
            if ((x & 0x100) != 0) x ^= 0x11D;
        }
        for (int i = 255; i < 512; i++) {
            exp[i] = exp[i - 255];
        }

        // Build generator polynomial (x - a^0)(x - a^1)...(x - a^(degree-1))
        int[] gen = new int[degree + 1];
        gen[0] = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = i + 1; j >= 1; j--) {
                int prev = gen[j];
                int mul = gen[j - 1] == 0 ? 0 : exp[log[gen[j - 1]] + i];
                gen[j] = prev ^ mul;
            }
        }
        // gen[0] is x^degree coefficient (=1), gen[1..degree] are remainder coefficients
        int[] rem = new int[degree];
        for (int b : data) {
            int factor = b ^ rem[0];
            System.arraycopy(rem, 1, rem, 0, degree - 1);
            rem[degree - 1] = 0;
            if (factor != 0) {
                int lf = log[factor];
                for (int j = 0; j < degree; j++) {
                    if (gen[j + 1] != 0) {
                        rem[j] ^= exp[lf + log[gen[j + 1]]];
                    }
                }
            }
        }
        return rem;
    }
}
