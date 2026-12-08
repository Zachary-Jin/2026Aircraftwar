package edu.hitsz.application;

import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.bullet.HeroBullet;
import java.util.Random;
import org.junit.Test;
import static org.junit.Assert.*;

public class GameTest {
    @Test public void bodyCollisionEndsOnceEvenWithoutBullets() {
        Game game = new EasyGame(new Random(1));
        game.moveHero(200, 400);
        game.enemyAircrafts.add(new MobEnemy(200, 400, 0, 0, 30));
        BattleFrame first = game.step();
        assertEquals(0, first.hp());
        assertEquals("destroyed", first.result().endedReason());
        assertEquals(first.result(), game.step().result());
        assertTrue(game.step().sounds().isEmpty());
        assertEquals(100, Game.create(Difficulty.EASY, 1).step().hp());
    }

    @Test public void oneBulletScoresOneEnemy() {
        Game game = new EasyGame(new Random(1));
        game.heroBullets.add(new HeroBullet(200, 100, 0, 0, 30));
        game.enemyAircrafts.add(new MobEnemy(200, 100, 0, 0, 30));
        game.enemyAircrafts.add(new MobEnemy(200, 100, 0, 0, 30));
        int expectedScore = ((MobEnemy) game.enemyAircrafts.get(0)).getScore();
        assertEquals(expectedScore, game.step().score());
        assertEquals(1, game.enemyAircrafts.size());
        assertTrue(game.heroBullets.isEmpty());
    }

    @Test public void repeatedFreezeRestoresBaseSpeedAfterActiveTicks() {
        EliteEnemy enemy = new EliteEnemy(100, 100, 0, 5, 30);
        enemy.stopTemporarily(80);
        enemy.finishMove();
        enemy.stopTemporarily(80);
        assertEquals(0, enemy.getSpeedY());
        enemy.finishMove();
        assertEquals(0, enemy.getSpeedY());
        enemy.finishMove();
        assertEquals(5, enemy.getSpeedY());
    }

    @Test public void clampUsesSpriteBoundsAndSeedReplaysTheWave() {
        Game left = Game.create(Difficulty.NORMAL, 11);
        Game right = Game.create(Difficulty.NORMAL, 11);
        left.moveHero(-100, 9999);
        right.moveHero(-100, 9999);
        for (int tick = 0; tick < 180; tick++) {
            BattleFrame frame = left.step();
            assertEquals(frame.items(), right.step().items());
            BattleFrame.Item hero = frame.items().get(frame.items().size() - 1);
            assertEquals(Sprite.HERO.width / 2, hero.x());
            assertEquals(Battlefield.HEIGHT - Sprite.HERO.height / 2, hero.y());
        }
    }
}
