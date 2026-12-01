package com.example.deathpenalty.client;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.logic.HudLayout;
import com.example.deathpenalty.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 物品栏上方的死亡惩罚 HUD：红底黑字，显示当前等级与倒计时。
 *
 * <p>数据来源是同步到客户端的「死亡惩罚」效果（amplifier = 等级 - 1，duration = 剩余时间），
 * 所以倒计时结束或圣灵祝福清掉惩罚后，HUD 会自动消失。
 *
 * <p>身上带「圣灵祝福」（可赦免一次死亡惩罚）时，同一位置下方多一行金底的庇护倒计时。
 */
@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID, value = Dist.CLIENT)
public final class PenaltyHudOverlay {
    private static final int PENALTY_BACKGROUND = 0xE0A01010; // 红底（略透明）
    private static final int BLESSING_BACKGROUND = 0xE0B8860B; // 金底
    private static final int TEXT_COLOR = 0xFF000000;          // 黑字
    private static final int PADDING_X = 4;
    private static final int PADDING_Y = 2;
    private static final int LINE_HEIGHT = 12;

    @SubscribeEvent
    public static void onRenderHud(RenderGuiOverlayEvent.Post event) {
        if (!VanillaGuiOverlay.HOTBAR.id().equals(event.getOverlay().id())) {
            return;
        }
        if (!Config.HUD_ENABLED.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui) {
            return;
        }
        MobEffectInstance penalty = minecraft.player.getEffect(ModEffects.DEATH_PENALTY.get());
        MobEffectInstance blessing = minecraft.player.getEffect(ModEffects.SPIRIT_BLESSING.get());
        if (penalty == null && blessing == null) {
            return;
        }

        GuiGraphics graphics = event.getGuiGraphics();
        Font font = minecraft.font;
        int centerX = HudLayout.anchorX(event.getWindow().getGuiScaledWidth(), Config.HUD_X_OFFSET.get());
        int top = HudLayout.anchorY(event.getWindow().getGuiScaledHeight(), Config.HUD_Y_OFFSET.get());

        if (penalty != null) {
            int level = penalty.getAmplifier() + 1;
            drawLine(graphics, font, centerX, top, Component.translatable("deathpenalty.hud.penalty",
                    HudLayout.roman(level), HudLayout.clock(penalty.getDuration())), PENALTY_BACKGROUND);
            top += LINE_HEIGHT;
        }
        if (blessing != null) {
            drawLine(graphics, font, centerX, top, Component.translatable("deathpenalty.hud.blessing",
                    HudLayout.clock(blessing.getDuration())), BLESSING_BACKGROUND);
        }
    }

    private static void drawLine(GuiGraphics graphics, Font font, int centerX, int top,
                                 Component text, int background) {
        int width = font.width(text);
        int left = centerX - width / 2;
        graphics.fill(left - PADDING_X, top - PADDING_Y, left + width + PADDING_X, top + 9 + PADDING_Y, background);
        graphics.drawString(font, text, left, top, TEXT_COLOR, false);
    }

    private PenaltyHudOverlay() {
    }
}
