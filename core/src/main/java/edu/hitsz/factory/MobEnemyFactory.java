package edu.hitsz.factory;

import java.util.Random;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;

/**
 * 普通敌机工厂类
 * 负责创建普通敌机实例
 */
public class MobEnemyFactory implements EnemyFactory {

    @Override
    public AbstractEnemy createEnemy(Random random) {
        int width = Sprite.of(MobEnemy.class).width;
        int locationX = width / 2 + random.nextInt(Battlefield.WIDTH - width + 1);
        int locationY = (int) (random.nextDouble() * Battlefield.HEIGHT * 0.05);
        int speedX = 0;
        int speedY = 10;
        int hp = 30;
        return new MobEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
