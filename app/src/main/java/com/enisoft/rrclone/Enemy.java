package com.enisoft.rrclone;

public class Enemy {
    public float x, y;
    public float hp;
    public float maxHp;
    public float speed;
    public float damage;
    public boolean boss;
    public boolean dead = false;

    public Enemy(float x, float y, float hp, float speed, float damage, boolean boss) {
        this.x = x;
        this.y = y;
        this.hp = hp;
        this.maxHp = hp;
        this.speed = speed;
        this.damage = damage;
        this.boss = boss;
    }
}
