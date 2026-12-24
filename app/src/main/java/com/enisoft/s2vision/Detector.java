package com.enisoft.s2vision;

public class Detector {
    public static class Box {
        public int x, y, w, h;
        public float cx, cy;
    }

    // Ищем тёмно-оливковую/сине-серую форму врага, исключая HUD
    private static final int STEP = 4;

    public Box[] detect(byte[] rgba, int w, int h, int stride) {
        int gw = w / STEP, gh = h / STEP;
        boolean[] mask = new boolean[gw * gh];

        // Игнорируем верхнюю часть (киллфид, счёт) и нижнюю панель (статистика)
        int topCut = (int) (h * 0.12f) / STEP;
        int bottomCut = (int) (h * 0.72f) / STEP;

        for (int y = topCut; y < bottomCut; y++) {
            int row = (y * STEP) * stride;
            for (int x = 0; x < gw; x++) {
                int idx = row + (x * STEP) * 4;
                if (idx + 2 >= rgba.length) continue;
                int r = rgba[idx] & 0xFF;
                int g = rgba[idx + 1] & 0xFF;
                int b = rgba[idx + 2] & 0xFF;

                // Тёмно-оливковый шлем/броня и тёмно-синий рукав
                boolean olive = (r >= 40 && r <= 110 && g >= 45 && g <= 110 && b >= 20 && b <= 70 && g >= r - 10);
                boolean navy  = (r >= 25 && r <= 75 && g >= 30 && g <= 85 && b >= 50 && b <= 120 && b > r + 15);

                if (olive || navy) {
                    mask[y * gw + x] = true;
                }
            }
        }

        boolean[] vis = new boolean[gw * gh];
        java.util.ArrayList<Box> out = new java.util.ArrayList<>();
        int[] qx = new int[gw * gh], qy = new int[gw * gh];

        for (int y = topCut; y < bottomCut; y++) {
            for (int x = 0; x < gw; x++) {
                int i = y * gw + x;
                if (!mask[i] || vis[i]) continue;

                int head = 0, tail = 0;
                qx[tail] = x; qy[tail] = y; tail++; vis[i] = true;
                int minX = x, maxX = x, minY = y, maxY = y, cnt = 0;

                while (head < tail) {
                    int cx = qx[head], cy = qy[head]; head++; cnt++;
                    if (cx < minX) minX = cx; if (cx > maxX) maxX = cx;
                    if (cy < minY) minY = cy; if (cy > maxY) maxY = cy;

                    int[][] nb = {{cx+1,cy},{cx-1,cy},{cx,cy+1},{cx,cy-1}};
                    for (int[] n : nb) {
                        int nx = n[0], ny = n[1];
                        if (nx < 0 || ny < 0 || nx >= gw || ny >= gh) continue;
                        int ni = ny * gw + nx;
                        if (mask[ni] && !vis[ni]) {
                            vis[ni] = true;
                            qx[tail] = nx; qy[tail] = ny; tail++;
                        }
                    }
                }

                // Фильтры по пропорциям и размеру: фигура человека вытянута вверх
                int bw = (maxX - minX + 1) * STEP;
                int bh = (maxY - minY + 1) * STEP;

                if (cnt < 35) continue;
                if (bh < 40 || bh > h / 2) continue;
                if (bh < bw * 1.1f) continue;  // выше, чем шире
                if (bw > w / 3) continue;       // не весь экран

                Box b = new Box();
                b.x = minX * STEP;
                b.y = minY * STEP;
                b.w = bw;
                b.h = bh;
                b.cx = b.x + b.w * 0.5f;
                b.cy = b.y + b.h * 0.5f;
                out.add(b);
            }
        }
        return out.toArray(new Box[0]);
    }
}
