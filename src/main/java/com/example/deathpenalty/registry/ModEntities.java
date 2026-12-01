package com.example.deathpenalty.registry;

import com.example.deathpenalty.Deathpenalty;
import com.example.deathpenalty.entity.SpiritBlessingEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, Deathpenalty.MOD_ID);

    public static final RegistryObject<EntityType<SpiritBlessingEntity>> SPIRIT_BLESSING =
            ENTITIES.register("spirit_blessing", () -> EntityType.Builder
                    .<SpiritBlessingEntity>of(SpiritBlessingEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(10)
                    .build("spirit_blessing"));

    private ModEntities() {
    }
}
