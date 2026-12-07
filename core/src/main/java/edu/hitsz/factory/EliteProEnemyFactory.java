package edu.hitsz.factory;

import java.util.Random;

import edu.hitsz.aircraft.AbstractEnemy;
import edu.hitsz.aircraft.EliteProEnemy;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;

/**
 * 王牌敌机工厂类
 * 负责创建王牌敌机实例
 */
public class EliteProEnemyFactory implements EnemyFactory {

    @Override
    public AbstractEnemy createEnemy(Random random) {
        int width = Sprite.of(EliteProEnemy.class).width;
        int locationX = width / 2 + random.nextInt(Battlefield.WIDTH - width + 1);
        int locationY = (int) (random.nextDouble() * Battlefield.HEIGHT * 0.05);
        int speedX = 3;  // 王牌敌机可左右移动
        int speedY = 5;
        int hp = 100;
        return new EliteProEnemy(locationX, locationY, speedX, speedY, hp);
    }
}
