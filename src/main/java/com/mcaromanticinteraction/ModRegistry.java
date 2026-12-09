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
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModRegistry {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(InteractionTest.MODID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, InteractionTest.MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, InteractionTest.MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, InteractionTest.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> GIFT_SEALED =
            DATA_COMPONENTS.registerComponentType("gift_sealed", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> GIFT_SENDER =
            DATA_COMPONENTS.registerComponentType("gift_sender", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredItem<Item> UNWRAPPED_GIFT =
            ITEMS.register("unwrapped_gift", () -> new Item(new Item.Properties()));

    public static final DeferredItem<GiftItem> GIFT =
            ITEMS.register("gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> GREEN_GIFT =
            ITEMS.register("green_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> WHITE_GIFT =
            ITEMS.register("white_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> LIGHT_GRAY_GIFT =
            ITEMS.register("light_gray_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> GRAY_GIFT =
            ITEMS.register("gray_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> BLACK_GIFT =
            ITEMS.register("black_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> BROWN_GIFT =
            ITEMS.register("brown_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> ORANGE_GIFT =
            ITEMS.register("orange_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> YELLOW_GIFT =
            ITEMS.register("yellow_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> LIME_GIFT =
            ITEMS.register("lime_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> CYAN_GIFT =
            ITEMS.register("cyan_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> LIGHT_BLUE_GIFT =
            ITEMS.register("light_blue_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> BLUE_GIFT =
            ITEMS.register("blue_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> PURPLE_GIFT =
            ITEMS.register("purple_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> MAGENTA_GIFT =
            ITEMS.register("magenta_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<GiftItem> PINK_GIFT =
            ITEMS.register("pink_gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<MenuType<?>, MenuType<GiftMenu>> GIFT_MENU =
            MENUS.register("gift_menu", () -> IMenuTypeExtension.create(GiftMenu::fromNetwork));

    public static final DeferredHolder<MenuType<?>, MenuType<GiveGiftMenu>> GIVE_GIFT_MENU =
            MENUS.register("give_gift_menu", () -> IMenuTypeExtension.create(GiveGiftMenu::fromNetwork));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> GIFT_TAB =
            CREATIVE_MODE_TABS.register("gift_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.mcaromanticinteraction.gift_tab"))
                    .icon(() -> ModList.get().isLoaded("mca")
                            ? McaCompat.createWeddingRingIcon()
                            : new ItemStack(GIFT.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(UNWRAPPED_GIFT.get());
                        output.accept(GIFT.get());
                        output.accept(GREEN_GIFT.get());
                        output.accept(WHITE_GIFT.get());
                        output.accept(LIGHT_GRAY_GIFT.get());
                        output.accept(GRAY_GIFT.get());
                        output.accept(BLACK_GIFT.get());
                        output.accept(BROWN_GIFT.get());
                        output.accept(ORANGE_GIFT.get());
                        output.accept(YELLOW_GIFT.get());
                        output.accept(LIME_GIFT.get());
                        output.accept(CYAN_GIFT.get());
                        output.accept(LIGHT_BLUE_GIFT.get());
                        output.accept(BLUE_GIFT.get());
                        output.accept(PURPLE_GIFT.get());
                        output.accept(MAGENTA_GIFT.get());
                        output.accept(PINK_GIFT.get());
                    })
                    .build());

    private ModRegistry() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        MENUS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}
