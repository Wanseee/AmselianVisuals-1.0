package com.amselian.visuals.mixin;

import com.amselian.visuals.AmselianConfig;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    // Fullbright: для клиентского игрока рендер считает, что действует ночное зрение (эффект на сервере не накладывается).
    @Inject(method = "hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void amselian$fullbright(RegistryEntry<StatusEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (AmselianConfig.fullbright && effect == StatusEffects.NIGHT_VISION && (Object) this == MinecraftClient.getInstance().player) {
            cir.setReturnValue(true);
        }
    }
}
