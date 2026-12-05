package com.mcaromanticinteraction.mixin;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void mcaRomantic$prependPartnerInitialTab(CallbackInfoReturnable<Component> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        Component base = cir.getReturnValue() != null ? cir.getReturnValue() : self.getName();
        cir.setReturnValue(InteractionTest.applyPartnerPrefix(self, base));
    }
}
