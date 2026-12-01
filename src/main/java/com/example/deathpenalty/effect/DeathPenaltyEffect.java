package com.example.deathpenalty.effect;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * 死亡惩罚本体：让玩家在物品栏里能直接看到当前惩罚等级与剩余时间。
 *
 * <p>效果本身不做事（锁血与各项减益由 {@code DeathPenaltyHandler} 负责），
 * 它只是把「等级 + 倒计时」同步到客户端，HUD 就靠读这个效果来画。
 * 放大等级 = 惩罚等级 - 1（I 级 = amplifier 0）。图标用凋零骷髅头。
 */
public class DeathPenaltyEffect extends MobEffect {
    public DeathPenaltyEffect() {
        super(MobEffectCategory.HARMFUL, 0x8B1A1A);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return false;
    }
}
