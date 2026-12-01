package com.example.deathpenalty.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 圣灵祝福（增益）：持续 1 小时，期间可以赦免一次死亡惩罚。
 *
 * <p>赦免逻辑在 {@code DeathPenaltyHandler#onDeath}：带此效果时死亡不计数、不给惩罚、
 * 也不开启/刷新累计计时，并把效果消耗掉。图标用信标。
 */
public class SpiritBlessingEffect extends MobEffect {
    public SpiritBlessingEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xFFE9A8);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
