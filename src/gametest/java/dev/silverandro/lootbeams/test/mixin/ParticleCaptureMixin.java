package dev.silverandro.lootbeams.test.mixin;

import dev.silverandro.lootbeams.test.LootbeamsClientTest;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class)
public class ParticleCaptureMixin {
    @Inject(method = "addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZZDDDDDD)V", at = @At("HEAD"))
    private void capture(ParticleOptions particle, boolean force, boolean alwaysShow,
                         double x, double y, double z, double dx, double dy, double dz, CallbackInfo ci) {
        LootbeamsClientTest.capture(particle, x, y, z);
    }
}
