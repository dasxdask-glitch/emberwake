package com.emberwake;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EmberwakeMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<EmberTyrant>> EMBER_TYRANT =
            ENTITIES.register("ember_tyrant", () ->
                    EntityType.Builder.of(EmberTyrant::new, MobCategory.MONSTER)
                            .sized(1.2f, 3.5f)
                            .fireImmune()
                            .clientTrackingRange(12)
                            .build("ember_tyrant"));
}
