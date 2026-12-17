package com.serilum.deathbackup.mixin;

import com.serilum.deathbackup.events.DeathBackupEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = LivingEntity.class, priority = 1001)
public class LivingEntityMixin {
	@Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "HEAD"))
	public void dropAllDeathLoot_head(ServerLevel serverLevel, DamageSource damageSource, CallbackInfo ci) {
		DeathBackupEvent.onDeathLootStart((LivingEntity)(Object)this);
	}

	@Inject(method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V", at = @At(value = "RETURN"))
	public void dropAllDeathLoot_return(ServerLevel serverLevel, DamageSource damageSource, CallbackInfo ci) {
		DeathBackupEvent.onDeathLootEnd();
	}
}
