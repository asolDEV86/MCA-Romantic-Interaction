/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction;

import com.mcaromanticinteraction.compat.McaCompat;
import com.mcaromanticinteraction.item.GiftItem;
import com.mcaromanticinteraction.menu.GiftMenu;
import com.mcaromanticinteraction.menu.GiveGiftMenu;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ModRegistry {
    public static final Item UNWRAPPED_GIFT = Registry.register(
            BuiltInRegistries.ITEM,
            new ResourceLocation(InteractionTest.MODID, "unwrapped_gift"),
            new Item(new Item.Properties())
    );

    public static final GiftItem GIFT = Registry.register(
            BuiltInRegistries.ITEM,
            new ResourceLocation(InteractionTest.MODID, "gift"),
            new GiftItem(new Item.Properties().stacksTo(1))
    );

    public static final MenuType<GiftMenu> GIFT_MENU = Registry.register(
            BuiltInRegistries.MENU,
            new ResourceLocation(InteractionTest.MODID, "gift_menu"),
            new ExtendedScreenHandlerType<>(GiftMenu::fromNetwork)
    );

    public static final MenuType<GiveGiftMenu> GIVE_GIFT_MENU = Registry.register(
            BuiltInRegistries.MENU,
            new ResourceLocation(InteractionTest.MODID, "give_gift_menu"),
            new ExtendedScreenHandlerType<>(GiveGiftMenu::fromNetwork)
    );

    public static final CreativeModeTab GIFT_TAB = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            new ResourceLocation(InteractionTest.MODID, "gift_tab"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.mcaromanticinteraction.gift_tab"))
                    .icon(() -> FabricLoader.getInstance().isModLoaded("mca")
                            ? McaCompat.createWeddingRingIcon()
                            : new ItemStack(GIFT))
                    .displayItems((parameters, output) -> {
                        output.accept(UNWRAPPED_GIFT);
                        output.accept(GIFT);
                    })
                    .build()
    );

    private ModRegistry() {
    }

    public static void register() {
        // Static initializers perform registration during mod init.
    }
}
