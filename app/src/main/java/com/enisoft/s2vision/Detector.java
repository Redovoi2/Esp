package com.enisoft.s2vision;

public class Detector {
    public static class Box {
        public int x, y, w, h;
        public float cx, cy;
    }

    private static final int STEP = 4;

    public Box[] detect(byte[] rgba, int w, int h, int stride) {
        int gw = w / STEP, gh = h / STEP;
        boolean[] mask = new boolean[gw * gh];

        int topCut = (int) (h * 0.15f) / STEP;
        int bottomCut = (int) (h * 0.68f) / STEP;

        for (int y = topCut; y < bottomCut; y++) {
            int row = (y * STEP) * stride;
            for (int x = 0; x < gw; x++) {
                int idx = row + (x * STEP) * 4;
                if (idx + 2 >= rgba.length) continue;
                int r = rgba[idx] & 0xFF;
                int g = rgba[idx + 1] & 0xFF;
                int b = rgba[idx + 2] & 0xFF;

                // Узкая маска под оливковый шлем/броню
                boolean olive = (r >= 55 && r <= 100 && g >= 60 && g <= 105 && b >= 25 && b <= 55 && g >= r + 5);
                // Узкая маска под тёмно-синий рукав
                boolean navy  = (r >= 30 && r <= 65 && g >= 40 && g <= 80 && b >= 65 && b <= 115 && b > r + 20);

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

                int bw = (maxX - minX + 1) * STEP;
                int bh = (maxY - minY + 1) * STEP;

                if (cnt < 60) continue;
                if (bh < 80 || bh > h / 2.2f) continue;
                if (bh < bw * 1.6f) continue;
                if (bw > w / 5) continue;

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
