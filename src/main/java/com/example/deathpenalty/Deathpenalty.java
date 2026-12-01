package com.example.deathpenalty;

import com.example.deathpenalty.registry.ModEffects;
import com.example.deathpenalty.registry.ModEntities;
import com.example.deathpenalty.registry.ModItems;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(Deathpenalty.MOD_ID)
public class Deathpenalty {
    public static final String MOD_ID = "deathpenalty";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Deathpenalty() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModItems.ITEMS.register(bus);
        ModEffects.EFFECTS.register(bus);
        ModEntities.ENTITIES.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        LOGGER.info("[{}] loaded (death curse I/II/III + fragile will + spirit blessing + beacon mercy)", MOD_ID);
    }
}
