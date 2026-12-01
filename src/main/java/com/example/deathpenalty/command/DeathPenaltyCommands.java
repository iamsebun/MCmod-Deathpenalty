package com.example.deathpenalty.command;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.logic.DeathPenaltyHandler;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * /deathpenalty status|reset|apply &lt;1-3&gt;|firstdeath —— 调试与验收用（需要 2 级权限）。
 */
@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID)
public final class DeathPenaltyCommands {
    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("deathpenalty")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(DeathPenaltyCommands::status))
                .then(Commands.literal("reset").executes(DeathPenaltyCommands::reset))
                .then(Commands.literal("firstdeath").executes(DeathPenaltyCommands::firstDeath))
                .then(Commands.literal("apply")
                        .then(Commands.literal("1").executes(ctx -> apply(ctx, 1)))
                        .then(Commands.literal("2").executes(ctx -> apply(ctx, 2)))
                        .then(Commands.literal("3").executes(ctx -> apply(ctx, 3))))
                .then(Commands.literal("hud")
                        .executes(DeathPenaltyCommands::hudInfo)
                        .then(Commands.literal("reset").executes(DeathPenaltyCommands::hudReset))
                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                        .executes(ctx -> hudSet(ctx, ctx.getArgument("x", Integer.class),
                                                ctx.getArgument("y", Integer.class)))))));
    }

    private static ServerPlayer player(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().getPlayer();
    }

    private static int status(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = player(ctx);
        if (player == null) {
            ctx.getSource().sendFailure(Component.literal("需要玩家执行"));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(DeathPenaltyHandler.describe(player))
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = player(ctx);
        if (player == null) {
            return 0;
        }
        DeathPenaltyHandler.resetEverything(player);
        ctx.getSource().sendSuccess(() -> Component.literal("死亡祖咒状态已完全重置").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int firstDeath(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = player(ctx);
        if (player == null) {
            return 0;
        }
        player.getPersistentData().putBoolean("dp_everDied", false);
        ctx.getSource().sendSuccess(() -> Component.literal("已把「首次死亡豁免」还给你").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int apply(CommandContext<CommandSourceStack> ctx, int level) {
        ServerPlayer player = player(ctx);
        if (player == null) {
            return 0;
        }
        DeathPenaltyHandler.activate(player, level);
        ctx.getSource().sendSuccess(() -> Component.literal("已施加死亡祖咒 " + level).withStyle(ChatFormatting.RED), false);
        return 1;
    }

    private static int hudInfo(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                        "HUD 偏移：x=" + Config.HUD_X_OFFSET.get() + " y=" + Config.HUD_Y_OFFSET.get()
                                + "（+x 向右，+y 向上；/deathpenalty hud <x> <y> 修改，hud reset 复位）")
                .withStyle(ChatFormatting.AQUA), false);
        return 1;
    }

    private static int hudSet(CommandContext<CommandSourceStack> ctx, int x, int y) {
        int clampedX = Math.max(-2000, Math.min(2000, x));
        int clampedY = Math.max(-2000, Math.min(2000, y));
        boolean saved = Config.setHudOffset(clampedX, clampedY);
        ctx.getSource().sendSuccess(() -> Component.literal(
                        "HUD 位置已设为 x=" + clampedX + " y=" + clampedY
                                + (saved ? "（已写回配置文件）" : "（仅本次生效，写盘失败）"))
                .withStyle(saved ? ChatFormatting.GREEN : ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int hudReset(CommandContext<CommandSourceStack> ctx) {
        boolean saved = Config.setHudOffset(0, 0);
        ctx.getSource().sendSuccess(() -> Component.literal(
                        "HUD 已回到默认位置（物品栏正上方居中）" + (saved ? "，并已写回配置文件" : ""))
                .withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private DeathPenaltyCommands() {
    }
}
