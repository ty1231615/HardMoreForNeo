package org.plugin.hardmore.utility;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Silverfish;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.plugin.hardmore.Hardmore;
import org.plugin.hardmore.ModAttributes;
import org.plugin.hardmore.effects.ModEffects;
import org.plugin.hardmore.mixins.MobAccessor;
import org.plugin.hardmore.network.EntityStatusSyncPacket;

import net.minecraft.world.effect.MobEffects;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import java.util.Set;

@EventBusSubscriber(modid = Hardmore.MODID)
public class StatusEffectManager {

    public static final String NBT_LACERATION_ACCUMULATION = "hardmore_laceration_accumulation";
    public static final String NBT_WEAKNESS_ACCUMULATION = "hardmore_weakness_accumulation";
    private static final String NBT_RESISTANCE_REDUCTION_TICK = "hardmore_resistance_reduction_tick";

    private static final Set<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> STACKABLE_EFFECTS = Set.of(
            MobEffects.POISON,
            MobEffects.WITHER,
            MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.WEAKNESS,
            MobEffects.INFESTED,
            ModEffects.laceration,
            ModEffects.weakness_status
    );

    private static boolean isProcessingEffect = false;
    public static final ThreadLocal<LivingEntity> currentInfestedHost = new ThreadLocal<>();

