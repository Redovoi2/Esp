package com.enisoft.rrclone;

import java.util.Random;

public class Unit {
    public String name;
    public int cost;
    public int level = 1;
    public float hp;
    public float damage;
    public float range;
    public float fireRate; // shots per second
    public float cooldown = 0;
    public int tx, ty; // grid pos (for enemy bots)
    public float x, y; // pixel pos (for enemy bots)
    public boolean isEnemy = false;

    public Unit(String name, int cost, float hp, float damage, float range, float fireRate) {
        this.name = name;
        this.cost = cost;
        this.hp = hp;
        this.damage = damage;
        this.range = range;
        this.fireRate = fireRate;
        this.maxHpBase = hp;
        this.damageBase = damage;
    }

    public float maxHpBase = 100;
    public float damageBase = 10;

    public float maxHp() { return maxHpBase * (1f + (level - 1) * 0.7f); }
    public float damageForLevel() { return damageBase * (1f + (level - 1) * 0.8f); }

    public static Unit randomCard(Random rng) {
        switch (rng.nextInt(6)) {
            case 0: return new Unit("Archer", 2, 60, 12, 180, 1.5f);
            case 1: return new Unit("Tank", 4, 180, 8, 120, 0.8f);
            case 2: return new Unit("Mage", 3, 70, 22, 220, 1.0f);
            case 3: return new Unit("Healer", 3, 80, 0, 160, 0.5f);
            case 4: return new Unit("Frost", 3, 75, 10, 170, 1.2f);
            default: return new Unit("Lancer", 2, 65, 15, 140, 1.3f);
        }
    }
}
