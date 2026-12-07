package edu.hitsz.basic;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.application.Sprite;
import edu.hitsz.application.Battlefield;




/**
 * 可飞行对象的基类
 * @author hitsz
 */
public abstract class AbstractFlyingObject {

    //locationX,locationY为图片中心位置坐标
    protected int locationX;
    protected int locationY;

    // x,y轴基础速度，临时道具效果通过倍率生效。
    protected int speedX;
    protected int speedY;

    //有效（生存）标记，标记为 false的对象会在下次刷新时清除
    protected boolean isValid = true;
    private int effectTicks;
    private double speedMultiplier = 1.0;

    public AbstractFlyingObject() {
    }

    public AbstractFlyingObject(int locationX, int locationY, int speedX, int speedY) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
    }

    /**
     * 可飞行对象根据速度移动
     * 若飞行对象触碰到横向边界，横向速度反向
     */
    public void forward() {
        moveWithHorizontalBounce(1);
    }

    protected void moveWithHorizontalBounce(int steps) {
        double multiplier = activeSpeedMultiplier();
        int horizontalSpeed = (int) Math.round(speedX * multiplier);
        locationX += horizontalSpeed * steps;
        locationY += (int) Math.round(speedY * multiplier) * steps;
        if (horizontalSpeed != 0 && (locationX <= 0 || locationX >= Battlefield.WIDTH)) {
            speedX = -speedX;
        }
    }

    /**
     * 碰撞检测，当对方坐标进入我方范围，判定我方击中<br>
     * 对方与我方覆盖区域有交叉即判定撞击。
     *  <br>
     * 非飞机对象区域：
     *  横向，[x - width/2, x + width/2]
     *  纵向，[y - height/2, y + height/2]
     *  <br>
     * 飞机对象区域：
     *  横向，[x - width/2, x + width/2]
     *  纵向，[y - height/4, y + height/4]
     *
     * @param flyingObject 撞击对方
     * @return true: 我方被击中; false 我方未被击中
     */
    public boolean crash(AbstractFlyingObject flyingObject) {
        // 缩放因子，用于控制 y轴方向区域范围
        int factor = this instanceof AbstractAircraft ? 2 : 1; //我方
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;//对方

        //对方坐标、宽度、高度
        int x = flyingObject.getLocationX();
        int y = flyingObject.getLocationY();
        int fWidth = flyingObject.getWidth();
        int fHeight = flyingObject.getHeight();

        return x + (fWidth+this.getWidth())/2 > locationX
                && x - (fWidth+this.getWidth())/2 < locationX
                && y + ( fHeight/fFactor+this.getHeight()/factor )/2 > locationY
                && y - ( fHeight/fFactor+this.getHeight()/factor )/2 < locationY;
    }

    public int getLocationX() {
        return locationX;
    }

    public int getLocationY() {
        return locationY;
    }

    public void setLocation(double locationX, double locationY){
        this.locationX = (int) locationX;
        this.locationY = (int) locationY;
    }

    public int getSpeedY() {
        return (int) Math.round(speedY * activeSpeedMultiplier());
    }

    public int getSpeedX() {
        return (int) Math.round(speedX * activeSpeedMultiplier());
    }

    public void setSpeed(int speedX, int speedY) {
        this.speedX = speedX;
        this.speedY = speedY;
    }

    public void increaseSpeed(double multiplier) {
        this.speedX = (int) Math.round(this.speedX * multiplier);
        this.speedY = (int) Math.round(this.speedY * multiplier);
    }

    public void stopPermanently() {
        setSpeed(0, 0);
        effectTicks = 0;
    }

    public void stopTemporarily(long millis) { slowTemporarily(0, millis); }

    public void slowTemporarily(double multiplier, long millis) {
        speedMultiplier = multiplier;
        effectTicks = (int) ((millis + Battlefield.STEP_MS - 1) / Battlefield.STEP_MS);
    }

    // 每个活动帧只递减一次，切后台不会消耗道具时间。
    public void finishMove() { if (effectTicks > 0) effectTicks--; }

    private double activeSpeedMultiplier() { return effectTicks > 0 ? speedMultiplier : 1.0; }
    public int getWidth() { return Sprite.of(getClass()).width; }
    public int getHeight() { return Sprite.of(getClass()).height; }

    /**
     * 标记消失
     * isValid = false.
     * notValid() => true.
     */
    public void vanish() {
        isValid = false;
    }

    public boolean notValid() {
        return !this.isValid;
    }

}
