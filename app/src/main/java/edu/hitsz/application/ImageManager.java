package edu.hitsz.application;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.SparseArray;

import edu.hitsz.aircraftwar.R;

/** 缓存应用资源中的原始像素，绘制线程只读位图。 */
public final class ImageManager {
    private final Resources resources;
    private final SparseArray<Bitmap> cache = new SparseArray<>();

    public ImageManager(Resources resources) {
        this.resources = resources;
    }

    public Bitmap get(int resource) {
        Bitmap bitmap = cache.get(resource);
        if (bitmap == null) {
            bitmap = BitmapFactory.decodeResource(resources, resource);
            cache.put(resource, bitmap);
        }
        return bitmap;
    }

    public Bitmap sprite(Sprite sprite) {
        return get(switch (sprite) {
            case HERO -> R.drawable.hero;
            case MOB -> R.drawable.mob;
            case ELITE -> R.drawable.elite;
            case ELITE_PLUS -> R.drawable.elite_plus;
            case ELITE_PRO -> R.drawable.elite_pro;
            case BOSS -> R.drawable.boss;
            case HERO_BULLET -> R.drawable.bullet_hero;
            case ENEMY_BULLET -> R.drawable.bullet_enemy;
            case BLOOD -> R.drawable.prop_blood;
            case BOMB -> R.drawable.prop_bomb;
            case FIRE -> R.drawable.prop_bullet;
            case FIRE_PLUS -> R.drawable.prop_bullet_plus;
            case FREEZE -> R.drawable.prop_freeze;
        });
    }

    public void preload() {
        int[] ids = {R.drawable.bg, R.drawable.bg2, R.drawable.bg3, R.drawable.hero,
                R.drawable.mob, R.drawable.elite, R.drawable.elite_plus, R.drawable.elite_pro,
                R.drawable.boss, R.drawable.bullet_hero, R.drawable.bullet_enemy,
                R.drawable.prop_blood, R.drawable.prop_bomb, R.drawable.prop_bullet,
                R.drawable.prop_bullet_plus, R.drawable.prop_freeze};
        for (int id : ids) {
            get(id);
        }
    }
}
