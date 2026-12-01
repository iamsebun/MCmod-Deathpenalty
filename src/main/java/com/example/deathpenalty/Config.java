package com.example.deathpenalty;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * 全部可调数值都在这里，方便服主调整惩罚强度。
 */
public final class Config {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.BooleanValue ENABLED;
    public static final ForgeConfigSpec.IntValue CHAIN_WINDOW_MINUTES;
    public static final ForgeConfigSpec.BooleanValue RESET_ON_BLESSING;
    public static final ForgeConfigSpec.IntValue BLESSING_RADIUS;
    public static final ForgeConfigSpec.IntValue BLESSING_LOOT_PERCENT;
    public static final ForgeConfigSpec.IntValue BLESSING_MAX_PER_CHEST;

    public static final ForgeConfigSpec.BooleanValue HUD_ENABLED;
    public static final ForgeConfigSpec.IntValue HUD_X_OFFSET;
    public static final ForgeConfigSpec.IntValue HUD_Y_OFFSET;

    public static final ForgeConfigSpec.BooleanValue CURSE_MERCY_ENABLED;
    public static final ForgeConfigSpec.IntValue CURSE_MERCY_SECONDS;
    public static final ForgeConfigSpec.BooleanValue CURSE_BEACON_MITIGATION;

    /** 当前生效的 TOML 配置文件，供 /deathpenalty hud 写回用（由 Config.ConfigEvents 捕获）。 */
    private static ModConfig configFile;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.comment("死亡惩罚 / Death Penalty").push("general");
        ENABLED = b.comment("总开关：关闭后不再施加任何死亡诅咒（已存在的诅咒仍会被清理）")
                .define("enabled", true);
        CHAIN_WINDOW_MINUTES = b.comment("连续死亡计时窗口（分钟）。超过该时间没有死亡，下次死亡的诅咒回到 I 级")
                .defineInRange("chain_window_minutes", 60, 1, 1440);
        RESET_ON_BLESSING = b.comment("圣灵祝福是否同时重置连续死亡计时")
                .define("reset_chain_on_blessing", true);
        b.pop();

        b.comment("圣灵祝福 / Spirit Blessing").push("blessing");
        BLESSING_RADIUS = b.comment("投掷落地后解除惩罚的水平半径（格）")
                .defineInRange("radius", 5, 1, 32);
        BLESSING_LOOT_PERCENT = b.comment("远古城市宝箱出现圣灵祝福的百分比概率")
                .defineInRange("loot_chance_percent", 15, 0, 100);
        BLESSING_MAX_PER_CHEST = b.comment("单个宝箱最多出现几个圣灵祝福")
                .defineInRange("max_per_chest", 2, 1, 8);
        b.pop();

        b.comment("死亡诅咒 / Curse").push("curse");
        CURSE_MERCY_ENABLED = b.comment("诅咒期间把饱食度吃满是否获得一段免伤窗口")
                .define("mercy_on_full_hunger", true);
        CURSE_MERCY_SECONDS = b.comment("免伤窗口时长（秒）。窗口内受到的第一次伤害会被完全挡下，随后窗口失效")
                .defineInRange("mercy_seconds", 30, 1, 300);
        CURSE_BEACON_MITIGATION = b.comment("重生点位于激活的信标范围内时是否减轻诅咒（不施加 debuff，但仍扣血量与饥饿值）")
                .define("beacon_mitigation", true);
        b.pop();

        b.comment("HUD / 死亡诅咒等级与倒计时（显示在物品栏上方，红底黑字）").push("hud");
        HUD_ENABLED = b.comment("是否显示 HUD")
                .define("enabled", true);
        HUD_X_OFFSET = b.comment("HUD 水平偏移（像素，正数向右）。游戏里可用 /deathpenalty hud <x> <y> 修改并写回本文件")
                .defineInRange("x_offset", 0, -2000, 2000);
        HUD_Y_OFFSET = b.comment("HUD 垂直偏移（像素，正数向下 / 负数向上）")
                .defineInRange("y_offset", 0, -2000, 2000);
        b.pop();

        SPEC = b.build();
    }

    private Config() {
    }

    public static int chainWindowTicks() {
        return CHAIN_WINDOW_MINUTES.get() * 60 * 20;
    }

    public static boolean enabled() {
        return ENABLED.get();
    }

    /** 修改 HUD 偏移并写回 TOML；返回是否成功写盘。 */
    public static boolean setHudOffset(int x, int y) {
        HUD_X_OFFSET.set(x);
        HUD_Y_OFFSET.set(y);
        if (configFile == null) {
            return false;
        }
        configFile.save();
        return true;
    }

    static void bindConfigFile(ModConfig file) {
        configFile = file;
    }

    /** 配置文件加载/重载时捕获 ModConfig 句柄，命令里才存得回去。 */
    @Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ConfigEvents {
        @SubscribeEvent
        public static void onConfig(ModConfigEvent event) {
            if (event.getConfig().getSpec() == SPEC) {
                bindConfigFile(event.getConfig());
            }
        }
    }
}
