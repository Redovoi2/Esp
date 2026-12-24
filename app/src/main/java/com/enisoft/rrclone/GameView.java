package com.enisoft.rrclone;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class GameView extends View {
    private GameState state = new GameState();
    private Paint paint = new Paint();
    private Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;
    private long lastTick = 0;
    private int selectedHand = -1;
    private float cellSize;
    private float gridLeft, gridTop;
    private LinearLayout menu;
    private TextView info;
    private Button speedBtn;

    public GameView(Context c) {
        super(c);
        paint.setAntiAlias(true);
        state.reset();
    }

    public GameState getState() { return state; }
    public void setState(GameState s) { state = s; }

    public void setMenu(LinearLayout m) {
        menu = m;
        menu.setBackgroundColor(Color.argb(220, 0, 0, 0));
    }

    public void hideMenu() {
        if (menu != null) menu.setVisibility(View.GONE);
    }

    public void resume() {
        running = true;
        lastTick = System.currentTimeMillis();
        handler.postDelayed(tick, 16);
    }

    public void pause() {
        running = false;
        handler.removeCallbacks(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            long now = System.currentTimeMillis();
            float dt = (now - lastTick) / 1000f;
            lastTick = now;
            update(dt);
            invalidate();
            handler.postDelayed(this, 16);
        }
    };

    private void update(float dt) {
        if (state.gameOver) return;

        // mana regen
        state.mana = Math.min(20, state.mana + (int)(dt * 3));

        // player towers attack enemies
        for (int y = 0; y < GameState.GRID; y++) {
            for (int x = 0; x < GameState.GRID; x++) {
                Unit u = state.grid[y][x];
                if (u == null) continue;
                u.cooldown -= dt;
                if (u.name.equals("Healer")) {
                    // heal lowest hp ally
                    Unit lowest = null;
                    float lhp = 1e9f;
                    for (int yy = 0; yy < GameState.GRID; yy++)
                        for (int xx = 0; xx < GameState.GRID; xx++) {
                            Unit a = state.grid[yy][xx];
                            if (a != null && a.hp < lhp) { lhp = a.hp; lowest = a; }
                        }
                    if (lowest != null && u.cooldown <= 0) {
                        lowest.hp = Math.min(lowest.maxHp(), lowest.hp + 8 * u.level);
                        u.cooldown = 1f / u.fireRate;
                    }
                    continue;
                }
                if (u.cooldown <= 0) {
                    Enemy target = nearestEnemy(u);
                    if (target != null) {
                        target.hp -= u.damageForLevel();
                        if (target.hp <= 0) target.dead = true;
                        u.cooldown = 1f / u.fireRate;
                    }
                }
            }
        }

        // enemies move toward base
        for (Enemy e : state.enemies) {
            e.x += e.speed * dt;
            if (e.x > gridLeft + GameState.GRID * cellSize) {
                state.playerHp -= (int)e.damage;
                e.dead = true;
            }
        }
        state.enemies.removeIf(e -> e.dead);
        if (state.playerHp <= 0) {
            state.playerHp = 0;
            state.gameOver = true;
            state.win = false;
        }

        // bots place units & attack
        botUpdate(dt);

        // waves
        if (state.enemies.isEmpty()) {
            spawnWave();
        }
        if (state.enemyHp <= 0) {
            state.enemyHp = 0;
            state.gameOver = true;
            state.win = true;
        }
    }

    private Enemy nearestEnemy(Unit u) {
        Enemy best = null;
        float bd = 1e9f;
        for (Enemy e : state.enemies) {
            float dx = e.x - (gridLeft + (u.tx + 0.5f) * cellSize);
            float dy = e.y - (gridTop + (u.ty + 0.5f) * cellSize);
            float d = (float)Math.sqrt(dx*dx + dy*dy);
            if (d < u.range && d < bd) { bd = d; best = e; }
        }
        return best;
    }

    private void spawnWave() {
        int count = 3 + state.wave + state.difficulty * 2;
        float mult = 1f + (state.wave - 1) * 0.15f + state.difficulty * 0.4f;
        for (int i = 0; i < count; i++) {
            float x = gridLeft - 60 - i * 40;
            float y = gridTop + (GameState.GRID * cellSize) * (0.3f + 0.4f * state.rng.nextFloat());
            boolean boss = (i == 0 && state.wave % 5 == 0);
            float hp = (boss ? 250 : 60) * mult;
            float speed = 40 + state.difficulty * 15 + state.rng.nextFloat() * 20;
            float dmg = 10 * mult;
            state.enemies.add(new Enemy(x, y, hp, speed, dmg, boss));
        }
        state.wave++;
    }

    private void botUpdate(float dt) {
        // simple bot: has mana and spawns enemies every 2s
        botTimer -= dt;
        if (botTimer <= 0) {
            botTimer = 2f - state.difficulty * 0.4f;
            float mult = 1f + (state.wave - 1) * 0.15f + state.difficulty * 0.4f;
            state.enemies.add(new Enemy(gridLeft - 40, gridTop + cellSize * 2.5f,
                    50 * mult, 50 + state.difficulty * 20, 10 * mult, false));
        }
        // enemy units attack base
        for (Unit eu : state.enemyUnits) {
            eu.cooldown -= dt;
            if (eu.cooldown <= 0) {
                state.playerHp -= (int)eu.damageForLevel();
                eu.cooldown = 1f;
            }
        }
    }
    private float botTimer = 1f;

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawColor(Color.rgb(20, 28, 36));
        int w = getWidth(), h = getHeight();
        cellSize = Math.min(w, h) / (GameState.GRID + 1.4f);
        gridLeft = (w - GameState.GRID * cellSize) / 2f;
        gridTop = (h - GameState.GRID * cellSize) / 2f;

        // grid
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Color.rgb(60, 80, 100));
        for (int i = 0; i <= GameState.GRID; i++) {
            canvas.drawLine(gridLeft + i*cellSize, gridTop, gridLeft + i*cellSize, gridTop + GameState.GRID*cellSize, paint);
            canvas.drawLine(gridLeft, gridTop + i*cellSize, gridLeft + GameState.GRID*cellSize, gridTop + i*cellSize, paint);
        }

        // enemy path
        paint.setColor(Color.rgb(180, 60, 60));
        canvas.drawRect(gridLeft - 90, gridTop, gridLeft - 50, gridTop + GameState.GRID * cellSize, paint);

        // units
        for (int y = 0; y < GameState.GRID; y++) {
            for (int x = 0; x < GameState.GRID; x++) {
                Unit u = state.grid[y][x];
                if (u == null) continue;
                float cx = gridLeft + (x + 0.5f) * cellSize;
                float cy = gridTop + (y + 0.5f) * cellSize;
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(unitColor(u));
                canvas.drawCircle(cx, cy, cellSize * 0.32f, paint);

                // hp bar
                paint.setColor(Color.GREEN);
                float hpFrac = Math.max(0, u.hp / u.maxHp());
                canvas.drawRect(cx - cellSize*0.3f, cy + cellSize*0.35f,
                        cx - cellSize*0.3f + cellSize*0.6f*hpFrac, cy + cellSize*0.4f, paint);

                // level
                paint.setColor(Color.WHITE);
                paint.setTextSize(cellSize * 0.2f);
                canvas.drawText("Lv" + u.level, cx - cellSize*0.18f, cy - cellSize*0.38f, paint);
                canvas.drawText(u.name, cx - cellSize*0.35f, cy, paint);
            }
        }

        // enemies
        paint.setStyle(Paint.Style.FILL);
        for (Enemy e : state.enemies) {
            paint.setColor(e.boss ? Color.rgb(255, 80, 80) : Color.rgb(220, 120, 100));
            canvas.drawCircle(e.x, e.y, cellSize * (e.boss ? 0.25f : 0.16f), paint);
            paint.setColor(Color.RED);
            float frac = Math.max(0, e.hp / e.maxHp);
            canvas.drawRect(e.x - cellSize*0.2f, e.y - cellSize*0.25f,
                    e.x - cellSize*0.2f + cellSize*0.4f*frac, e.y - cellSize*0.2f, paint);
        }

        // HUD
        paint.setColor(Color.WHITE);
        paint.setTextSize(32f);
        canvas.drawText("HP: " + state.playerHp, 20, 40, paint);
        canvas.drawText("Mana: " + state.mana, 20, 80, paint);
        canvas.drawText("Wave: " + state.wave, 20, 120, paint);
        canvas.drawText("Gold: " + state.gold, 20, 160, paint);
        canvas.drawText("Gems: " + state.gems, 20, 200, paint);

        // hand
        float handY = h - 100;
        float cardW = 140, cardH = 80;
        for (int i = 0; i < state.hand.size(); i++) {
            Unit u = state.hand.get(i);
            float x = 20 + i * (cardW + 10);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(i == selectedHand ? Color.rgb(80, 120, 80) : Color.rgb(60, 70, 85));
            canvas.drawRect(x, handY, x + cardW, handY + cardH, paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(22f);
            canvas.drawText(u.name, x + 10, handY + 30, paint);
            canvas.drawText(u.cost + " mana", x + 10, handY + 60, paint);
        }

        if (state.gameOver) {
            paint.setColor(Color.argb(200, 0, 0, 0));
            canvas.drawRect(0, 0, w, h, paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(64f);
            String msg = state.win ? "VICTORY!" : "GAME OVER";
            canvas.drawText(msg, w/2f - 140, h/2f, paint);
        }
    }

    private int unitColor(Unit u) {
        switch (u.name) {
            case "Archer": return Color.rgb(100, 200, 120);
            case "Tank": return Color.rgb(90, 140, 200);
            case "Mage": return Color.rgb(170, 120, 220);
            case "Healer": return Color.rgb(240, 220, 120);
            case "Frost": return Color.rgb(120, 220, 240);
            default: return Color.rgb(200, 160, 100);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (state.gameOver) {
            if (e.getAction() == MotionEvent.ACTION_DOWN) {
                state.reset();
                invalidate();
            }
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            float x = e.getX(), y = e.getY();
            int h = getHeight();
            // hand select
            if (y > h - 100) {
                int idx = (int)((x - 20) / 150);
                if (idx >= 0 && idx < state.hand.size()) selectedHand = idx;
                return true;
            }
            // grid place
            int gx = (int)((x - gridLeft) / cellSize);
            int gy = (int)((y - gridTop) / cellSize);
            if (gx >= 0 && gx < GameState.GRID && gy >= 0 && gy < GameState.GRID && selectedHand >= 0) {
                Unit u = state.hand.get(selectedHand);
                if (state.canPlace(gx, gy, u)) {
                    state.grid[gy][gx] = u;
                    state.mana -= u.cost;
                    state.hand.remove(selectedHand);
                    state.fillHand();
                    selectedHand = -1;
                }
            }
        }
        return true;
    }
}
