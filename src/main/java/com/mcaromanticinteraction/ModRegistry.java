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
import com.mcaromanticinteraction.item.LetterItem;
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

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LETTER_TEXT =
            DATA_COMPONENTS.registerComponentType("letter_text", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> LETTER_SIGNED =
            DATA_COMPONENTS.registerComponentType("letter_signed", builder -> builder
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LETTER_TITLE =
            DATA_COMPONENTS.registerComponentType("letter_title", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> LETTER_AUTHOR =
            DATA_COMPONENTS.registerComponentType("letter_author", builder -> builder
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8));

    public static final DeferredItem<Item> UNWRAPPED_GIFT =
            ITEMS.register("unwrapped_gift", () -> new Item(new Item.Properties()));

    public static final DeferredItem<GiftItem> GIFT =
            ITEMS.register("gift", () -> new GiftItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<LetterItem> LETTER =
            ITEMS.register("letter", () -> new LetterItem(new Item.Properties().stacksTo(1)));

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
                        output.accept(LETTER.get());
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
