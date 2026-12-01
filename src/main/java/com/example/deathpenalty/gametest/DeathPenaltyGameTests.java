package com.example.deathpenalty.gametest;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.effect.FragileWillEffect;
import com.example.deathpenalty.logic.DeathPenaltyHandler;
import com.example.deathpenalty.logic.HudLayout;
import com.example.deathpenalty.registry.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootTable;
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
                                     int amplifier, int ticks, String what) {
        MobEffectInstance instance = player.getEffect(effect);
        helper.assertTrue(instance != null, what + "：效果缺失");
        helper.assertTrue(instance.getAmplifier() == amplifier,
                what + "：等级期望 " + amplifier + "，实际 " + instance.getAmplifier());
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

        assertEffect(helper, player, MobEffects.HUNGER, 0, T1, "惩罚 I 饥饿");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 0, 60 * 20, "惩罚 I 缓慢");
        assertEffect(helper, player, MobEffects.WEAKNESS, 0, 60 * 20, "惩罚 I 虚弱");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 0, 60 * 20, "惩罚 I 挖掘疲劳");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 8 * 20, "惩罚 I 反胃");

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
        assertEffect(helper, player, MobEffects.HUNGER, 2, T2, "惩罚 II 饥饿 III");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 0, 90 * 20, "惩罚 II 缓慢");
        assertEffect(helper, player, MobEffects.WEAKNESS, 0, 90 * 20, "惩罚 II 虚弱");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 0, 90 * 20, "惩罚 II 挖掘疲劳");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 5 * 20, "惩罚 II 反胃");
        helper.assertTrue(player.getPersistentData().getLong(K_UNTIL) - player.level().getGameTime() > T2 - 200,
                "惩罚 II 总时长应约 5 分钟");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 惩罚 III + 意志薄弱

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void tierThreeAndFragileWill(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        DeathPenaltyHandler.activate(player, 3);

        assertNear(helper, player.getHealth(), 2.0F, "惩罚 III 锁血");
        helper.assertTrue(player.getFoodData().getFoodLevel() == 4, "惩罚 III 饥饿值应为 4");
        assertEffect(helper, player, MobEffects.HUNGER, 3, T2, "惩罚 III 饥饿 IV");
        assertEffect(helper, player, MobEffects.MOVEMENT_SLOWDOWN, 1, 90 * 20, "惩罚 III 缓慢 II");
        assertEffect(helper, player, MobEffects.WEAKNESS, 1, 90 * 20, "惩罚 III 虚弱 II");
        assertEffect(helper, player, MobEffects.DIG_SLOWDOWN, 2, 90 * 20, "惩罚 III 挖掘疲劳 III");
        assertEffect(helper, player, MobEffects.CONFUSION, 0, 15 * 20, "惩罚 III 反胃");
        helper.assertTrue(player.getPersistentData().getLong(K_UNTIL) - player.level().getGameTime() > T3 - 200,
                "惩罚 III 总时长应约 10 分钟");

        // 意志薄弱 I 级：上限 20 -> 15
        assertNear(helper, player.getMaxHealth(), 15.0F, "意志薄弱 I 级上限");
        assertEffect(helper, player, ModEffects.FRAGILE_WILL.get(), 0,
                Config.chainWindowTicks(), "意志薄弱效果");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 硬锁血 + 牛奶无效

    private static void tickRecovery(Player player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            DeathPenaltyHandler.tickPlayer(player);
        }
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void fullFoodUnlocksAllTiers(GameTestHelper helper) {
        Player player = freshPlayer(helper);
        for (int level = 1; level <= 3; level++) {
            DeathPenaltyHandler.resetEverything(player);
            player.setHealth(player.getMaxHealth());
            DeathPenaltyHandler.activate(player, level);
            player.getFoodData().setFoodLevel(19);
            tickRecovery(player, 601);
            player.setHealth(player.getMaxHealth());
            tickRecovery(player, 1);
            assertNear(helper, player.getHealth(), DeathPenaltyHandler.lockHealth(level), "未吃满时不能解锁");

            player.getFoodData().setFoodLevel(20);
            tickRecovery(player, 1);
            player.getFoodData().setFoodLevel(19);
            tickRecovery(player, 599);
            player.setHealth(player.getMaxHealth());
            // 重登时使用状态恢复逻辑，不额外推进在线判定。
            DeathPenaltyHandler.tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
            assertNear(helper, player.getHealth(), DeathPenaltyHandler.lockHealth(level), "满 30 秒前仍锁血");
            player.setHealth(player.getMaxHealth());
            tickRecovery(player, 1);
            assertNear(helper, player.getHealth(), player.getMaxHealth(), "通过判定后能够恢复生命");
            helper.assertTrue(player.hasEffect(ModEffects.DEATH_PENALTY.get()), "解锁后仍应显示诅咒");
            helper.assertTrue(player.hasEffect(MobEffects.HUNGER), "解锁后仍应保留饥饿");
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void attackCancelsOnlyAttempt(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        DeathPenaltyHandler.activate(player, 1);
        player.getFoodData().setFoodLevel(20);
        tickRecovery(player, 600);
        Zombie attacker = EntityType.ZOMBIE.create(helper.getLevel());
        player.hurt(player.damageSources().mobAttack(attacker), 2.0F);
        assertNear(helper, player.getHealth(), 8.0F, "受攻击照常扣血");
        player.getFoodData().setFoodLevel(19);
        tickRecovery(player, 1);
        player.getFoodData().setFoodLevel(20);
        tickRecovery(player, 601);
        player.setHealth(20.0F);
        tickRecovery(player, 1);
        assertNear(helper, player.getHealth(), 10.0F, "再次吃满不能重试");
        helper.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void environmentalDamageKeepsAttempt(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        DeathPenaltyHandler.activate(player, 1);
        player.getFoodData().setFoodLevel(20);
        tickRecovery(player, 300);
        player.hurt(player.damageSources().fall(), 2.0F);
        assertNear(helper, player.getHealth(), 8.0F, "摔落照常扣血");
        tickRecovery(player, 301);
        player.setHealth(20.0F);
        tickRecovery(player, 1);
        assertNear(helper, player.getHealth(), 20.0F, "摔落不打断计时");
        helper.succeed();
    }

    private static Player respawnAt(GameTestHelper helper, BlockPos beacon, double xOffset) {
        Player player = freshPlayer(helper);
        player.setPos(beacon.getX() + xOffset, beacon.getY(), beacon.getZ() + 0.5);
        player.getPersistentData().putInt(K_PENDING, 3);
        postRespawn(player);
        return player;
    }

    @GameTest(template = TEMPLATE, batch = "deathpenalty", timeoutTicks = 100)
    public static void beaconMercyUsesActiveRange(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos column = helper.absolutePos(new BlockPos(2, 7, 2));
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ());
        BlockPos beacon = column.atY(Math.max(column.getY(), surface + 2));
        level.setBlockAndUpdate(beacon, Blocks.BEACON.defaultBlockState());
        Player inactive = respawnAt(helper, beacon, 0.5);
        helper.assertTrue(inactive.hasEffect(MobEffects.WEAKNESS), "未激活信标不能减免虚弱");
        helper.assertTrue(inactive.hasEffect(MobEffects.DIG_SLOWDOWN), "未激活信标不能减免挖掘疲劳");
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos base = beacon.offset(x, -1, z);
                level.setBlockAndUpdate(base, Blocks.IRON_BLOCK.defaultBlockState());
                helper.assertTrue(level.getBlockState(base).is(BlockTags.BEACON_BASE_BLOCKS), "应铺好信标底座");
            }
        }
        BeaconBlockEntity active = (BeaconBlockEntity) level.getBlockEntity(beacon);
        helper.assertTrue(active != null, "应创建信标方块实体");
        // 第一次扫描光柱，第二次走原版每 80 tick 检查底座的分支。
        ServerLevelData time = level.getServer().getWorldData().overworldData();
        long originalTime = time.getGameTime();
        try {
            time.setGameTime(originalTime - Math.floorMod(originalTime, 80));
            BeaconBlockEntity.tick(level, beacon, level.getBlockState(beacon), active);
            BeaconBlockEntity.tick(level, beacon, level.getBlockState(beacon), active);
        } finally {
            time.setGameTime(originalTime);
        }
        helper.assertTrue(!active.getBeamSections().isEmpty(),
                "测试信标应已激活并显示光柱，实际层数为 " + active.saveWithoutMetadata().getInt("Levels"));
        Player inside = respawnAt(helper, beacon, 20.5);
        Player outside = respawnAt(helper, beacon, 21.5);
        helper.assertTrue(!inside.hasEffect(MobEffects.WEAKNESS), "信标范围内应减免虚弱");
        helper.assertTrue(!inside.hasEffect(MobEffects.DIG_SLOWDOWN), "信标范围内应减免挖掘疲劳");
        helper.assertTrue(outside.hasEffect(MobEffects.WEAKNESS), "超出范围不能减免虚弱");
        helper.assertTrue(outside.hasEffect(MobEffects.DIG_SLOWDOWN), "超出范围不能减免挖掘疲劳");
        for (MobEffect effect : new MobEffect[]{MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN,
                MobEffects.CONFUSION, ModEffects.FRAGILE_WILL.get(), ModEffects.DEATH_PENALTY.get()}) {
            helper.assertTrue(inside.hasEffect(effect), "仍应保留 " + effect.getDescriptionId());
        }
        helper.assertTrue(inside.getFoodData().getFoodLevel() == 4, "信标范围内仍扣饱食度");
        inside.setHealth(inside.getMaxHealth());
        DeathPenaltyHandler.tickEnsure(inside, inside.getPersistentData(), inside.level().getGameTime(), true);
        assertNear(helper, inside.getHealth(), 2.0F, "信标范围内仍锁血");
        helper.assertTrue(!inside.hasEffect(MobEffects.WEAKNESS), "每 tick 刷新不得补回减免效果");
        inside.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100));
        DeathPenaltyHandler.clearPenalty(inside);
        helper.assertTrue(inside.hasEffect(MobEffects.WEAKNESS), "清理时应保留其他来源的虚弱");
        helper.succeed();
    }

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
