package com.mcaromanticinteraction.mixin;

import com.mcaromanticinteraction.InteractionTest;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void mcaRomantic$prependPartnerInitial(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        Component original = cir.getReturnValue();
        if (original != null) {
            cir.setReturnValue(InteractionTest.applyPartnerPrefix(self, original));
        }
    }
}
