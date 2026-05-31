package org.plugin.hardmore.entities.goals;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.utility.Progress;
import org.plugin.hardmore.utility.utility;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * モブの独自スキルを管理するゴールクラス。
 * 複数の AbstractSkill を登録し、確率とクールタイムに基づいて実行を制御します。
 */
public class SkillHandler extends Goal {

    public Mob self;
    public List<AbstractSkill> skills = new ArrayList<>();
    protected AbstractSkill currentSkill = new DummyAction();
    public final Progress SkillProgress;
    public int minimumModifiredCooldown; // スキル発動クールタイムの最小値
    public int level = 1;
    protected int progressMultiplier = 1;

    /**
     * @param self スキルを使用するモブ
     * @param maxCooldown クールタイムの最大基本値
     * @param minimumCooldown クールタイムの最小保証値
     */
    public SkillHandler(Mob self, int maxCooldown, int minimumCooldown) {
        this.SkillProgress = new Progress(0, maxCooldown, -1);
        this.minimumModifiredCooldown = minimumCooldown;
        this.self = self;
        SkillProgress.setCurrent(getRandomCooldown());
    }

    public SkillHandler(Mob self, int maxCooldown, int minimumCooldown, int level) {
        this(self, maxCooldown, minimumCooldown);
        this.setLevel(level);
    }

    public void setLevel(int level) {
        this.level = level;
        for (AbstractSkill skill : skills) {
            skill.setLevel(level);
        }
    }

    public void setProgressMultiplier(int multiplier) {
        this.progressMultiplier = Math.max(1, multiplier);
    }

    /**
     * 新しいスキルを登録します。
     */
    public void register(AbstractSkill skill) {
        skill.setLevel(this.level);
        skills.add(skill);
    }

    public boolean hasSkill(Class<? extends AbstractSkill> skillClass) {
        return skills.stream().anyMatch(s -> skillClass.isInstance(s));
    }

    /**
     * 現在使用可能なスキルのリストを取得します。
     */
    public List<AbstractSkill> getActiveSkills() {
        List<AbstractSkill> activeSkills = new ArrayList<>();
        for (AbstractSkill skill : skills) {
            if (skill.canUse()) {
                activeSkills.add(skill);
            }
        }
        return activeSkills;
    }

    /**
     * 重みに基づいたスキル選択用のリストを作成します。
     */
    public List<WeightedElement<AbstractSkill>> skillsWithProbability(List<AbstractSkill> withSkills) {
        List<WeightedElement<AbstractSkill>> activeSkills = new ArrayList<>();
        for (AbstractSkill skill : withSkills) {
            activeSkills.add(new WeightedElement<>(skill, skill.GetProbability()));
        }
        return activeSkills;
    }

    /**
     * 次のスキルのためのランダムなクールダウン時間を計算します。
     */
    public int getRandomCooldown() {
        return utility.minimum(utility.random.nextInt(SkillProgress.getModifiedMin(), SkillProgress.getModifiedMax()) + currentSkill.GetAdditionCooltime(), minimumModifiredCooldown) + currentSkill.GetActiveTime();
    }

    public boolean forceSkill(String skillName) {
        for (AbstractSkill skill : skills) {
            String className = skill.getClass().getSimpleName().toLowerCase();
            if (className.contains(skillName.toLowerCase())) {
                // すでに実行中のスキルがあれば停止
                if (this.currentSkill != null && this.currentSkill.ticking) {
                    this.currentSkill.stop();
                }
                
                // ターゲットを強制的に設定（いない場合に備えて）
                if (self.getTarget() == null) {
                    List<net.minecraft.world.entity.player.Player> players = self.level().getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, self.getBoundingBox().inflate(128.0));
                    if (!players.isEmpty()) {
                        self.setTarget(players.get(0));
                    }
                }

                if (skill.init()) {
                    this.currentSkill = skill;
                    skill.start();
                    SkillHistory.log(self, skill);
                    SkillProgress.setCurrent(getRandomCooldown());
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void start() {
        List<AbstractSkill> activeSkills = getActiveSkills();
        if (activeSkills.isEmpty()) {
            SkillProgress.setCurrent(20);
            return;
        }

        // 確率に基づいてスキルを抽選
        AbstractSkill selectedSkill = utility.getRandomByProbability(skillsWithProbability(activeSkills), utility.random);

        if (selectedSkill != null) {
            if (selectedSkill.init()) {
                this.currentSkill = selectedSkill;
                selectedSkill.start();
                SkillHistory.log(self, selectedSkill);
                SkillProgress.setCurrent(getRandomCooldown());
                // デバッグ用出力
                // System.out.println("SKILL - " + this.currentSkill + " | " + LocalDateTime.now() + " | " + SkillProgress.getCurrent());
            } else {
                SkillProgress.setCurrent(20);
            }
        } else {
            SkillProgress.setCurrent(20);
        }
    }

    @Override
    public boolean canUse() {
        // ターゲットが生存しており、かつ現在スキル実行中（ticking）でない場合にカウントを進める
        if (Objects.nonNull(self.getTarget()) && self.getTarget().isAlive() && !currentSkill.ticking) {

            // 弱体状態（weakness_status）なら進行を遅らせる
            if (self.hasEffect(ModEffects.weakness_status)) {
                int amp = self.getEffect(ModEffects.weakness_status).getAmplifier();
                // レベル1で20%の確率で進行停止。以降レベルごとに10%上昇。
                double skipChance = 0.2 + (amp * 0.1);
                if (self.getRandom().nextDouble() < skipChance) {
                    return false;
                }
            }

            // 基本の進行 (倍率適用)
            for (int i = 0; i < progressMultiplier; i++) {
                SkillProgress.next();
            }
            
            // ボス個体の場合、レベルに応じて進行速度をさらに上昇させる
            for (String tag : self.getTags()) {
                if (tag.startsWith("hardmore_boss_level_")) {
                    try {
                        int bossLevel = Integer.parseInt(tag.substring("hardmore_boss_level_".length()));
                        // 50レベルごとに進行速度が+1される（例: Lv100なら基本1 + 追加2 = 3倍速）
                        int extraNext = bossLevel / 50;
                        for (int i = 0; i < extraNext; i++) {
                            SkillProgress.next();
                        }
                    } catch (NumberFormatException ignored) {}
                    break;
                }
            }
            
            // 進行状況を永続化データに保存
            saveToNBT();
            return SkillProgress.isStartLine(); 
        }
        return false;
    }

    /**
     * スキルの進行状況をエンティティの永続化タグに保存します。
     */
    public void saveToNBT() {
        self.getPersistentData().putInt("HardmoreSkillProgress", SkillProgress.getCurrent());
    }

    /**
     * エンティティの永続化タグからスキルの進行状況を読み込みます。
     */
    public void loadFromNBT() {
        if (self.getPersistentData().contains("HardmoreSkillProgress")) {
            SkillProgress.setCurrent(self.getPersistentData().getInt("HardmoreSkillProgress"));
        }
    }

    @Override
    public void tick() {
        currentSkill.tick();
    }

    @Override
    public boolean canContinueToUse() {
        return currentSkill.canContinueToUse();
    }

    @Override
    public void stop() {
        currentSkill.stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
