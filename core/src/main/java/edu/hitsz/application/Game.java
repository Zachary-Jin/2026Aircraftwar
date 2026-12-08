package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.factory.*;
import edu.hitsz.observer.PropObserver;
import edu.hitsz.prop.*;
import edu.hitsz.strategy.CircleShootStrategy;
import edu.hitsz.strategy.DirectShootStrategy;
import edu.hitsz.strategy.ShootStrategy;
import edu.hitsz.strategy.SpreadShootStrategy;

import java.util.*;
import static edu.hitsz.application.BattleFrame.Sound;

/** 纯 Java 战斗引擎。每个活动帧由一个线程推进一次。 */
public abstract class Game {
    private final String runId = UUID.randomUUID().toString();
    protected final Random random;
    private final List<Sound> sounds = new ArrayList<>();
    private int fireTicks;
    private BattleFrame.Result result;
    protected final HeroAircraft heroAircraft;
    protected final List<AbstractAircraft> enemyAircrafts;
    protected final List<BaseBullet> heroBullets;
    protected final List<BaseBullet> enemyBullets;
    protected final List<AbstractProp> props;
    protected final Difficulty difficulty;
    //敌机工厂实例（工厂方法模式）
    protected final EnemyFactory mobEnemyFactory = new MobEnemyFactory();
    protected final EnemyFactory eliteEnemyFactory = new EliteEnemyFactory();
    protected final EnemyFactory elitePlusEnemyFactory = new ElitePlusEnemyFactory();
    protected final EnemyFactory eliteProEnemyFactory = new EliteProEnemyFactory();
    protected final EnemyFactory bossEnemyFactory = new BossEnemyFactory();

    //屏幕中出现的敌机最大数量
    protected int enemyMaxNumber = 5;

    //敌机生成周期（每隔固定周期随机产生一种敌机）
    protected double enemySpawnCycle = 20;
    private int enemySpawnCounter = 0;

    //Boss敌机生成：由分数阈值触发
    protected int bossScoreThreshold = 500;
    private int lastBossScore = 0;
    //道具生成概率（精英敌机坠毁时）
    private final double propDropProbability = 0.3;

    //英雄机和敌机射击周期
    protected double heroShootCycle = 20;
    protected double enemyShootCycle = 20;
    private int heroShootCounter = 0;
    private int enemyShootCounter = 0;

    //游戏主循环帧数，用于难度递进钩子
    private int actionTick = 0;

    //当前玩家分数
    private int score = 0;

    protected Game(Difficulty difficulty, Random random) {
        this.difficulty = difficulty;
        this.random = random;
        heroAircraft = new HeroAircraft(Battlefield.WIDTH / 2, Battlefield.HEIGHT - Sprite.HERO.height, 0, 0, 100);
        enemyAircrafts = new ArrayList<>();
        heroBullets = new ArrayList<>();
        enemyBullets = new ArrayList<>();
        props = new ArrayList<>();
    }

    public static Game create(Difficulty level, long seed) {
        Random random = new Random(seed);
        return switch (level) {
            case EASY -> new EasyGame(random);
            case NORMAL -> new NormalGame(random);
            case HARD -> new HardGame(random);
        };
    }

    public void moveHero(int x, int y) {
        int halfW = Sprite.HERO.width / 2;
        int halfH = Sprite.HERO.height / 2;
        heroAircraft.setLocation(Math.max(halfW, Math.min(Battlefield.WIDTH - halfW, x)),
                Math.max(halfH, Math.min(Battlefield.HEIGHT - halfH, y)));
    }

    public BattleFrame step() {
        sounds.clear();
        if (result == null) {
            actionTick++;
            spawnEnemyAction();
            spawnBossAction();
            increaseDifficultyAction();
            shootAction();
            bulletsMoveAction();
            aircraftsMoveAction();
            propsMoveAction();
            if (fireTicks > 0 && --fireTicks == 0) heroAircraft.setShootStrategy(new DirectShootStrategy());
            crashCheckAction();
            postProcessAction();
            if (heroAircraft.getHp() == 0) {
                result = new BattleFrame.Result(runId, difficulty, score, "destroyed");
                sounds.add(Sound.OVER);
            }
        }
        List<BattleFrame.Item> items = new ArrayList<>();
        append(items, enemyBullets);
        append(items, heroBullets);
        append(items, enemyAircrafts);
        append(items, props);
        items.add(new BattleFrame.Item(Sprite.HERO, heroAircraft.getLocationX(), heroAircraft.getLocationY()));
        boolean boss = enemyAircrafts.stream().anyMatch(BossEnemy.class::isInstance);
        return new BattleFrame(Collections.unmodifiableList(items), Collections.unmodifiableList(new ArrayList<>(sounds)),
                actionTick % Battlefield.HEIGHT, score, heroAircraft.getHp(), boss, result);
    }

