package com.example.deathpenalty.client;

import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.registry.ModEffects;
import com.mojang.datafixers.util.Either;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 给自定义状态效果补一行描述（原版不显示效果描述，这里挂在物品栏效果图标的 tooltip 上）。
 */
@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID, value = Dist.CLIENT)
public final class EffectTooltipHandler {
    private static final List<Entry> DESCRIPTIONS = List.of(
            new Entry("effect.deathpenalty.fragile_will", "deathpenalty.desc.fragile_will"),
            new Entry("effect.deathpenalty.spirit_blessing", "deathpenalty.desc.spirit_blessing"));

    @SubscribeEvent
    public static void onGatherComponents(RenderTooltipEvent.GatherComponents event) {
        // 只处理「状态效果的 tooltip」（物品栏右侧那一列）：物品 tooltip 的堆栈非空，直接跳过，
        // 否则名字叫「圣灵祝福」的物品也会被当成同名效果，描述会重复出现一行。
        if (!event.getItemStack().isEmpty()) {
            return;
        }
        List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
        if (elements.isEmpty()) {
            return;
        }
        String title = elements.get(0).left().map(FormattedText::getString).orElse(null);
        if (title == null) {
            return;
        }
        for (Entry entry : DESCRIPTIONS) {
            if (title.equals(Component.translatable(entry.titleKey()).getString())) {
                elements.add(Either.left(Component.translatable(entry.descriptionKey())
                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
                return;
            }
        }
    }

    /** 供其它地方复用的效果显示名比较（防止多行/多语言差异）。 */
    static boolean matches(MobEffect effect, String text) {
        return effect != null && Component.translatable(effect.getDescriptionId()).getString().equals(text);
    }

    private record Entry(String titleKey, String descriptionKey) {
    }

    private EffectTooltipHandler() {
    }
}
