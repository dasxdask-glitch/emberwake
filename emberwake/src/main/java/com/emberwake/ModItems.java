package com.emberwake;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(EmberwakeMod.MODID);

    public static final DeferredItem<Item> TYRANT_HEART =
            ITEMS.registerSimpleItem("tyrant_heart", new Item.Properties().fireResistant().rarity(Rarity.EPIC));

    public static final DeferredItem<Item> SMOLDERING_SIGIL =
            ITEMS.register("smoldering_sigil", () -> new SmolderingSigilItem(
                    new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.RARE)));

    public static final DeferredItem<Item> EMBER_MAUL =
            ITEMS.register("ember_maul", () -> new EmberMaulItem(Tiers.NETHERITE,
                    new Item.Properties()
                            .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 8, -3.1f))
                            .fireResistant().rarity(Rarity.EPIC)));

    public static final DeferredItem<Item> TYRANT_SPAWN_EGG =
            ITEMS.register("ember_tyrant_spawn_egg", () ->
                    new DeferredSpawnEggItem(ModEntities.EMBER_TYRANT, 0x1a0a05, 0xff6a00, new Item.Properties()));
}
