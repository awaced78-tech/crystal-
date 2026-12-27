package dev.crystalopt.mixin;

import dev.crystalopt.Optimizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Shadow private int rightClickDelay;
    @Shadow public LocalPlayer player;

    @Inject(method = "tick", at = @At("HEAD"))
    private void crystalopt$tick(CallbackInfo ci) {
        Optimizer.tick();
    }

    // Hapus jeda 4 tick klik kanan, hanya saat memegang End Crystal.
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void crystalopt$noDelay(CallbackInfo ci) {
        if (player != null && (player.getMainHandItem().is(Items.END_CRYSTAL)
                || player.getOffhandItem().is(Items.END_CRYSTAL))) {
            rightClickDelay = 0;
        }
    }
}
