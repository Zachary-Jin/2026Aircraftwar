package edu.hitsz.application;

import java.util.List;

/** 绘制层只读一帧。事件随当前帧交付，不能跨帧重复播放。 */
public record BattleFrame(List<Item> items, List<Sound> sounds, int scroll, int score,
                          int hp, boolean boss, Result result) {
    public record Item(Sprite sprite, int x, int y) {}
    public enum Sound { HIT, SUPPLY, BOMB, OVER }
    public record Result(String runId, Difficulty difficulty, int score, String endedReason) {}
}
