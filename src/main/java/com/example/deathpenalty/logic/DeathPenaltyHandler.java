package com.example.deathpenalty.logic;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.effect.FragileWillEffect;
import com.example.deathpenalty.registry.ModEffects;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 死亡惩罚的全部状态机。
 *
 * <p>规则（与用户确认过的设计一致）：
 * <ul>
 *   <li>M1=C：存档内首次死亡完全豁免——不计数、不启计时、不给惩罚。第二次死亡才是惩罚 I。</li>
 *   <li>链条：I -> II -> III，第 4 次及以后一直 III；每次死亡把「1 小时」计时重置；
 *       超过 1 小时没死，下次死亡回到 I。</li>
 *   <li>M2=B：意志薄弱线性 -25%（I 75% / II 50% / III 25% / IV 15% / V 10%）。</li>
 *   <li>M3=A：硬锁血——不改 max_health，每 tick 把血量压回 10/5/2，任何回血（含药水/金苹果）都被压回去。</li>
 *   <li>牛奶：惩罚期间的五个原版负面效果 + 意志薄弱都会在 0.5 秒内被重新补上，等价于「牛奶解不掉」。</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID)
public final class DeathPenaltyHandler {
    // ---- 存档键 ----
    private static final String K_EVER_DIED = "dp_everDied";
    private static final String K_CHAIN = "dp_chain";
    private static final String K_LAST_DEATH = "dp_lastDeath";
    private static final String K_PENDING = "dp_pending";
    private static final String K_LEVEL = "dp_level";
    private static final String K_LOCK_HP = "dp_lockHp";
    private static final String K_UNTIL = "dp_until";
    private static final String K_FRAGILE_LVL = "dp_fragileLvl";
    private static final String K_FRAGILE_UNTIL = "dp_fragileUntil";
    private static final String K_E = "dp_e_";
    /** 饱食度回满后的免伤窗口（结束时间）。 */
    private static final String K_MERCY_UNTIL = "dp_mercyUntil";
    /** 本次诅咒是否已经用掉了这一次免伤。 */
    private static final String K_MERCY_USED = "dp_mercyUsed";
    /** 上一 tick 的饥饿值，用来识别「刚刚回满」这个瞬间。 */
    private static final String K_PREV_FOOD = "dp_prevFood";

    private static final String[] PENALTY_EFFECTS = {"hunger", "slowness", "weakness", "mining", "nausea"};

    private static final UUID FRAGILE_UUID = UUID.fromString("7b1e5a2c-3f4d-4a91-9c6e-2d8b0f5a73c1");
    private static final String FRAGILE_MOD_NAME = "deathpenalty.fragile_will";

    /** 三档惩罚的生命锁定值（点）。 */
    public static float lockHealth(int level) {
        return switch (level) {
            case 1 -> 10.0F;
            case 2 -> 5.0F;
            default -> 2.0F;
        };
    }

    /** 三档诅咒的饥饿值锁定（点）：I 4、II 4、III 1。 */
    public static int lockHunger(int level) {
        return switch (level) {
            case 1, 2 -> 4;
            default -> 1;
        };
    }

    /** 三档诅咒的主时长（tick）：3 / 5 / 10 分钟。 */
    public static int penaltyDuration(int level) {
        return switch (level) {
            case 1 -> 3 * 60 * 20;
            case 2 -> 5 * 60 * 20;
            default -> 10 * 60 * 20;
        };
    }

    /** 饱食度回满后获得的免伤窗口（tick）。 */
    public static int mercyTicks() {
        return Config.CURSE_MERCY_SECONDS.get() * 20;
    }

    private static MobEffect effectFor(String key) {
        return switch (key) {
            case "hunger" -> MobEffects.HUNGER;
            case "slowness" -> MobEffects.MOVEMENT_SLOWDOWN;
            case "weakness" -> MobEffects.WEAKNESS;
            case "mining" -> MobEffects.DIG_SLOWDOWN;
            case "nausea" -> MobEffects.CONFUSION;
            default -> null;
        };
    }

