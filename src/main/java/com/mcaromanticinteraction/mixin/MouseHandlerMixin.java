package com.mcaromanticinteraction.mixin;

import com.mcaromanticinteraction.client.ProposalAnimationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Inject(method = "turnPlayer()V", at = @At("TAIL"))
    private void mcaromanticinteraction$clampCameraDuringProposal(CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ProposalAnimationManager.clampLocalPlayerLook(Minecraft.getInstance().player);
        }
    }

    @Inject(method = "onScroll(JDD)V", at = @At("HEAD"), cancellable = true)
    private void mcaromanticinteraction$blockHotbarScroll(long windowPointer, double xOffset, double yOffset, CallbackInfo ci) {
        if (ProposalAnimationManager.isLocalPlayerProposing()) {
            ci.cancel();
        }
    }
}
