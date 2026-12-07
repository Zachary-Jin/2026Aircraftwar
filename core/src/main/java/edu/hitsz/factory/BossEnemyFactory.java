package edu.hitsz.factory;

import java.util.Random;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;

/**
 * Boss敌机工厂类
 * 负责创建Boss敌机实例
 */
public class BossEnemyFactory implements EnemyFactory {

    @Override
    public AbstractEnemy createEnemy(Random random) {
        int width = Sprite.of(BossEnemy.class).width;
        int locationX = width / 2 + random.nextInt(Battlefield.WIDTH - width + 1);
        int locationY = Sprite.BOSS.height / 2;
        int speedX = 3;  // Boss仅左右移动
        int speedY = 0;
        int hp = 200;
        return new BossEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
