package com.serilum.deathbackup.mixin;

import com.serilum.deathbackup.events.DeathBackupEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ServerLevel.class, priority = 1001)
public class ServerLevelMixin {
	@Inject(method = "addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", at = @At(value = "HEAD"))
	public void addFreshEntity(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		DeathBackupEvent.onFreshEntity(entity);
	}
}