    /** 各档的等级：I 全是 I 级；II 只有饥饿 III；III 是饥饿 IV / 缓慢 II / 虚弱 II / 挖掘疲劳 III / 反胃 I。 */
    private static int amplifier(int level, String key) {
        if (level <= 1) {
            return 0;
        }
        if (level == 2) {
            return "hunger".equals(key) ? 2 : 0; // 饥饿 III
        }
        return switch (key) {
            case "hunger" -> 3;                 // 饥饿 IV
            case "slowness" -> 1;               // 缓慢 II
            case "weakness" -> 1;               // 虚弱 II
            case "mining" -> 2;                 // 挖掘疲劳 III
            default -> 0;                       // 反胃 I
        };
    }

    private static int effectTicks(int level, String key) {
        if (level == 1) {
            return switch (key) {
                case "hunger" -> 3 * 60 * 20;
                case "nausea" -> 8 * 20;
                default -> 60 * 20;
            };
        }
        if (level == 2) {
            return switch (key) {
                case "hunger" -> 5 * 60 * 20;
                case "nausea" -> 10 * 20;
                default -> 90 * 20;
            };
        }
        return switch (key) {
            case "hunger" -> 5 * 60 * 20;
            case "nausea" -> 15 * 20;
            default -> 90 * 20;
        };
    }

    /** 玩家可能正处于断线/假人状态，发消息失败不该把服务端带崩。 */
    private static void notify(Player player, Component message) {
        if (player instanceof ServerPlayer serverPlayer) {
            try {
                serverPlayer.sendSystemMessage(message);
            } catch (RuntimeException ignored) {
                // 假人 / 已断线的玩家没有连接，忽略
            }
        }
    }

    private static int clampFragile(int level) {
        return Math.max(1, Math.min(5, level));
    }

    // ---------------------------------------------------------------- 激活惩罚

    /** 真正施加某一级诅咒（重生后 / 调试命令调用）。 */
    public static void activate(Player player, int level) {
        level = Math.max(1, Math.min(3, level));
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();

        data.putInt(K_LEVEL, level);
        data.putLong(K_UNTIL, now + penaltyDuration(level));
        data.putFloat(K_LOCK_HP, lockHealth(level));
        // 新一轮诅咒：免伤窗口重新计
        data.remove(K_MERCY_UNTIL);
        data.putBoolean(K_MERCY_USED, false);

        // 信标减伤：重生点（没有重生点就按玩家当前位置）落在激活的信标范围内时，
        // 不施加任何 debuff（意志薄弱除外），但血量与饥饿值照样扣
        boolean mitigated = isMitigatedAtSpawn(player);
        if (!mitigated) {
            for (String key : PENALTY_EFFECTS) {
                data.putLong(K_E + key, now + effectTicks(level, key));
            }
        } else {
            for (String key : PENALTY_EFFECTS) {
                data.remove(K_E + key);
            }
        }

        // 硬锁血 + 饥饿值（上限不变，可自然恢复）
        if (player.getHealth() > lockHealth(level)) {
            player.setHealth(lockHealth(level));
        }
        player.getFoodData().setFoodLevel(lockHunger(level));
        player.getFoodData().setSaturation(0.0F);
        player.getFoodData().setExhaustion(0.0F);
        // 记下这一刻的饥饿值：只有「之后回满」才会给免伤，避免一直免疫
        data.putInt(K_PREV_FOOD, lockHunger(level));

        if (!mitigated) {
            for (String key : PENALTY_EFFECTS) {
                ensureEffect(player, effectFor(key), amplifier(level, key), effectTicks(level, key));
            }
        }
        // 可见状态：物品栏里能看到「死亡诅咒」效果，HUD 也靠它读等级与倒计时
        ensureEffect(player, ModEffects.DEATH_PENALTY.get(), level - 1, penaltyDuration(level));
        // 诅咒 III 自带 1 小时「意志薄弱」I 级（/deathpenalty apply 3 也要按同样规则生效，
        // 信标减伤也不会去掉意志薄弱）
        if (level >= 3 && data.getLong(K_FRAGILE_UNTIL) <= now) {
            data.putInt(K_FRAGILE_LVL, clampFragile(Math.max(1, data.getInt(K_FRAGILE_LVL))));
            data.putLong(K_FRAGILE_UNTIL, now + Config.chainWindowTicks());
        }
        applyFragileModifier(player, data);
        long fragileUntil = data.getLong(K_FRAGILE_UNTIL);
        if (fragileUntil > now) {
            ensureEffect(player, ModEffects.FRAGILE_WILL.get(),
                    clampFragile(data.getInt(K_FRAGILE_LVL)) - 1, (int) (fragileUntil - now));
        }
    }

