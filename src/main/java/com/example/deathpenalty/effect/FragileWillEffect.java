package com.example.deathpenalty.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * 意志薄弱：把生命上限压到「当前上限 × 系数」。
 * <p>
 * 真实的上限计算由 {@link com.example.deathpenalty.logic.DeathPenaltyHandler} 里的
 * MAX_HEALTH 属性修正器完成（因为等级变化需要换修饰器）；本效果本身只负责
 * 显示图标 / 名称 / 剩余时间，并且在每个 tick 由惩罚逻辑强制补回（牛奶、/effect clear 都会被覆盖）。
 */
public class FragileWillEffect extends MobEffect {
    public FragileWillEffect() {
        super(MobEffectCategory.HARMFUL, 0x7A1023);
    }

    /** 等级 -> 生命上限系数（M2=B 线性 -25%：I 75% / II 50% / III 25% / IV 15% / V 10%）。 */
    public static double multiplier(int level) {
        return switch (Math.max(1, Math.min(5, level))) {
            case 1 -> 0.75D;
            case 2 -> 0.50D;
            case 3 -> 0.25D;
            case 4 -> 0.15D;
            default -> 0.10D;
        };
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }

    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        // 上限由属性修饰器负责，这里不需要每 tick 做事。
    }
}
