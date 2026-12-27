package dev.crystalopt.mixin;

import dev.crystalopt.Optimizer;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public class GameModeMixin {
    // TAIL: paket serangan sudah terkirim ke server.
    @Inject(method = "attack", at = @At("TAIL"))
    private void crystalopt$attack(Player player, Entity target, CallbackInfo ci) {
        Optimizer.onAttack(target);
    }
}