    /** GameTest 用：强制信标减伤判定的结果（null = 走真实的信标检测）。 */
    static Boolean forcedMitigation;

    public static void setForcedMitigation(Boolean value) {
        forcedMitigation = value;
    }

    /** 重生点是否在激活的信标范围内（重生点没有就退回玩家当前位置）。 */
    public static boolean isMitigatedAtSpawn(Player player) {
        if (forcedMitigation != null) {
            return forcedMitigation;
        }
        if (!Config.CURSE_BEACON_MITIGATION.get()) {
            return false;
        }
        Vec3 probe = player.position();
        if (player instanceof ServerPlayer serverPlayer) {
            BlockPos respawn = serverPlayer.getRespawnPosition();
            if (respawn != null) {
                probe = Vec3.atCenterOf(respawn);
            }
        }
        return BeaconMercy.covers(player, probe);
    }

    private static void ensureEffect(Player player, MobEffect effect, int amp, int ticks) {
        if (effect == null || ticks <= 0) {
            return;
        }
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.getAmplifier() >= amp && current.getDuration() >= ticks - 5) {
            return;
        }
        player.addEffect(new MobEffectInstance(effect, ticks, amp, false, false, true));
    }

    // ---------------------------------------------------------------- 意志薄弱

    private static void applyFragileModifier(Player player, CompoundTag data) {
        long until = data.getLong(K_FRAGILE_UNTIL);
        if (until <= 0 || player.level().getGameTime() >= until) {
            return;
        }
        applyFragileModifier(player, clampFragile(data.getInt(K_FRAGILE_LVL)));
    }

    private static void applyFragileModifier(Player player, int fragileLevel) {
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) {
            return;
        }
        int wantedLevel = clampFragile(fragileLevel);
        double amount = FragileWillEffect.multiplier(wantedLevel) - 1.0D;
        AttributeModifier current = attr.getModifier(FRAGILE_UUID);
        if (current != null && Math.abs(current.getAmount() - amount) < 1.0E-6D) {
            return;
        }
        if (current != null) {
            attr.removeModifier(FRAGILE_UUID);
        }
        attr.addPermanentModifier(new AttributeModifier(FRAGILE_UUID, FRAGILE_MOD_NAME, amount,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private static void removeFragileModifier(Player player) {
        AttributeInstance attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr != null && attr.getModifier(FRAGILE_UUID) != null) {
            attr.removeModifier(FRAGILE_UUID);
        }
    }

    private static void clearFragile(Player player) {
        CompoundTag data = player.getPersistentData();
        removeFragileModifier(player);
        player.removeEffect(ModEffects.FRAGILE_WILL.get());
        data.remove(K_FRAGILE_LVL);
        data.remove(K_FRAGILE_UNTIL);
    }

    // ---------------------------------------------------------------- 清除惩罚

    /** 清掉当前这一轮惩罚（锁血 + 五个负面效果），保留意志薄弱与链条计数。 */
    public static void clearPenalty(Player player) {
        CompoundTag data = player.getPersistentData();
        for (String key : PENALTY_EFFECTS) {
            MobEffect effect = effectFor(key);
            if (effect != null) {
                player.removeEffect(effect);
            }
            data.remove(K_E + key);
        }
        player.removeEffect(ModEffects.DEATH_PENALTY.get());
        data.remove(K_UNTIL);
        data.remove(K_LOCK_HP);
        data.remove(K_MERCY_UNTIL);
        data.remove(K_MERCY_USED);
        data.remove(K_PREV_FOOD);
        data.putInt(K_LEVEL, 0);
    }

    /** 圣灵祝福：解除当前惩罚 + 清除意志薄弱 + 重置连续死亡计时。 */
    public static boolean bless(Player player) {
        CompoundTag data = player.getPersistentData();
        boolean hadSomething = data.getLong(K_UNTIL) > 0
                || data.getLong(K_FRAGILE_UNTIL) > 0
                || data.getInt(K_CHAIN) > 0;
        clearPenalty(player);
        clearFragile(player);
        if (Config.RESET_ON_BLESSING.get()) {
            data.putInt(K_CHAIN, 0);
            data.putLong(K_LAST_DEATH, 0L);
        }
        return hadSomething;
    }

    /** 圣灵祝福效果的持续时间：1 小时。 */
    public static final int BLESSING_EFFECT_TICKS = 60 * 60 * 20;

    /** 没有惩罚时受到圣灵祝福：获得 1 小时「圣灵祝福」效果，可赦免一次死亡惩罚。 */
    public static void grantSpiritBlessing(Player player) {
        boolean applied = player.addEffect(new MobEffectInstance(ModEffects.SPIRIT_BLESSING.get(),
                BLESSING_EFFECT_TICKS, 0, false, true, true));
        Deathpenalty.LOGGER.debug("[DP] spirit blessing granted applied={} has={}", applied,
                player.hasEffect(ModEffects.SPIRIT_BLESSING.get()));
    }

    public static boolean hasSpiritBlessing(Player player) {
        return player.hasEffect(ModEffects.SPIRIT_BLESSING.get());
    }

    // ---------------------------------------------------------------- 死亡 / 重生
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!Config.enabled()) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();

        // 存档内第一次死亡：完全豁免，不计数、不启计时
        if (!data.getBoolean(K_EVER_DIED)) {
            data.putBoolean(K_EVER_DIED, true);
            data.putInt(K_CHAIN, 0);
            data.putLong(K_LAST_DEATH, 0L);
            data.putInt(K_PENDING, 0);
            notify(player, Component.translatable("deathpenalty.msg.first_death").withStyle(ChatFormatting.GRAY));
            return;
        }

        // 圣灵祝福：替玩家挡下一次死亡惩罚——不计数、不给惩罚、也不开启/刷新累计计时
        if (player.hasEffect(ModEffects.SPIRIT_BLESSING.get())) {
            player.removeEffect(ModEffects.SPIRIT_BLESSING.get());
            data.putInt(K_PENDING, 0);
            notify(player, Component.translatable("deathpenalty.msg.pardoned").withStyle(ChatFormatting.AQUA));
            return;
        }

        long lastDeath = data.getLong(K_LAST_DEATH);
        int chain = data.getInt(K_CHAIN);        // 注意用 != 0 而不是 > 0：GameTest 世界的 gameTime 很小，测试里构造的「很久以前」
        // 可能是负数；只要能证明「距离上次死亡超过窗口」就应该归零。
        if (lastDeath != 0L && now - lastDeath > Config.chainWindowTicks()) {
            chain = 0; // 超过窗口，链条归零
        }
        chain++;
        int level = Math.min(chain, 3);
        data.putInt(K_CHAIN, chain);
        data.putLong(K_LAST_DEATH, now);
        data.putInt(K_PENDING, level);

        // 意志薄弱：效果内每死一次 +1 级并刷新时长；III 级惩罚首次死亡时赋予 I 级
        long fragileUntil = data.getLong(K_FRAGILE_UNTIL);
        if (fragileUntil > now) {
            int fragileLevel = clampFragile(data.getInt(K_FRAGILE_LVL) + 1);
            data.putInt(K_FRAGILE_LVL, fragileLevel);
            data.putLong(K_FRAGILE_UNTIL, now + Config.chainWindowTicks());
        } else if (level >= 3) {
            data.putInt(K_FRAGILE_LVL, 1);
            data.putLong(K_FRAGILE_UNTIL, now + Config.chainWindowTicks());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        CompoundTag from = event.getOriginal().getPersistentData();
        CompoundTag to = event.getEntity().getPersistentData();
        for (String key : new String[]{K_EVER_DIED, K_CHAIN, K_LAST_DEATH, K_PENDING, K_LEVEL, K_LOCK_HP,
                K_UNTIL, K_FRAGILE_LVL, K_FRAGILE_UNTIL, K_MERCY_UNTIL, K_MERCY_USED, K_PREV_FOOD}) {
            if (from.contains(key)) {
                to.put(key, from.get(key).copy());
            }
        }
        for (String key : PENALTY_EFFECTS) {
            if (from.contains(K_E + key)) {
                to.put(K_E + key, from.get(K_E + key).copy());
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered()) {
            return;
        }
        Player player = event.getEntity();
        CompoundTag data = player.getPersistentData();
        removeFragileModifier(player); // 新身体没有旧修饰器，保险起见清一次
        int pending = data.getInt(K_PENDING);
        if (pending > 0 && Config.enabled()) {
            data.putInt(K_PENDING, 0);
            activate(player, pending); // 按需求：处罚生效时不再往聊天框发提示，只靠 HUD / 物品栏效果
        } else {
            data.putInt(K_PENDING, 0);
            tickEnsure(player, data, player.level().getGameTime(), true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tickEnsure(player, player.getPersistentData(), player.level().getGameTime(), true);
        }
    }

    /**
     * 免伤窗口内挡下伤害：这次攻击完全无效，窗口随即失效（等价于「受到圣灵庇佑的半神之躯」）。
     */
    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long mercyUntil = data.getLong(K_MERCY_UNTIL);
        if (mercyUntil > now && data.getLong(K_UNTIL) > now) {
            data.remove(K_MERCY_UNTIL);
            data.putBoolean(K_MERCY_USED, true);
            event.setCanceled(true);
            if (player.level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9F, 1.3F);
            }
        }
    }

    // ---------------------------------------------------------------- tick

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = player.getPersistentData();
        if (!data.contains(K_UNTIL) && !data.contains(K_FRAGILE_UNTIL)) {
            return;
        }
        long now = player.level().getGameTime();
        boolean refreshEffects = player.tickCount % 10 == 0;
        tickEnsure(player, data, now, refreshEffects);
    }

    /** 每 tick 兜底：锁血、补回被牛奶/指令清掉的效果、到期清理。 */
    /** 每 tick 兜底（public 便于 GameTest 直接驱动）。 */
    public static void tickEnsure(Player player, CompoundTag data, long now, boolean refreshEffects) {
        long until = data.getLong(K_UNTIL);
        if (until > 0) {
            if (now >= until) {
                clearPenalty(player);
                notify(player, Component.translatable("deathpenalty.msg.expired").withStyle(ChatFormatting.GRAY));
            } else {
                float lock = data.getFloat(K_LOCK_HP);
                if (lock > 0 && player.getHealth() > lock + 1.0E-4F) {
                    player.setHealth(lock);
                }

                // 免伤窗口：诅咒期间把饥饿值重新吃满的那一刻，获得 30 秒免伤；
                // 窗口内挨到伤害就把这次伤害完全挡掉、窗口随即失效（每轮诅咒只给一次挡下的机会）。
                long mercyUntil = data.getLong(K_MERCY_UNTIL);
                if (mercyUntil > 0 && now >= mercyUntil) {
                    data.remove(K_MERCY_UNTIL);
                }
                int food = player.getFoodData().getFoodLevel();
                int prevFood = data.getInt(K_PREV_FOOD);
                if (Config.CURSE_MERCY_ENABLED.get()
                        && !data.getBoolean(K_MERCY_USED)
                        && data.getLong(K_MERCY_UNTIL) <= 0
                        && food >= 20 && prevFood < 20) {
                    data.putLong(K_MERCY_UNTIL, now + mercyTicks());
                    if (player.level() instanceof ServerLevel serverLevel) {
                        serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7F, 1.6F);
                    }
                }
                data.putInt(K_PREV_FOOD, food);

                if (refreshEffects) {
                    int level = data.getInt(K_LEVEL);
                    for (String key : PENALTY_EFFECTS) {
                        long effectUntil = data.getLong(K_E + key);
                        if (effectUntil > now) {
                            ensureEffect(player, effectFor(key), amplifier(level, key), (int) (effectUntil - now));
                        }
                    }
                    // 可见的「死亡惩罚」效果：被牛奶 /effect clear 掉就补回，等级变化时重挂，
                    // 但不去追时长（让客户端自己倒计时，避免效果列表里的秒数抖动）
                    MobEffectInstance visible = player.getEffect(ModEffects.DEATH_PENALTY.get());
                    if (visible == null || visible.getAmplifier() != level - 1) {
                        ensureEffect(player, ModEffects.DEATH_PENALTY.get(), level - 1, (int) (until - now));
                    }
                }
            }
        }

        long fragileUntil = data.getLong(K_FRAGILE_UNTIL);
        if (fragileUntil > 0) {
            if (now >= fragileUntil) {
                clearFragile(player);
            } else {
                int fragileLevel = clampFragile(data.getInt(K_FRAGILE_LVL));
                applyFragileModifier(player, fragileLevel);
                if (refreshEffects) {
                    ensureEffect(player, ModEffects.FRAGILE_WILL.get(), fragileLevel - 1,
                            (int) (fragileUntil - now));
                }
            }
        }
    }

    // ---------------------------------------------------------------- 给命令用

    public static String describe(Player player) {
        CompoundTag data = player.getPersistentData();
        long now = player.level().getGameTime();
        long until = data.getLong(K_UNTIL);
        long fragileUntil = data.getLong(K_FRAGILE_UNTIL);
        return "everDied=" + data.getBoolean(K_EVER_DIED)
                + " chain=" + data.getInt(K_CHAIN)
                + " level=" + data.getInt(K_LEVEL)
                + " lock=" + data.getFloat(K_LOCK_HP)
                + " penaltyLeft=" + (until > now ? (until - now) / 20 + "s" : "-")
                + " fragile=" + (fragileUntil > now
                        ? (data.getInt(K_FRAGILE_LVL) + "/" + (fragileUntil - now) / 20 + "s")
                        : "-")
                + " maxHealth=" + player.getMaxHealth()
                + " health=" + player.getHealth()
                + " mercy=" + (data.getLong(K_MERCY_UNTIL) > now
                        ? (data.getLong(K_MERCY_UNTIL) - now) / 20 + "s" : "-")
                + " blessing=" + (hasSpiritBlessing(player) ? "yes" : "-");
    }

    public static void resetEverything(Player player) {
        CompoundTag data = player.getPersistentData();
        clearPenalty(player);
        clearFragile(player);
        data.putBoolean(K_EVER_DIED, false);
        data.putInt(K_CHAIN, 0);
        data.putLong(K_LAST_DEATH, 0L);
        data.putInt(K_PENDING, 0);
    }

    private DeathPenaltyHandler() {
    }
}
