package com.example.deathpenalty.registry;

import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.item.SpiritBlessingItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = Deathpenalty.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, Deathpenalty.MOD_ID);

    public static final RegistryObject<Item> SPIRIT_BLESSING =
            ITEMS.register("spirit_blessing", () -> new SpiritBlessingItem(new Item.Properties().stacksTo(16)));

    @SubscribeEvent
    public static void buildTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(new ItemStack(SPIRIT_BLESSING.get()));
        }
    }

    private ModItems() {
    }
}
