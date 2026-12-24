package com.enisoft.rrclone;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class GameState {
    public static final int GRID = 5;
    public static final int START_GOLD = 999999;
    public static final int START_GEMS = 999999;
    public static final int BASE_HP = 1000;

    public int playerHp = BASE_HP;
    public int enemyHp = BASE_HP;
    public int gold = START_GOLD;
    public int gems = START_GEMS;
    public int mana = 10;
    public int wave = 1;
    public int difficulty = 1; // 0 easy, 1 medium, 2 hard
    public boolean gameOver = false;
    public boolean win = false;
    public long startTime = System.currentTimeMillis();
    public Random rng = new Random();

    public Unit[][] grid = new Unit[GRID][GRID];
    public List<Unit> hand = new ArrayList<>();
    public List<Enemy> enemies = new ArrayList<>();
    public List<Unit> enemyUnits = new ArrayList<>();

    public void reset() {
        playerHp = BASE_HP;
        enemyHp = BASE_HP;
        gold = START_GOLD;
        gems = START_GEMS;
        mana = 10;
        wave = 1;
        gameOver = false;
        win = false;
        enemies.clear();
        enemyUnits.clear();
        hand.clear();
        for (int y = 0; y < GRID; y++)
            for (int x = 0; x < GRID; x++)
                grid[y][x] = null;
        startTime = System.currentTimeMillis();
        fillHand();
    }

    public void fillHand() {
        while (hand.size() < 4) {
            hand.add(Unit.randomCard(rng));
        }
    }

    public boolean canPlace(int x, int y, Unit u) {
        if (x < 0 || x >= GRID || y < 0 || y >= GRID) return false;
        if (grid[y][x] != null) return false;
        if (mana < u.cost) return false;
        return true;
    }

    public boolean place(int x, int y, Unit u) {
        if (!canPlace(x, y, u)) return false;
        grid[y][x] = u;
        mana -= u.cost;
        return true;
    }

    public boolean merge(int x1, int y1, int x2, int y2) {
        Unit a = grid[y1][x1];
        Unit b = grid[y2][x2];
        if (a == null || b == null) return false;
        if (!a.name.equals(b.name)) return false;
        if (a.level >= 3) return false;
        a.level++;
        a.hp = a.maxHp();
        a.damage = a.damageForLevel();
        grid[y2][x2] = null;
        return true;
    }
}
