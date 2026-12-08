package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.bullet.*;
import edu.hitsz.prop.*;
import java.util.HashMap;
import java.util.Map;

/** 原图在 512×768 战场内的逻辑尺寸，碰撞无需解码图片。 */
public enum Sprite {
    HERO(HeroAircraft.class, 100, 83),
    MOB(MobEnemy.class, 75, 50),
    ELITE(EliteEnemy.class, 105, 68),
    ELITE_PLUS(ElitePlusEnemy.class, 105, 68),
    ELITE_PRO(EliteProEnemy.class, 100, 83),
    BOSS(BossEnemy.class, 300, 200),
    HERO_BULLET(HeroBullet.class, 10, 25),
    ENEMY_BULLET(EnemyBullet.class, 10, 18),
    BLOOD(BloodProp.class, 33, 30),
    BOMB(BombProp.class, 34, 34),
    FIRE(FireProp.class, 35, 33),
    FIRE_PLUS(FirePlusProp.class, 34, 34),
    FREEZE(FreezeProp.class, 35, 35);

    public final int width;
    public final int height;
    private final Class<?> type;
    private static final Map<Class<?>, Sprite> TYPES = new HashMap<>();

    static {
        for (Sprite sprite : values()) {
            TYPES.put(sprite.type, sprite);
        }
    }

    Sprite(Class<?> type, int width, int height) {
        this.type = type;
        this.width = width;
        this.height = height;
    }

    public static Sprite of(Class<?> type) {
        Sprite sprite = TYPES.get(type);
        if (sprite == null) throw new IllegalArgumentException(type.getName());
        return sprite;
    }
}
