package org.plugin.hardmore.entities.goals;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * 全てのスキルの基底クラス。
 * 確率、発動時間、クールダウンなどの基本プロパティを保持します。
 */
public class AbstractSkill extends Goal {

    public final Mob self; // スキルを使用するMobのインスタンス
    public double probability; // スキルの基礎選択確率
    public final int activeTime; // スキルの実行継続ティック (この間は他のスキルが予約されるなど、アクティブ状態として扱われる)
    public boolean ticking = false; // スキルが現在実行中かどうか
    public final int additionCooltime; // スキル終了後に SkillHandler のクールダウンに加算される追加ティック
    public int level = 1; // スキルのレベル
    protected double activationRange = -1; // 発動可能射程 (-1は無制限)

    /**
     * @param self 使用するエンティティ
     * @param probability 基本確率
     * @param activeTime 実行継続時間
     * @param additionCooltime 終了後の追加待機時間
     */
    protected AbstractSkill(Mob self, double probability, int activeTime, int additionCooltime) {
        this.self = self;
        this.probability = probability;
        this.activeTime = activeTime;
        this.additionCooltime = additionCooltime;
    }

    protected AbstractSkill(Mob self, double probability, int activeTime, int additionCooltime, double activationRange) {
        this(self, probability, activeTime, additionCooltime);
        this.activationRange = activationRange;
    }

    public void setActivationRange(double range) {
        this.activationRange = range;
    }

    public void setProbability(double probability) {
        this.probability = probability;
    }

    public void setLevel(int level) {
        this.level = level;
        this.onLevelSet();
    }

    protected void onLevelSet() {
        // サブクラスでレベルに応じた性能調整を行うためにオーバーライドします
    }

    public int getLevel() {
        return this.level;
    }

    public double GetProbability() { return this.probability; } 
    public int GetActiveTime() { return this.activeTime; } 
    public int GetAdditionCooltime() { return this.additionCooltime; } 
    
    public boolean init() {
        this.ticking = false;
        return true;
    }

    protected boolean baseRule() {
        return self != null && self.isAlive() && self.getTarget() != null;
    }

    protected boolean InSight(LivingEntity Target) { 
        return self.hasLineOfSight(Target);
    }

    public boolean needsMoveFlag() {
        return false;
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean canUse() {
        if (!baseRule()) return false;
        if (activationRange > 0) {
            LivingEntity target = self.getTarget();
            if (target == null || self.distanceTo(target) > activationRange) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return this.ticking;
    }

    @Override
    public void stop() {
        this.ticking = false;
    }
}
