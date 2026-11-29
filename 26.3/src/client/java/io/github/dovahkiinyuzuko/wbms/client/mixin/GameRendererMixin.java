package io.github.dovahkiinyuzuko.wbms.client.mixin;

import io.github.dovahkiinyuzuko.wbms.client.render.GuideRenderHooks;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "close", at = @At("RETURN"))
    private void wbms$onGameRendererClose(CallbackInfo ci) {
        GuideRenderHooks.onClose();
    }
}