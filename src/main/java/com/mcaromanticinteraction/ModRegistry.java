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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, InteractionTest.MODID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, InteractionTest.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InteractionTest.MODID);

    public static final RegistryObject<Item> UNWRAPPED_GIFT_REG = ITEMS.register(
            "unwrapped_gift",
            () -> new Item(new Item.Properties())
    );

    public static final RegistryObject<GiftItem> GIFT_REG = ITEMS.register(
            "gift",
            () -> new GiftItem(new Item.Properties().stacksTo(1))
    );

    public static final RegistryObject<MenuType<GiftMenu>> GIFT_MENU_REG = MENU_TYPES.register(
            "gift_menu",
            () -> IForgeMenuType.create(GiftMenu::fromNetwork)
    );

    public static final RegistryObject<MenuType<GiveGiftMenu>> GIVE_GIFT_MENU_REG = MENU_TYPES.register(
            "give_gift_menu",
            () -> IForgeMenuType.create(GiveGiftMenu::fromNetwork)
    );

    public static final RegistryObject<CreativeModeTab> GIFT_TAB_REG = CREATIVE_MODE_TABS.register(
            "gift_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mcaromanticinteraction.gift_tab"))
                    .icon(() -> ModList.get().isLoaded("mca")
                            ? McaCompat.createWeddingRingIcon()
                            : new ItemStack(GIFT_REG.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(UNWRAPPED_GIFT_REG.get());
                        output.accept(GIFT_REG.get());
                    })
                    .build()
    );

    public static Item UNWRAPPED_GIFT;
    public static GiftItem GIFT;
    public static MenuType<GiftMenu> GIFT_MENU;
    public static MenuType<GiveGiftMenu> GIVE_GIFT_MENU;

    private ModRegistry() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
    }

    public static void bindFields() {
        UNWRAPPED_GIFT = UNWRAPPED_GIFT_REG.get();
        GIFT = GIFT_REG.get();
        GIFT_MENU = GIFT_MENU_REG.get();
        GIVE_GIFT_MENU = GIVE_GIFT_MENU_REG.get();
    }
}
