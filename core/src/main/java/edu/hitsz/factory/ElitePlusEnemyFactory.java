package edu.hitsz.factory;

import java.util.Random;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.ElitePlusEnemy;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;

/**
 * 精锐敌机工厂类
 * 负责创建精锐敌机实例
 */
public class ElitePlusEnemyFactory implements EnemyFactory {

    @Override
    public AbstractEnemy createEnemy(Random random) {
        int width = Sprite.of(ElitePlusEnemy.class).width;
        int locationX = width / 2 + random.nextInt(Battlefield.WIDTH - width + 1);
        int locationY = (int) (random.nextDouble() * Battlefield.HEIGHT * 0.05);
        int speedX = 2;  // 精锐敌机可左右移动
        int speedY = 6;
        int hp = 80;
        return new ElitePlusEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
