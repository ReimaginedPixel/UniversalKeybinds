package com.pixelgameyt.universalkeybinds.mixin;

import com.pixelgameyt.universalkeybinds.UKConfig;
import com.pixelgameyt.universalkeybinds.compat.Vc;
import com.pixelgameyt.universalkeybinds.gui.UKKeybindsScreen;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Swaps the vanilla keybinds screen for the Universal Keybinds screen.
 * On 26.x the current screen lives on Gui, not Minecraft.
 */
@Mixin(Gui.class)
public abstract class MinecraftMixin {

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = true)
    private void ukb$replaceKeybindsScreen(Screen screen, CallbackInfo ci) {
        if (!Vc.isVanillaKeybindsScreen(screen)) {
            return;
        }
        if (!UKConfig.get().replaceVanillaScreen) {
            return;
        }
        ci.cancel();
        Gui self = (Gui) (Object) this;
        self.setScreen(new UKKeybindsScreen(self.screen()));
    }
}
