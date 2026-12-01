package com.example.deathpenalty.loot;

import com.example.deathpenalty.Config;
import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 往远古城市（1.20.1 的「远古遗迹」）宝箱战利品表里加圣灵祝福：
 * 每箱 15% 概率出 1-2 个（M5=A）。
 */
@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID)
public final class LootEvents {
    private static final ResourceLocation ANCIENT_CITY_CHEST =
            new ResourceLocation("minecraft", "chests/ancient_city");
    private static final String POOL_NAME = "deathpenalty_blessing";

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!Config.enabled() || !ANCIENT_CITY_CHEST.equals(event.getName())) {
            return;
        }
        if (event.getTable().getPool(POOL_NAME) != null) {
            return;
        }
        int chance = Math.max(0, Math.min(100, Config.BLESSING_LOOT_PERCENT.get()));
        if (chance <= 0) {
            return;
        }
        int maxCount = Math.max(1, Math.min(8, Config.BLESSING_MAX_PER_CHEST.get()));

        LootPool pool = LootPool.lootPool()
                .name(POOL_NAME)
                .setRolls(ConstantValue.exactly(1.0F))
                .add(EmptyLootItem.emptyItem().setWeight(100 - chance))
                .add(LootItem.lootTableItem(ModItems.SPIRIT_BLESSING.get())
                        .setWeight(chance)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, (float) maxCount))))
                .build();
        event.getTable().addPool(pool);
        Deathpenalty.LOGGER.debug("[deathpenalty] injected spirit blessing pool into {}", ANCIENT_CITY_CHEST);
    }

    private LootEvents() {
    }
}