    private void append(List<BattleFrame.Item> items, List<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) {
            items.add(new BattleFrame.Item(Sprite.of(object.getClass()), object.getLocationX(), object.getLocationY()));
        }
    }

    protected void spawnEnemyAction() {
        enemySpawnCounter++;

        // 每隔固定周期，随机产生一种敌机（Boss除外），且只生成一架
        if (enemySpawnCounter >= enemySpawnCycle) {
            enemySpawnCounter = 0;
            if (enemyAircrafts.size() < enemyMaxNumber) {
                AbstractEnemy enemy = createEnemyByProbability();
                adjustEnemyByDifficulty(enemy);
                enemyAircrafts.add(enemy);
            }
        }
    }

    protected AbstractEnemy createEnemyByProbability() {
        double rand = random.nextDouble();
        EnemyFactory factory = selectEnemyFactory(rand);
        return factory.createEnemy(random);
    }

    protected EnemyFactory selectEnemyFactory(double rand) {
        if (rand < 0.4) {
            return mobEnemyFactory;
        } else if (rand < 0.65) {
            return eliteEnemyFactory;
        } else if (rand < 0.85) {
            return elitePlusEnemyFactory;
        }
        return eliteProEnemyFactory;
    }

    protected void adjustEnemyByDifficulty(AbstractEnemy enemy) {
        // 默认难度不额外调整，子类按需覆盖。
    }

    protected void spawnBossAction() {
        if (!canSpawnBoss()) {
            return;
        }
        // Boss敌机：玩家分数达到阈值时触发生成
        if (score - lastBossScore >= bossScoreThreshold) {
            lastBossScore += bossScoreThreshold;
            enemyAircrafts.add(createBossEnemy());

        }
    }

    protected boolean canSpawnBoss() {
        return true;
    }

    protected AbstractEnemy createBossEnemy() {
        return bossEnemyFactory.createEnemy(random);
    }

    protected void increaseDifficultyAction() {
        // 默认难度不随时间递进，子类按需覆盖。
    }

    protected int getActionTick() {
        return actionTick;
    }

    private void shootAction() {
        heroShootCounter++;
        enemyShootCounter++;
        if (heroShootCounter >= heroShootCycle) {
            heroShootCounter = 0;
            heroBullets.addAll(heroAircraft.shoot());
        }

        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            for (AbstractAircraft enemy : enemyAircrafts) {
                enemyBullets.addAll(enemy.shoot());
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
            bullet.finishMove();
        }
        for (BaseBullet bullet : enemyBullets) {
            bullet.forward();
            bullet.finishMove();
        }
    }

    private void aircraftsMoveAction() {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
            enemyAircraft.finishMove();
        }
    }

    private void propsMoveAction() {
        for (AbstractProp prop : props) {
            prop.forward();
        }
    }


    /**
     * 碰撞检测：
     * 1. 敌机攻击英雄
     * 2. 英雄攻击/撞击敌机
     * 3. 英雄获得补给
     */
    private void crashCheckAction() {
        // 敌机子弹攻击英雄机
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            if (bullet.crash(heroAircraft) || heroAircraft.crash(bullet)) {
                // 英雄机被敌机子弹击中
                heroAircraft.decreaseHp(bullet.getPower());
                sounds.add(Sound.HIT);
                bullet.vanish();

            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    // 已被其他子弹击毁的敌机，不再检测
                    // 避免多个子弹重复击毁同一敌机的判定
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    sounds.add(Sound.HIT);
                    // 敌机撞击到英雄机子弹
                    // 敌机损失一定生命值
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        // 使用AbstractEnemy的getScore()统一获取分数
                        if (enemyAircraft instanceof AbstractEnemy) {
                            score += ((AbstractEnemy) enemyAircraft).getScore();
                        }

                        // 道具掉落逻辑：不同敌机有不同的掉落概率和道具范围
                        if (enemyAircraft instanceof EliteEnemy) {
                            // 精英敌机：30%概率掉落道具（加血、火力、超级火力）
                            if (random.nextDouble() < propDropProbability) {
                                generateProp(enemyAircraft);
                            }
                        } else if (enemyAircraft instanceof ElitePlusEnemy) {
                            // 精锐敌机：50%概率掉落道具（4种，不含冰冻）
                            if (random.nextDouble() < 0.5) {
                                generateProp(enemyAircraft);
                            }
                        } else if (enemyAircraft instanceof EliteProEnemy) {
                            // 王牌敌机：70%概率掉落道具（全部5种）
                            if (random.nextDouble() < 0.7) {
                                generateProp(enemyAircraft);
                            }
                        } else if (enemyAircraft instanceof BossEnemy) {
                            // Boss敌机：必定掉落3个道具
                            for (int i = 0; i < 3; i++) {
                                generateProp(enemyAircraft);
                            }

                        }
                        // 普通敌机不掉落道具
                    }
                    break;
                }
            }
        }

        if (heroAircraft.notValid()) {
            return;
        }

        // 机身碰撞独立于子弹判定，已经击毁的敌机不再参与。
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid()
                    && (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft))) {
                enemyAircraft.vanish();
                heroAircraft.decreaseHp(heroAircraft.getHp());
                return;
            }
        }

        // 英雄机获得道具，道具生效
        for (AbstractProp prop : props) {
            if (prop.notValid()) {
                continue;
            }
            if (prop.crash(heroAircraft) || heroAircraft.crash(prop)) {
                // 英雄机拾取道具
                List<AbstractEnemy> enemiesBeforeProp = collectCurrentValidEnemies();
                registerPropObservers(prop);
                prop.activate();
                if (!(prop instanceof BombProp)) sounds.add(Sound.SUPPLY);
                collectBombScore(prop, enemiesBeforeProp);
                applyPropEffect(prop);
                prop.vanish();
            }
        }

    }

    private List<AbstractEnemy> collectCurrentValidEnemies() {
        List<AbstractEnemy> validEnemies = new ArrayList<>();
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft instanceof AbstractEnemy && !enemyAircraft.notValid()) {
                validEnemies.add((AbstractEnemy) enemyAircraft);
            }
        }
        return validEnemies;
    }

    private void registerPropObservers(AbstractProp prop) {
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft instanceof PropObserver) {
                prop.addObserver((PropObserver) enemyAircraft);
            }
        }
        for (BaseBullet bullet : enemyBullets) {
            if (bullet instanceof PropObserver) {
                prop.addObserver((PropObserver) bullet);
            }
        }
    }

    private void collectBombScore(AbstractProp prop, List<AbstractEnemy> enemiesBeforeProp) {
        if (!(prop instanceof BombProp)) {
            return;
        }
        for (AbstractEnemy enemyAircraft : enemiesBeforeProp) {
            if (enemyAircraft.notValid()) {
                score += enemyAircraft.getScore();
            }
        }
    }

    /**
     * 后处理：
     * 1. 删除无效的子弹
     * 2. 删除无效的敌机
     * 3. 删除无效的道具
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
    }

    /**
     * 生成道具（使用简单工厂模式）
     * 根据敌机类型确定可掉落的道具范围，随机生成一种道具
     * @param enemy 被击毁的敌机
     */
    private void generateProp(AbstractAircraft enemy) {
        // 根据敌机类型确定可掉落的道具种类
        PropFactory.PropType[] availableTypes;

        if (enemy instanceof ElitePlusEnemy) {
            // 精锐敌机：可掉落4种道具（不含冰冻）
            availableTypes = new PropFactory.PropType[]{
                    PropFactory.PropType.BLOOD,
                    PropFactory.PropType.FIRE,
                    PropFactory.PropType.FIRE_PLUS,
                    PropFactory.PropType.BOMB
            };
        } else if (enemy instanceof EliteProEnemy || enemy instanceof BossEnemy) {
            // 王牌敌机、Boss敌机：可掉落全部5种道具
            availableTypes = PropFactory.PropType.values();
        } else {
            // 精英敌机：掉落3种基础道具
            availableTypes = new PropFactory.PropType[]{
                    PropFactory.PropType.BLOOD,
                    PropFactory.PropType.FIRE,
                    PropFactory.PropType.FIRE_PLUS
            };
        }

        // 随机选择一种道具，使用简单工厂创建
        int index = (int) (random.nextDouble() * availableTypes.length);
        AbstractProp prop = PropFactory.createProp(
                availableTypes[index], enemy.getLocationX(), enemy.getLocationY()
        );
        props.add(prop);
    }

    /**
     * 应用道具效果
     * @param prop 被拾取的道具
     */
    private void applyPropEffect(AbstractProp prop) {
        if (prop instanceof BloodProp) {
            // 加血道具：恢复生命值
            BloodProp bloodProp = (BloodProp) prop;
            int currentHp = heroAircraft.getHp();
            int maxHp = 100; // 英雄机最大生命值
            int healAmount = bloodProp.getHealAmount();

            // 恢复生命值，但不超过最大值
            int newHp = Math.min(currentHp + healAmount, maxHp);
            heroAircraft.decreaseHp(currentHp - newHp); // 使用负数来恢复生命值

        } else if (prop instanceof FireProp) {
            // 火力道具：切换英雄机弹道为散射

            startFireEffect(new SpreadShootStrategy(), prop.getEffectDuration());

        } else if (prop instanceof FirePlusProp) {
            // 超级火力道具：切换英雄机弹道为环射

            startFireEffect(new CircleShootStrategy(), prop.getEffectDuration());

        } else if (prop instanceof BombProp) {
            // 炸弹道具：清除所有敌机和敌机子弹

            sounds.add(Sound.BOMB);


        }
    }

    private void startFireEffect(ShootStrategy strategy, int duration) {
        heroAircraft.setShootStrategy(strategy);
        fireTicks = duration;
    }
}
