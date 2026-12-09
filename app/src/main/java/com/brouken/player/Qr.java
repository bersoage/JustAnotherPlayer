package com.brouken.player;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Codificador de QR chiquito y sin dependencias (para «☕ Invitame un cafecito» en la tele, que no tiene navegador).
 * Modo byte (UTF-8), corrección nivel M, versiones 1 a 10, con la máscara de menor penalidad (ISO/IEC 18004).
 * Es el mismo que usa FlareBelt (util/Qr.kt), probado leyéndolo de vuelta con zxing.
 * {@link #encode} devuelve m[y][x] == true para los módulos oscuros, sin el margen blanco (dejar 4 módulos).
 */
public final class Qr {
    private Qr() {}

    private static final int[] ECC_PER_BLOCK = {0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26};
    private static final int[] NUM_BLOCKS = {0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5};

    public static boolean[][] encode(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        int ver = 1;
        while (true) {
            if (ver > 10) throw new IllegalArgumentException("Texto demasiado largo para el QR");
            int used = 4 + (ver < 10 ? 8 : 16) + data.length * 8;
            if (used <= dataCodewords(ver) * 8) break;
            ver++;
        }
        List<Boolean> bits = new ArrayList<>();
        put(bits, 0b0100, 4);
        put(bits, data.length, ver < 10 ? 8 : 16);
        for (byte b : data) put(bits, b & 0xFF, 8);
        int cap = dataCodewords(ver) * 8;
        put(bits, 0, Math.min(4, cap - bits.size()));
        put(bits, 0, (8 - bits.size() % 8) % 8);
        int pad = 0xEC;
        while (bits.size() < cap) { put(bits, pad, 8); pad ^= 0xEC ^ 0x11; }
        int[] dataCw = new int[bits.size() / 8];
        for (int i = 0; i < dataCw.length; i++) {
            int v = 0;
            for (int j = 0; j < 8; j++) v = (v << 1) | (bits.get(i * 8 + j) ? 1 : 0);
            dataCw[i] = v;
        }
        int[] all = interleave(ver, dataCw);
        int size = ver * 4 + 17;
        boolean[][] m = new boolean[size][size];
        boolean[][] fn = new boolean[size][size];
        drawFunctions(ver, m, fn);
        drawCodewords(all, m, fn);
        int best = 0, bestScore = Integer.MAX_VALUE;
        for (int mask = 0; mask < 8; mask++) {
            applyMask(mask, m, fn);
            drawFormat(mask, m, fn);
            int s = penalty(m);
            if (s < bestScore) { bestScore = s; best = mask; }
            applyMask(mask, m, fn);
        }
        applyMask(best, m, fn);
        drawFormat(best, m, fn);
        return m;
    }

    private static void put(List<Boolean> bits, int v, int n) {
        for (int i = n - 1; i >= 0; i--) bits.add(((v >>> i) & 1) != 0);
    }

    private static int rawModules(int ver) {
        int r = (16 * ver + 128) * ver + 64;
        if (ver >= 2) {
            int n = ver / 7 + 2;
            r -= (25 * n - 10) * n - 55;
            if (ver >= 7) r -= 36;
        }
        return r;
    }

    private static int dataCodewords(int ver) {
        return rawModules(ver) / 8 - ECC_PER_BLOCK[ver] * NUM_BLOCKS[ver];
    }

    private static int[] interleave(int ver, int[] data) {
        int numBlocks = NUM_BLOCKS[ver], eccLen = ECC_PER_BLOCK[ver];
        int raw = rawModules(ver) / 8;
        int numShort = numBlocks - raw % numBlocks;
        int shortLen = raw / numBlocks;
        int[] div = rsDivisor(eccLen);
        List<int[]> blocks = new ArrayList<>();
        int k = 0;
        for (int i = 0; i < numBlocks; i++) {
            int dlen = shortLen - eccLen + (i < numShort ? 0 : 1);
            int[] dat = new int[dlen];
            System.arraycopy(data, k, dat, 0, dlen);
            k += dlen;
            int[] ecc = rsRemainder(dat, div);
            int[] b = new int[shortLen + 1];
            java.util.Arrays.fill(b, -1);
            System.arraycopy(dat, 0, b, 0, dlen);
            System.arraycopy(ecc, 0, b, shortLen + 1 - eccLen, eccLen);
            blocks.add(b);
        }
        List<Integer> out = new ArrayList<>();
        for (int i = 0; i <= shortLen; i++) for (int[] b : blocks) if (b[i] >= 0) out.add(b[i]);
        int[] r = new int[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    private static int gfMul(int x, int y) {
        int z = 0;
        for (int i = 7; i >= 0; i--) {
            z = (z << 1) ^ ((z >>> 7) * 0x11D);
            z ^= ((y >>> i) & 1) * x;
        }
        return z & 0xFF;
    }

    private static int[] rsDivisor(int degree) {
        int[] r = new int[degree];
        r[degree - 1] = 1;
        int root = 1;
        for (int n = 0; n < degree; n++) {
            for (int j = 0; j < degree; j++) {
                r[j] = gfMul(r[j], root);
                if (j + 1 < degree) r[j] ^= r[j + 1];
            }
            root = gfMul(root, 0x02);
        }
        return r;
    }

    private static int[] rsRemainder(int[] data, int[] div) {
        int[] r = new int[div.length];
        for (int b : data) {
            int f = b ^ r[0];
            System.arraycopy(r, 1, r, 0, r.length - 1);
            r[r.length - 1] = 0;
            for (int i = 0; i < r.length; i++) r[i] ^= gfMul(div[i], f);
        }
        return r;
    }

    private static void set(boolean[][] m, boolean[][] fn, int x, int y, boolean dark) {
        m[y][x] = dark;
        fn[y][x] = true;
    }

    private static void finder(boolean[][] m, boolean[][] fn, int cx, int cy) {
        int size = m.length;
        for (int dy = -4; dy <= 4; dy++) for (int dx = -4; dx <= 4; dx++) {
            int x = cx + dx, y = cy + dy;
            if (x < 0 || x >= size || y < 0 || y >= size) continue;
            int d = Math.max(Math.abs(dx), Math.abs(dy));
            set(m, fn, x, y, d != 2 && d != 4);
        }
    }

    private static void drawFunctions(int ver, boolean[][] m, boolean[][] fn) {
        int size = m.length;
        for (int i = 0; i < size; i++) { set(m, fn, 6, i, i % 2 == 0); set(m, fn, i, 6, i % 2 == 0); }
        finder(m, fn, 3, 3);
        finder(m, fn, size - 4, 3);
        finder(m, fn, 3, size - 4);
        if (ver >= 2) {
            int n = ver / 7 + 2;
            int step = (ver * 4 + n * 2 + 1) / (n * 2 - 2) * 2;
            int[] pos = new int[n];
            pos[0] = 6;
            for (int i = n - 1, p = size - 7; i >= 1; i--, p -= step) pos[i] = p;
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                if ((i == 0 && j == 0) || (i == 0 && j == n - 1) || (i == n - 1 && j == 0)) continue;
                for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++)
                    set(m, fn, pos[i] + dx, pos[j] + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
            }
        }
        drawFormat(0, m, fn);
        if (ver >= 7) {
            int rem = ver;
            for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
            int bits = (ver << 12) | rem;
            for (int i = 0; i < 18; i++) {
                boolean bit = ((bits >>> i) & 1) != 0;
                int a = size - 11 + i % 3, b = i / 3;
                set(m, fn, a, b, bit);
                set(m, fn, b, a, bit);
            }
        }
    }

    private static void drawFormat(int mask, boolean[][] m, boolean[][] fn) {
        int size = m.length;
        int data = mask; // nivel M = 00
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = ((data << 10) | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(m, fn, 8, i, bit(bits, i));
        set(m, fn, 8, 7, bit(bits, 6));
        set(m, fn, 8, 8, bit(bits, 7));
        set(m, fn, 7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(m, fn, 14 - i, 8, bit(bits, i));
        for (int i = 0; i < 8; i++) set(m, fn, size - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(m, fn, 8, size - 15 + i, bit(bits, i));
        set(m, fn, 8, size - 8, true);
    }

    private static boolean bit(int v, int i) { return ((v >>> i) & 1) != 0; }

    private static void drawCodewords(int[] data, boolean[][] m, boolean[][] fn) {
        int size = m.length;
        int i = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) for (int j = 0; j < 2; j++) {
                int x = right - j;
                boolean up = ((right + 1) & 2) == 0;
                int y = up ? size - 1 - vert : vert;
                if (!fn[y][x] && i < data.length * 8) {
                    m[y][x] = ((data[i >>> 3] >>> (7 - (i & 7))) & 1) != 0;
                    i++;
                }
            }
        }
    }

    private static void applyMask(int mask, boolean[][] m, boolean[][] fn) {
        int size = m.length;
        for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
            if (fn[y][x]) continue;
            boolean inv;
            switch (mask) {
                case 0: inv = (x + y) % 2 == 0; break;
                case 1: inv = y % 2 == 0; break;
                case 2: inv = x % 3 == 0; break;
                case 3: inv = (x + y) % 3 == 0; break;
                case 4: inv = (x / 3 + y / 2) % 2 == 0; break;
                case 5: inv = x * y % 2 + x * y % 3 == 0; break;
                case 6: inv = (x * y % 2 + x * y % 3) % 2 == 0; break;
                default: inv = ((x + y) % 2 + x * y % 3) % 2 == 0; break;
            }
            if (inv) m[y][x] = !m[y][x];
        }
    }

    private static int penalty(boolean[][] m) {
        int size = m.length, s = 0;
        for (int y = 0; y < size; y++) {
            int run = 1;
            for (int x = 1; x < size; x++) {
                if (m[y][x] == m[y][x - 1]) { run++; if (run == 5) s += 3; else if (run > 5) s++; } else run = 1;
            }
        }
        for (int x = 0; x < size; x++) {
            int run = 1;
            for (int y = 1; y < size; y++) {
                if (m[y][x] == m[y - 1][x]) { run++; if (run == 5) s += 3; else if (run > 5) s++; } else run = 1;
            }
        }
        for (int y = 0; y < size - 1; y++) for (int x = 0; x < size - 1; x++) {
            boolean c = m[y][x];
            if (c == m[y][x + 1] && c == m[y + 1][x] && c == m[y + 1][x + 1]) s += 3;
        }
        int dark = 0;
        for (boolean[] row : m) for (boolean b : row) if (b) dark++;
        int total = size * size;
        int k = (Math.abs(dark * 20 - total * 10) + total - 1) / total - 1;
        s += Math.max(0, k) * 10;
        return s;
    }

    /** El QR como imagen negra sobre blanco, con el margen de 4 módulos y [scale] píxeles por módulo. */
    public static android.graphics.Bitmap bitmap(String text, int scale) {
        boolean[][] m = encode(text);
        int n = m.length + 8;
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(n * scale, n * scale, android.graphics.Bitmap.Config.RGB_565);
        bmp.eraseColor(0xFFFFFFFF);
        android.graphics.Canvas c = new android.graphics.Canvas(bmp);
        android.graphics.Paint p = new android.graphics.Paint();
        p.setColor(0xFF000000);
        for (int y = 0; y < m.length; y++) for (int x = 0; x < m.length; x++)
            if (m[y][x]) c.drawRect((x + 4) * scale, (y + 4) * scale, (x + 5) * scale, (y + 5) * scale, p);
        return bmp;
    }
}