    @SubscribeEvent
    public static void onEffectApplicable(MobEffectEvent.Applicable event) {
        if (isProcessingEffect || event.getEntity().level().isClientSide) return;

        MobEffectInstance newInstance = event.getEffectInstance();
        if (STACKABLE_EFFECTS.contains(newInstance.getEffect())) {
            LivingEntity entity = event.getEntity();
            MobEffectInstance existing = entity.getEffect(newInstance.getEffect());

            if (existing != null) {
                // レベルを合算
                int newAmplifier = existing.getAmplifier() + newInstance.getAmplifier() + 1;
                
                // 裂傷と弱体化(Hardmore)は長い方の時間を優先
                int newDuration;
                if (newInstance.getEffect().equals(ModEffects.laceration) || newInstance.getEffect().equals(ModEffects.weakness_status)) {
                    newDuration = Math.max(existing.getDuration(), newInstance.getDuration());
                } else {
                    // その他は短い方を優先 (HardMoreの基本仕様)
                    newDuration = Math.min(existing.getDuration(), newInstance.getDuration());
                }

                // 無限ループ防止フラグ
                isProcessingEffect = true;
                try {
                    entity.addEffect(new MobEffectInstance(
                            newInstance.getEffect(),
                            newDuration,
                            newAmplifier,
                            newInstance.isAmbient(),
                            newInstance.isVisible(),
                            newInstance.showIcon()
                    ));
                } finally {
                    isProcessingEffect = false;
                }

                // 元のエフェクト適用をキャンセル
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide) return;

        if (event.getEntity() instanceof LivingEntity entity) {
            // 状態異常耐性の初期値を最大HPに応じて設定 (例: HP 20ごとに 5% 耐性、最大 50%)
            double maxHealth = entity.getMaxHealth();
            double baseResistance = Math.min(50.0, (maxHealth / 20.0) * 5.0);
            
            var lacInst = entity.getAttribute(ModAttributes.LACERATION_RESISTANCE);
            if (lacInst != null && lacInst.getBaseValue() == 0) {
                lacInst.setBaseValue(baseResistance);
            }

            var weakInst = entity.getAttribute(ModAttributes.WEAKNESS_RESISTANCE);
            if (weakInst != null && weakInst.getBaseValue() == 0) {
                weakInst.setBaseValue(baseResistance);
            }
        }

        // 虫食いポーションから発生したシルバーフィッシュを宿主に敵対させる
        if (event.getEntity() instanceof Silverfish silverfish) {
            LivingEntity host = currentInfestedHost.get();
            if (host != null) {
                silverfish.setTarget(host);
                // 宿主を最優先で攻撃するAIを追加 (優先度0)
                ((MobAccessor) silverfish).getTargetSelector().addGoal(0,
                        new NearestAttackableTargetGoal<>(silverfish, LivingEntity.class, 10, true, false, (target) -> target == host));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity entity && !entity.level().isClientSide) {
            CompoundTag data = entity.getPersistentData();
            
            // 状態異常耐性の時間経過による減少
            int tick = data.getInt(NBT_RESISTANCE_REDUCTION_TICK);
            if (tick >= 10) { // 1秒
                data.putInt(NBT_RESISTANCE_REDUCTION_TICK, 0);
                
                double baseRes = Math.min(50.0, (entity.getMaxHealth() / 20.0) * 5.0);

                var lacResAttr = entity.getAttribute(ModAttributes.LACERATION_RESISTANCE);
                if (lacResAttr != null && lacResAttr.getBaseValue() > baseRes) {
                    lacResAttr.setBaseValue(Math.max(baseRes, lacResAttr.getBaseValue() - 1.0));
                }

                var weakResAttr = entity.getAttribute(ModAttributes.WEAKNESS_RESISTANCE);
                if (weakResAttr != null && weakResAttr.getBaseValue() > baseRes) {
                    weakResAttr.setBaseValue(Math.max(baseRes, weakResAttr.getBaseValue() - 1.0));
                }
            } else {
                data.putInt(NBT_RESISTANCE_REDUCTION_TICK, tick + 1);
            }

            // 蓄積値の自然減少
            if (entity.tickCount % 20 == 0) {
                float lacAcc = data.getFloat(NBT_LACERATION_ACCUMULATION);
                if (lacAcc > 0) {
                    data.putFloat(NBT_LACERATION_ACCUMULATION, Math.max(0, lacAcc - 1));
                }
                
                float weakAcc = data.getFloat(NBT_WEAKNESS_ACCUMULATION);
                if (weakAcc > 0) {
                    data.putFloat(NBT_WEAKNESS_ACCUMULATION, Math.max(0, weakAcc - 1));
                }

                // 1秒ごとに全トラッキングプレイヤーへ同期 (インジケータ更新用)
                syncToAllTracking(entity);
            }
        }
    }

    @SubscribeEvent
    public static void onStartTracking(net.neoforged.neoforge.event.entity.player.PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity target && event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player) {
            syncToClient(target, player);
        }
    }

    public enum StatusType {
        LACERATION,
        WEAKNESS
    }

    /**
     * 状態異常の蓄積を処理します。
     * @param isPercentage trueの場合、amountを閾値に対するパーセンテージ（0-100）として扱います。
     */
    public static void applyAccumulation(LivingEntity target, double amount, StatusType type, net.minecraft.server.level.ServerPlayer player, boolean isPercentage) {
        if (target.level().isClientSide) return;

        // 閾値の計算: 裂傷は最大HPの70%、弱体は固定100.0
        float threshold = 100.0f;
        if (type == StatusType.LACERATION) {
            threshold = (float) (target.getMaxHealth() * 0.7);
        }

        double finalAmount;
        if (isPercentage) {
            // パーセンテージ指定の場合、耐性を無視して直接割合分を加算（または耐性計算後に割合化）
            // ここではシンプルに閾値の X% 分の数値に変換
            finalAmount = threshold * (amount / 100.0);
        } else {
            // 耐性によるカット
            double resistance = 0;
            if (type == StatusType.LACERATION) {
                resistance = target.getAttributeValue(ModAttributes.LACERATION_RESISTANCE);
            } else if (type == StatusType.WEAKNESS) {
                resistance = target.getAttributeValue(ModAttributes.WEAKNESS_RESISTANCE);
            }
            finalAmount = amount * (1.0 - (resistance / 100.0));
        }

        if (finalAmount <= 0) return;

        CompoundTag data = target.getPersistentData();
        String nbtKey = type == StatusType.LACERATION ? NBT_LACERATION_ACCUMULATION : NBT_WEAKNESS_ACCUMULATION;
        float currentAcc = data.getFloat(nbtKey);
        float nextAcc = (float) (currentAcc + finalAmount);

        // 発症判定と超過分の繰り越し処理
        boolean triggered = true;
        while (nextAcc >= threshold) {
            if (type == StatusType.LACERATION) triggerLaceration(target, triggered);
            else triggerWeakness(target, triggered);
            nextAcc -= threshold;
            triggered = false;
        }
        data.putFloat(nbtKey, nextAcc);

        // 周囲のプレイヤー全員に同期
        syncToAllTracking(target);
    }

    public static void applyAccumulation(LivingEntity target, double amount, StatusType type, net.minecraft.server.level.ServerPlayer player) {
        applyAccumulation(target, amount, type, player, false);
    }

    public static void syncToAllTracking(LivingEntity entity) {
        if (entity.level().isClientSide) return;
        
        CompoundTag data = entity.getPersistentData();
        float toughness = (float) data.getDouble(DefeatSystemManager.NBT_TOUGHNESS_ACCUMULATION);
        float maxToughness = (float) entity.getAttributeValue(ModAttributes.MAX_TOUGHNESS);
        float laceration = data.getFloat(NBT_LACERATION_ACCUMULATION);
        float weakness = data.getFloat(NBT_WEAKNESS_ACCUMULATION);
        
        int lacerationLevel = 0;
        int lacerationDuration = 0;
        if (entity.hasEffect(ModEffects.laceration)) {
            var effect = entity.getEffect(ModEffects.laceration);
            lacerationLevel = effect.getAmplifier() + 1;
            lacerationDuration = effect.getDuration();
        }

        int weaknessLevel = 0;
        int weaknessDuration = 0;
        if (entity.hasEffect(ModEffects.weakness_status)) {
            var effect = entity.getEffect(ModEffects.weakness_status);
            weaknessLevel = effect.getAmplifier() + 1;
            weaknessDuration = effect.getDuration();
        }

        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new EntityStatusSyncPacket(entity.getId(), toughness, maxToughness, laceration, weakness, lacerationLevel, weaknessLevel, lacerationDuration, weaknessDuration));
    }

