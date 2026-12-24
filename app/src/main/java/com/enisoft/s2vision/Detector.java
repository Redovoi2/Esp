package com.enisoft.s2vision;

public class Detector {
    public static class Box {
        public int x, y, w, h;
        public float cx, cy;
    }

    private static final int R_MIN = 150, G_MAX = 80, B_MAX = 80;

    public Box[] detect(byte[] rgba, int w, int h, int stride) {
        final int step = 4;
        int gw = w / step, gh = h / step;
        boolean[] mask = new boolean[gw * gh];

        for (int y = 0; y < gh; y++) {
            int row = (y * step) * stride;
            for (int x = 0; x < gw; x++) {
                int idx = row + (x * step) * 4;
                if (idx + 2 >= rgba.length) continue;
                int r = rgba[idx] & 0xFF, g = rgba[idx + 1] & 0xFF, b = rgba[idx + 2] & 0xFF;
                if (r >= R_MIN && g <= G_MAX && b <= B_MAX) mask[y * gw + x] = true;
            }
        }

        boolean[] vis = new boolean[gw * gh];
        java.util.ArrayList<Box> out = new java.util.ArrayList<>();
        int[] qx = new int[gw * gh], qy = new int[gw * gh];

        for (int y = 0; y < gh; y++) for (int x = 0; x < gw; x++) {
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
                    if (mask[ni] && !vis[ni]) { vis[ni] = true; qx[tail] = nx; qy[tail] = ny; tail++; }
                }
            }
            if (cnt < 20) continue;
            Box b = new Box();
            b.x = minX * step; b.y = minY * step;
            b.w = (maxX - minX + 1) * step; b.h = (maxY - minY + 1) * step;
            if (b.h < 10 || b.h > h / 2 || b.h < b.w * 0.8f) continue;
            b.cx = b.x + b.w * 0.5f; b.cy = b.y + b.h * 0.5f;
            out.add(b);
        }
        return out.toArray(new Box[0]);
    }
}
