/*
 * MCA Romantic Interaction
 * Copyright (C) 2026 asoldev
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.mcaromanticinteraction.compat;

import com.mcaromanticinteraction.InteractionTest;
import com.mcaromanticinteraction.client.CoupleSleepClientManager;
import com.mcaromanticinteraction.client.ProposalAnimationManager;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.function.Function;
import net.neoforged.fml.ModList;

/**
 * Optional integration with Entity Model Features (EMF) so custom player CEM models (e.g. Fresh Animations)
 * temporarily yield to the vanilla PlayerModel while the kneeling marriage proposal animation plays.
 */
public final class EmfCompat {
    private EmfCompat() {
    }

    public static void register() {
        if (!ModList.get().isLoaded("entity_model_features")) {
            return;
        }
        try {
            Class<?> apiClass = Class.forName("traben.entity_model_features.EMFAnimationApi");
            Class<?> etfEntityClass = Class.forName("traben.entity_texture_features.utils.ETFEntity");
            Method getUuidMethod = etfEntityClass.getMethod("etf$getUuid");
            Method registerVanillaCondition = apiClass.getMethod("registerVanillaModelCondition", Function.class);

            Function<Object, Boolean> condition = emfEntity -> {
                if (emfEntity == null) {
                    return false;
                }
                try {
                    Object uuid = getUuidMethod.invoke(emfEntity);
                    return uuid instanceof UUID playerUuid
                            && (ProposalAnimationManager.isAnimating(playerUuid)
                                    || CoupleSleepClientManager.isCoupleSleeping(playerUuid));
                } catch (Throwable ignored) {
                    return false;
                }
            };

            registerVanillaCondition.invoke(null, condition);
            InteractionTest.LOGGER.info("Registered EMF vanilla-model condition for proposal animation.");
        } catch (Throwable t) {
            InteractionTest.LOGGER.warn("Could not register EMF animation compatibility hook: {}", t.toString());
        }
    }
}
