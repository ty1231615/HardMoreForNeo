package org.plugin.hardmore.entities.goals.simpleGoal;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import org.plugin.hardmore.entities.goals.AbstractSkill;

import java.util.List;

public class AddMobEffectSkill extends AbstractSkill {
    public MobEffectInstance instance;
    public List<Holder<MobEffect>> invalidEffect;
    public AddMobEffectSkill(Mob self, double probability, int activeTime, int additionCooltime, MobEffectInstance instance, List<Holder<MobEffect>> invalidEffects) {
        super(self, probability, activeTime, additionCooltime);
        this.instance = instance;
        this.invalidEffect = invalidEffects;
    }

    @Override
    public void start() {
        // インスタンスをそのまま渡すと内部で書き換えられる可能性があるため、コピーを渡す
        self.addEffect(new MobEffectInstance(instance));
    }

    @Override
    public boolean canUse() {
        if (!super.canUse()) return false;
        if (invalidEffect == null || invalidEffect.isEmpty()) return true;

        for (Holder<MobEffect> holder : invalidEffect) {
            // 1.21 では Holder を直接受け取る getEffect や hasEffect が推奨される
            // 念のため複数の方法でチェックを行う
            if (self.hasEffect(holder) || self.getEffect(holder) != null) {
                return false;
            }
        }
        return true;
    }
}
