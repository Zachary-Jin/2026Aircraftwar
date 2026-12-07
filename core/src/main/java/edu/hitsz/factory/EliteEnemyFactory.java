package edu.hitsz.factory;

import java.util.Random;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;

/**
 * 精英敌机工厂类
 * 负责创建精英敌机实例
 */
public class EliteEnemyFactory implements EnemyFactory {

    @Override
    public AbstractEnemy createEnemy(Random random) {
        int width = Sprite.of(EliteEnemy.class).width;
        int locationX = width / 2 + random.nextInt(Battlefield.WIDTH - width + 1);
        int locationY = (int) (random.nextDouble() * Battlefield.HEIGHT * 0.05);
        int speedX = 0;
        int speedY = 8;
        int hp = 60;
        return new EliteEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
