package com.amselian.visuals.mixin;

import com.amselian.visuals.Optimizer;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.particle.ParticleEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ParticleManager.class)
public abstract class ParticleManagerMixin {
    // Optimization: часть частиц просто не создаётся (vanilla и так умеет возвращать null из addParticle).
    @Inject(method = "addParticle(Lnet/minecraft/particle/ParticleEffect;DDDDDD)Lnet/minecraft/client/particle/Particle;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$limit(ParticleEffect effect, double x, double y, double z, double vx, double vy, double vz,
                                CallbackInfoReturnable<Particle> cir) {
        if (Optimizer.shouldDrop(effect)) cir.setReturnValue(null);
    }
}
