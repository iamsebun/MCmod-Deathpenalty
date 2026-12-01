package com.example.deathpenalty.registry;

import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.effect.DeathPenaltyEffect;
import com.example.deathpenalty.effect.FragileWillEffect;
import com.example.deathpenalty.effect.SpiritBlessingEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, Deathpenalty.MOD_ID);

    /** 意志薄弱：生命上限变为当前上限的 75%，每级 -25%（I..V 线性递减，见 FragileWillEffect#multiplier）。 */
    public static final RegistryObject<MobEffect> FRAGILE_WILL =
            EFFECTS.register("fragile_will", FragileWillEffect::new);

    /** 死亡惩罚本体：只用来在物品栏/HUD 上显示等级与倒计时，amplifier = 等级 - 1。 */
    public static final RegistryObject<MobEffect> DEATH_PENALTY =
            EFFECTS.register("death_penalty", DeathPenaltyEffect::new);

    /** 圣灵祝福（增益）：1 小时内可赦免一次死亡惩罚。 */
    public static final RegistryObject<MobEffect> SPIRIT_BLESSING =
            EFFECTS.register("spirit_blessing", SpiritBlessingEffect::new);

    private ModEffects() {
    }
}
