package com.emberwake;

import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

@Mod(EmberwakeMod.MODID)
public class EmberwakeMod {
    public static final String MODID = "emberwake";

    public EmberwakeMod(IEventBus bus) {
        ModEntities.ENTITIES.register(bus);
        ModItems.ITEMS.register(bus);
        bus.addListener(this::registerAttributes);
        bus.addListener(this::buildTabs);
    }

    private void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(ModEntities.EMBER_TYRANT.get(), EmberTyrant.createAttributes().build());
    }

    private void buildTabs(BuildCreativeModeTabContentsEvent e) {
        if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(ModItems.TYRANT_SPAWN_EGG);
        if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(ModItems.EMBER_MAUL);
        if (e.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            e.accept(ModItems.TYRANT_HEART);
            e.accept(ModItems.SMOLDERING_SIGIL);
        }
    }
}
