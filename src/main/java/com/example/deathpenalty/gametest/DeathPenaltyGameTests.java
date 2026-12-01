package com.example.deathpenalty.gametest;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.effect.FragileWillEffect;
import com.example.deathpenalty.logic.BeaconMercy;
import com.example.deathpenalty.logic.DeathPenaltyHandler;
import com.example.deathpenalty.logic.HudLayout;
import com.example.deathpenalty.registry.ModEffects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.common.MinecraftForge;

/**
 * 死亡惩罚的自动化验收：所有数值、链条、锁血、意志薄弱、圣灵祝福、战利品注入都在这里断言。
 * 用 {@code gradlew runGameTestServer} 跑（mcstudio_test mode=gametest）。
 */
@GameTestHolder(Deathpenalty.MOD_ID)
public final class DeathPenaltyGameTests {
    // 1.20.1 会给模板名自动加上「小写类名.」前缀，所以结构文件是
    // data/deathpenalty/structures/deathpenaltygametests.empty.nbt
    private static final String TEMPLATE = "empty";

    // 与 DeathPenaltyHandler 中一致的存档键（测试需要直接读/写）
    private static final String K_EVER_DIED = "dp_everDied";
    private static final String K_CHAIN = "dp_chain";
    private static final String K_LAST_DEATH = "dp_lastDeath";
    private static final String K_PENDING = "dp_pending";
    private static final String K_LEVEL = "dp_level";
    private static final String K_UNTIL = "dp_until";
    private static final String K_FRAGILE_LVL = "dp_fragileLvl";
    private static final String K_FRAGILE_UNTIL = "dp_fragileUntil";

    private static final int T1 = 3 * 60 * 20;
    private static final int T2 = 5 * 60 * 20;
    private static final int T3 = 10 * 60 * 20;

    // ------------------------------------------------------------------ 工具