    public static void syncToClient(LivingEntity target, net.minecraft.server.level.ServerPlayer player) {
        CompoundTag data = target.getPersistentData();
        float toughness = (float) data.getDouble(DefeatSystemManager.NBT_TOUGHNESS_ACCUMULATION);
        float maxToughness = (float) target.getAttributeValue(ModAttributes.MAX_TOUGHNESS);
        float laceration = data.getFloat(NBT_LACERATION_ACCUMULATION);
        float weakness = data.getFloat(NBT_WEAKNESS_ACCUMULATION);
        
        int lacerationLevel = 0;
        int lacerationDuration = 0;
        if (target.hasEffect(ModEffects.laceration)) {
            var effect = target.getEffect(ModEffects.laceration);
            lacerationLevel = effect.getAmplifier() + 1;
            lacerationDuration = effect.getDuration();
        }

        int weaknessLevel = 0;
        int weaknessDuration = 0;
        if (target.hasEffect(ModEffects.weakness_status)) {
            var effect = target.getEffect(ModEffects.weakness_status);
            weaknessLevel = effect.getAmplifier() + 1;
            weaknessDuration = effect.getDuration();
        }

        // 値をそのまま送信し、計算はクライアント（UI）側で行うように統一
        PacketDistributor.sendToPlayer(player, new EntityStatusSyncPacket(target.getId(), toughness, maxToughness, laceration, weakness, lacerationLevel, weaknessLevel, lacerationDuration, weaknessDuration));
    }

    private static void triggerLaceration(LivingEntity entity, boolean playEffects) {
        // エフェクト付与 (20秒間 = 400tick)
        // 累積ロジックは onEffectApplicable で処理されるため、ここでは単純に付与するだけ
        entity.addEffect(new MobEffectInstance(ModEffects.laceration, 400, 0));

        // 演出
        if (playEffects && entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.DAMAGE_INDICATOR, entity.getX(), entity.getY() + 1, entity.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, SoundSource.HOSTILE, 1.5f, 0.8f);
        }

        // 耐性の上昇
        var resAttr = entity.getAttribute(ModAttributes.LACERATION_RESISTANCE);
        if (resAttr != null) {
            resAttr.setBaseValue(Math.min(100.0, resAttr.getBaseValue() + 10.0));
        }
    }

    private static void triggerWeakness(LivingEntity entity, boolean playEffects) {
        // エフェクト付与 (10秒間 = 200tick)
        // 累積ロジックは onEffectApplicable で処理されるため、ここでは単純に付与するだけ
        entity.addEffect(new MobEffectInstance(ModEffects.weakness_status, 800, 0));

        // 演出
        if (playEffects && entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.SMOKE, entity.getX(), entity.getY() + 1, entity.getZ(), 20, 0.3, 0.3, 0.3, 0.05);
            // 臨場感を高めるため、アタックの鋭い音とデバフ音を組み合わせ
            // 1. 鋭い金属音（即時性の強調）
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 1.2f, 0.6f);
            // 2. 不気味な残響（デバフ感の演出）
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.8f, 1.2f);
        }

        // 耐性の上昇
        var resAttr = entity.getAttribute(ModAttributes.WEAKNESS_RESISTANCE);
        if (resAttr != null) {
            resAttr.setBaseValue(Math.min(100.0, resAttr.getBaseValue() + 10.0));
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        
        // 裂傷状態なら被ダメージ上昇
        if (entity.hasEffect(ModEffects.laceration)) {
            int amp = entity.getEffect(ModEffects.laceration).getAmplifier();
            float multiplier = 1.3f + (amp * 0.1f);
            event.setNewDamage(event.getNewDamage() * multiplier);
            
            if (entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.SWEEP_ATTACK, entity.getX(), entity.getY() + 1, entity.getZ(), 3, 0.2, 0.2, 0.2, 0.05);
            }
        }

        // 攻撃側が弱体状態なら与ダメージ減少
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(ModEffects.weakness_status)) {
            int amp = attacker.getEffect(ModEffects.weakness_status).getAmplifier();
            float reduction = 1.5f + (amp * 0.15f);
            event.setNewDamage(event.getNewDamage() / reduction);

            if (attacker.level() instanceof ServerLevel serverLevel) {
                serverLevel.sendParticles(ParticleTypes.WHITE_ASH, attacker.getX(), attacker.getY() + 1, attacker.getZ(), 5, 0.3, 0.3, 0.3, 0.02);
            }
        }
    }
}