    private static Player freshPlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        DeathPenaltyHandler.resetEverything(player);
        return player;
    }

    private static void assertNear(GameTestHelper helper, float actual, float expected, String what) {
        helper.assertTrue(Math.abs(actual - expected) < 0.01F,
                what + "：期望 " + expected + "，实际 " + actual);
    }

    private static void assertEffect(GameTestHelper helper, Player player, MobEffect effect,
                                     int minAmplifier, int ticks, String what) {
        MobEffectInstance instance = player.getEffect(effect);
        helper.assertTrue(instance != null, what + "：效果缺失");
        helper.assertTrue(instance.getAmplifier() >= minAmplifier,
                what + "：等级期望 >= " + minAmplifier + "，实际 " + instance.getAmplifier());
        helper.assertTrue(instance.getDuration() > ticks - 40 && instance.getDuration() <= ticks,
                what + "：时长期望约 " + ticks + " tick，实际 " + instance.getDuration());
    }

    private static void postDeath(Player player) {
        MinecraftForge.EVENT_BUS.post(new LivingDeathEvent(player, player.damageSources().generic()));
    }

    private static void postRespawn(Player player) {
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(player, false));
    }

    // ------------------------------------------------------------------ 惩罚 I

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void tierOneNumbers(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 1);

        assertNear(helper, player.getHealth(), 10.0F, "惩罚 I 锁血");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 4, "惩罚 I 饥饿值应为 4");
        assertNear(helper, player.getMaxHealth(), 20.0F, "惩罚 I 不应改变生命上限");
        helper.assertTrue(!player.hasEffect(ModEffects.FRAGILE_WILL.get()), "惩罚 I 不该给意志薄弱");

        assertEffect(helper, player, MobEffects.HUNGER, 0, T1, "诅咒 I 饥饿 I");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 0, 60 * 20, "诅咒 I 缓慢 I");
        assertEffect(helper, player, MobEffects.WEAKNESS, 0, 60 * 20, "诅咒 I 虚弱 I");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 0, 60 * 20, "诅咒 I 挖掘疲劳 I");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 8 * 20, "诅咒 I 反胃（8s）");

        helper.assertTrue(player.getPersistentData().getLong(K_UNTIL) > 0, "惩罚 I 应记录结束时间");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 惩罚 II

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void tierTwoNumbers(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 2);

        assertNear(helper, player.getHealth(), 5.0F, "惩罚 II 锁血");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 4, "惩罚 II 饥饿值应为 4");
        assertEffect(helper, player, MobEffects.HUNGER, 2, T2, "诅咒 II 饥饿 III");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 0, 90 * 20, "诅咒 II 缓慢 I");
        assertEffect(helper, player, MobEffects.WEAKNESS, 0, 90 * 20, "诅咒 II 虚弱 I");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 0, 90 * 20, "诅咒 II 挖掘疲劳 I");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 10 * 20, "诅咒 II 反胃（10s）");
        helper.assertTrue(player.getPersistentData().getLong(K_UNTIL) - player.level().getGameTime() > T2 - 200,
                "惩罚 II 总时长应约 5 分钟");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 惩罚 III + 意志薄弱

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void tierThreeAndFragileWill(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 3);

        assertNear(helper, player.getHealth(), 2.0F, "诅咒 III 锁血");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 1, "诅咒 III 饥饿值应为 1");
        assertEffect(helper, player, MobEffects.HUNGER, 3, T2, "诅咒 III 饥饿 IV");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 1, 90 * 20, "诅咒 III 缓慢 II");
        assertEffect(helper, player, MobEffects.WEAKNESS, 1, 90 * 20, "诅咒 III 虚弱 II");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 2, 90 * 20, "诅咒 III 挖掘疲劳 III");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 15 * 20, "诅咒 III 反胃（15s）");
        helper.assertTrue(player.getPersistentData().getLong(K_UNTIL) - player.level().getGameTime() > T3 - 200,
                "惩罚 III 总时长应约 10 分钟");

        // 意志薄弱 I 级：上限 20 -> 15
        assertNear(helper, player.getMaxHealth(), 15.0F, "意志薄弱 I 级上限");
        assertEffect(helper, player, ModEffects.FRAGILE_WILL.get(), 0,
                Config.chainWindowTicks(), "意志薄弱效果");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 硬锁血 + 牛奶无效

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 120)
    public static void hardLockSurvivesHealingAndMilk(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 1);

        // 模拟金苹果 / 治疗药水回满
        player.setHealth(20.0F);
        DeathPenaltyHandler.tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
        assertNear(helper, player.getHealth(), 10.0F, "锁血应把回血压回去");

        // 模拟喝牛奶：五个惩罚效果被清掉后，tick 里必须补回来
        player.removeEffect(MobEffects.HUNGER);
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.DIG_SLOWDOWN);
        player.removeEffect(MobEffects.CONFUSION);
        DeathPenaltyHandler.tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
        for (MobEffect effect : new MobEffect[]{MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION}) {
            helper.assertTrue(player.hasEffect(effect), "牛奶清掉的效果必须被补回：" + effect.getDescriptionId());
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 120)
    public static void expiryReleasesLock(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 1);
        CompoundTag data = player.getPersistentData();
        data.putLong(K_UNTIL, player.level().getGameTime() - 1L);

        DeathPenaltyHandler.tickEnsure(player, data, player.level().getGameTime(), true);

        helper.assertTrue(data.getLong(K_UNTIL) == 0L, "到期后应清掉惩罚结束时间");
        helper.assertTrue(data.getInt(K_LEVEL) == 0, "到期后惩罚等级应归零");
        helper.assertTrue(!player.hasEffect(MobEffects.HUNGER), "到期后不该还有饥饿");
        player.setHealth(20.0F);
        DeathPenaltyHandler.tickEnsure(player, data, player.level().getGameTime(), true);
        assertNear(helper, player.getHealth(), 20.0F, "到期后血量不再被锁");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 饱食度回满 -> 免伤窗口

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void mercyWindowBlocksOneHit(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 1);
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        helper.assertTrue(data.getLong("dp_mercyUntil") == 0L, "刚激活时还没有免伤窗口");

        // 饥饿值没回满 -> 不给
        player.getFoodData().setFoodLevel(19);
        DeathPenaltyHandler.tickEnsure(player, data, now, true);
        helper.assertTrue(data.getLong("dp_mercyUntil") == 0L, "没吃满不该给免伤");

        // 吃满这一刻 -> 获得窗口
        player.getFoodData().setFoodLevel(20);
        DeathPenaltyHandler.tickEnsure(player, data, now + 1L, true);
        long mercyUntil = data.getLong("dp_mercyUntil");
        helper.assertTrue(mercyUntil > now, "吃满后应获得免伤窗口，实际 mercyUntil=" + mercyUntil);
        helper.assertTrue(mercyUntil - (now + 1L) <= DeathPenaltyHandler.mercyTicks(),
                "免伤窗口应为 " + DeathPenaltyHandler.mercyTicks() + " tick");

        // 窗口内的第一次伤害被完全挡掉，窗口随即失效
        net.minecraftforge.event.entity.living.LivingAttackEvent attack =
                new net.minecraftforge.event.entity.living.LivingAttackEvent(
                        player, player.damageSources().generic(), 5.0F);
        MinecraftForge.EVENT_BUS.post(attack);
        helper.assertTrue(attack.isCanceled(), "免伤窗口内的伤害应被取消");
        helper.assertTrue(data.getLong("dp_mercyUntil") == 0L, "挡下伤害后窗口应失效");
        helper.assertTrue(data.getBoolean("dp_mercyUsed"), "挡下伤害后本轮诅咒不再给免伤");

        // 再用同样的手法吃满也不给
        player.getFoodData().setFoodLevel(10);
        DeathPenaltyHandler.tickEnsure(player, data, now + 2L, true);
        player.getFoodData().setFoodLevel(20);
        DeathPenaltyHandler.tickEnsure(player, data, now + 3L, true);
        helper.assertTrue(data.getLong("dp_mercyUntil") == 0L, "同一轮诅咒只给一次免伤");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 信标减伤

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void beaconMitigationSkipsDebuffs(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.setForcedMitigation(Boolean.TRUE);
        try {
            DeathPenaltyHandler.activate(player, 3);
        } finally {
            DeathPenaltyHandler.setForcedMitigation(null);
        }

        for (MobEffect effect : new MobEffect[]{MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION}) {
            helper.assertTrue(!player.hasEffect(effect),
                    "信标减伤后不该有 debuff：" + effect.getDescriptionId());
        }
        assertNear(helper, player.getHealth(), 2.0F, "信标减伤仍然扣血");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 1, "信标减伤仍然扣饥饿值");
        helper.assertTrue(player.hasEffect(ModEffects.FRAGILE_WILL.get()), "信标减伤不消除意志薄弱");
        assertNear(helper, player.getMaxHealth(), 15.0F, "意志薄弱 I 级上限仍在");
        helper.assertTrue(player.hasEffect(ModEffects.DEATH_PENALTY.get()), "HUD 用的可见效果仍要存在");

        // tick 刷新时不能把 debuff 又补回来
        DeathPenaltyHandler.tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
        helper.assertTrue(!player.hasEffect(MobEffects.HUNGER), "tick 后仍不该补回饥饿");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void beaconRangeMath(GameTestHelper helper) {
        BlockPos beacon = new BlockPos(0, 64, 0);
        // I 级信标：半径 20
        helper.assertTrue(BeaconMercy.inBeaconRange(beacon, 1, new Vec3(0.5D, 64.0D, 0.5D), 384), "信标正上方算范围内");
        helper.assertTrue(BeaconMercy.inBeaconRange(beacon, 1, new Vec3(20.4D, 64.0D, 0.5D), 384), "水平 20 格内");
        helper.assertTrue(!BeaconMercy.inBeaconRange(beacon, 1, new Vec3(20.6D, 64.0D, 0.5D), 384), "水平超过 20 格不算");
        helper.assertTrue(BeaconMercy.inBeaconRange(beacon, 1, new Vec3(0.5D, 64.0D - 20.0D, 0.5D), 384), "下方 20 格内算");
        helper.assertTrue(!BeaconMercy.inBeaconRange(beacon, 1, new Vec3(0.5D, 64.0D - 21.0D, 0.5D), 384), "下方超过 20 格不算");
        helper.assertTrue(BeaconMercy.inBeaconRange(beacon, 4, new Vec3(0.5D, 200.0D, 0.5D), 384), "IV 级向上覆盖很高");
        helper.assertTrue(!BeaconMercy.inBeaconRange(beacon, 0, new Vec3(0.5D, 64.0D, 0.5D), 384), "未激活的信标不算");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 圣灵祝福

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void blessingClearsEverything(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 3);
        player.getPersistentData().putInt(K_CHAIN, 3);
        helper.assertTrue(player.getPersistentData().getInt(K_FRAGILE_LVL) >= 1, "惩罚 III 应带意志薄弱");

        boolean cleared = DeathPenaltyHandler.bless(player);

        helper.assertTrue(cleared, "圣灵祝福应报告清除了东西");
        for (MobEffect effect : new MobEffect[]{MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION,
                ModEffects.FRAGILE_WILL.get()}) {
            helper.assertTrue(!player.hasEffect(effect), "圣灵祝福后不该还有效果：" + effect.getDescriptionId());
        }
        assertNear(helper, player.getMaxHealth(), 20.0F, "圣灵祝福应恢复生命上限");
        CompoundTag data = player.getPersistentData();
        helper.assertTrue(data.getInt(K_CHAIN) == 0, "圣灵祝福应重置连续死亡计数");
        helper.assertTrue(data.getLong(K_FRAGILE_UNTIL) == 0L, "圣灵祝福应清掉意志薄弱计时");
        helper.assertTrue(DeathPenaltyHandler.bless(player) == false, "再次投掷应报告「没有可清除的」");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 死亡链条

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void deathChainEscalates(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        CompoundTag data = player.getPersistentData();

        // 第一次死亡：完全豁免（M1=C）
        postDeath(player);
        helper.assertTrue(data.getBoolean(K_EVER_DIED), "首死应记录 everDied");
        helper.assertTrue(data.getInt(K_PENDING) == 0, "首死不应排队任何惩罚");
        helper.assertTrue(data.getInt(K_CHAIN) == 0, "首死不计入连死链条");

        // 第二次死亡：惩罚 I
        postDeath(player);
        helper.assertTrue(data.getInt(K_PENDING) == 1, "第二次死亡应排队惩罚 I");
        helper.assertTrue(data.getInt(K_CHAIN) == 1, "第二次死亡链条应为 1");
        postRespawn(player);
        assertNear(helper, player.getHealth(), 10.0F, "复活后惩罚 I 锁血");
        helper.assertTrue(player.getPersistentData().getInt(K_PENDING) == 0, "重生后应消费掉待处理惩罚");

        // 第三次死亡：惩罚 II
        postDeath(player);
        helper.assertTrue(player.getPersistentData().getInt(K_PENDING) == 2, "第三次死亡应排队惩罚 II");
        postRespawn(player);
        assertNear(helper, player.getHealth(), 5.0F, "复活后惩罚 II 锁血");

        // 第四次死亡：惩罚 III + 意志薄弱 I
        postDeath(player);
        helper.assertTrue(player.getPersistentData().getInt(K_PENDING) == 3, "第四次死亡应排队惩罚 III");
        postRespawn(player);
        assertNear(helper, player.getHealth(), 2.0F, "复活后惩罚 III 锁血");
        assertNear(helper, player.getMaxHealth(), 15.0F, "惩罚 III 意志薄弱 I 级上限");
        helper.assertTrue(player.getPersistentData().getInt(K_FRAGILE_LVL) == 1, "意志薄弱应为 I 级");

        // 第五次死亡：仍是惩罚 III，但意志薄弱升到 II 级（上限 20 -> 10）
        postDeath(player);
        helper.assertTrue(player.getPersistentData().getInt(K_PENDING) == 3, "第五次死亡仍是惩罚 III");
        helper.assertTrue(player.getPersistentData().getInt(K_FRAGILE_LVL) == 2, "意志薄弱应升到 II 级");
        postRespawn(player);
        assertNear(helper, player.getMaxHealth(), 10.0F, "意志薄弱 II 级上限");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void chainResetsAfterWindow(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        CompoundTag data = player.getPersistentData();
        data.putBoolean(K_EVER_DIED, true);
        data.putInt(K_CHAIN, 3);
        data.putLong(K_LAST_DEATH, player.level().getGameTime() - Config.chainWindowTicks() - 100L);

        postDeath(player);

        helper.assertTrue(player.getPersistentData().getInt(K_CHAIN) == 1, "超过 1 小时后链条应回到 1");
        helper.assertTrue(player.getPersistentData().getInt(K_PENDING) == 1, "超过 1 小时后应回到惩罚 I");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void fragileWillStacksToFive(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        CompoundTag data = player.getPersistentData();
        data.putBoolean(K_EVER_DIED, true);
        data.putInt(K_FRAGILE_LVL, 1);
        data.putLong(K_FRAGILE_UNTIL, player.level().getGameTime() + Config.chainWindowTicks());

        for (int i = 0; i < 8; i++) {
            postDeath(player);
        }
        helper.assertTrue(data.getInt(K_FRAGILE_LVL) == 5, "意志薄弱最多 V 级，实际 " + data.getInt(K_FRAGILE_LVL));

        DeathPenaltyHandler.activate(player, 3);
        assertNear(helper, player.getMaxHealth(), 2.0F, "意志薄弱 V 级上限应为 20 的 10%");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void fragileWillMultiplierTable(GameTestHelper helper) {
        double[] expected = {0.75D, 0.50D, 0.25D, 0.15D, 0.10D};
        for (int level = 1; level <= 5; level++) {
            assertNear(helper, (float) FragileWillEffect.multiplier(level), (float) expected[level - 1],
                    "意志薄弱 " + level + " 级系数");
        }
        helper.succeed();
    }

    // ------------------------------------------------------------------ 战利品

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void ancientCityLootPoolInjected(GameTestHelper helper) {
        LootTable table = helper.getLevel().getServer().getLootData()
                .getLootTable(new ResourceLocation("chests/ancient_city"));
        helper.assertTrue(table != null, "远古城市宝箱战利品表应存在");
        helper.assertTrue(table.getPool("deathpenalty_blessing") != null, "应注入 deathpenalty_blessing 池");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 可见效果 / HUD / 赦免

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void deathPenaltyEffectMirrorsTier(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 2);
        assertEffect(helper, player, ModEffects.DEATH_PENALTY.get(), 1, T2, "惩罚 II 的可见效果");
        MobEffectInstance instance = player.getEffect(ModEffects.DEATH_PENALTY.get());
        helper.assertTrue(instance != null && instance.getAmplifier() == 1,
                "惩罚 II 的可见效果等级应为 II（amplifier 1）");
        DeathPenaltyHandler.clearPenalty(player);
        helper.assertTrue(!player.hasEffect(ModEffects.DEATH_PENALTY.get()), "解除惩罚后可见效果应消失");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void deathPenaltyEffectRestoredAfterMilk(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 1);
        player.removeEffect(ModEffects.DEATH_PENALTY.get());
        helper.assertTrue(!player.hasEffect(ModEffects.DEATH_PENALTY.get()), "牛奶可以临时清掉可见效果");
        DeathPenaltyHandler.tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
        helper.assertTrue(player.hasEffect(ModEffects.DEATH_PENALTY.get()), "下一 tick 应把可见效果补回");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void spiritBlessingPardonsOneDeath(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        CompoundTag data = player.getPersistentData();
        data.putBoolean(K_EVER_DIED, true);
        data.putInt(K_CHAIN, 1);
        DeathPenaltyHandler.grantSpiritBlessing(player);
        assertEffect(helper, player, ModEffects.SPIRIT_BLESSING.get(), 0,
                DeathPenaltyHandler.BLESSING_EFFECT_TICKS, "圣灵祝福效果");

        postDeath(player);
        helper.assertTrue(data.getInt(K_PENDING) == 0, "被赦免的死亡不应排队惩罚");
        helper.assertTrue(data.getInt(K_CHAIN) == 1, "被赦免的死亡不计入链条");
        helper.assertTrue(data.getLong(K_LAST_DEATH) == 0L, "被赦免的死亡不开启累计计时");
        helper.assertTrue(!player.hasEffect(ModEffects.SPIRIT_BLESSING.get()), "赦免后效果应被消耗");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void spiritBlessingGrantedWhenNoPenalty(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        helper.assertTrue(!DeathPenaltyHandler.bless(player), "无惩罚时 bless 应返回 false（据此改发效果）");
        DeathPenaltyHandler.grantSpiritBlessing(player);
        MobEffectInstance instance = player.getEffect(ModEffects.SPIRIT_BLESSING.get());
        helper.assertTrue(instance != null, "应获得圣灵祝福效果");
        helper.assertTrue(instance.getDuration() == DeathPenaltyHandler.BLESSING_EFFECT_TICKS,
                "圣灵祝福应为 1 小时（" + DeathPenaltyHandler.BLESSING_EFFECT_TICKS + " tick）");
        helper.assertTrue(instance.getAmplifier() == 0, "圣灵祝福应为 I 级");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void hudLayoutMath(GameTestHelper helper) {
        helper.assertTrue(HudLayout.roman(1).equals("I"), "I 级罗马数字");
        helper.assertTrue(HudLayout.roman(2).equals("II"), "II 级罗马数字");
        helper.assertTrue(HudLayout.roman(3).equals("III"), "III 级罗马数字");
        helper.assertTrue(HudLayout.clock(T1).equals("3:00"), "3 分钟倒计时：" + HudLayout.clock(T1));
        helper.assertTrue(HudLayout.clock(T2).equals("5:00"), "5 分钟倒计时：" + HudLayout.clock(T2));
        helper.assertTrue(HudLayout.clock(T3).equals("10:00"), "10 分钟倒计时：" + HudLayout.clock(T3));
        helper.assertTrue(HudLayout.clock(197).equals("0:09"), "0:09 倒计时：" + HudLayout.clock(197));
        helper.assertTrue(HudLayout.clock(-5).equals("0:00"), "负时长应显示 0:00");
        helper.assertTrue(HudLayout.anchorX(640, 0) == 320, "默认水平居中");
        helper.assertTrue(HudLayout.anchorX(640, 40) == 360, "正数向右");
        helper.assertTrue(HudLayout.anchorY(360, 0) == 360 - HudLayout.DEFAULT_BOTTOM_MARGIN, "默认在物品栏上方");
        helper.assertTrue(HudLayout.anchorY(360, 20) == 360 - HudLayout.DEFAULT_BOTTOM_MARGIN + 20, "正数向下");
        helper.assertTrue(HudLayout.anchorY(360, -20) == 360 - HudLayout.DEFAULT_BOTTOM_MARGIN - 20, "负数向上");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void spiritBlessingRecipeRegistered(GameTestHelper helper) {
        boolean present = helper.getLevel().getServer().getRecipeManager()
                .byKey(new ResourceLocation("deathpenalty:spirit_blessing")).isPresent();
        helper.assertTrue(present, "应存在 deathpenalty:spirit_blessing 有序合成表");
        helper.succeed();
    }

    private DeathPenaltyGameTests() {
    }
}
