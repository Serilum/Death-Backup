package com.serilum.deathbackup.events;

import com.serilum.collective.functions.DateFunctions;
import com.serilum.collective.functions.MessageFunctions;
import com.serilum.deathbackup.config.ConfigHandler;
import com.serilum.deathbackup.data.Variables;
import com.serilum.deathbackup.util.Util;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public class DeathBackupEvent {

	public static void onPlayerDeath(ServerLevel serverLevel, ServerPlayer player) {
		Variables.deathDropTags.remove(player.getUUID());

		String backupString = Util.getPlayerBackupString(player);
		if (backupString.isEmpty()) {
			return;
		}

		String playerName = player.getName().getString();
		String backupName = DateFunctions.getNowInYmdhis();
		Util.writeGearStringToFile(serverLevel.getServer(), playerName, backupName, Util.addDeathPosition(backupString, player));
		Variables.deathDropTags.put(player.getUUID(), Util.getDeathDropTag(playerName, backupName));

		if (ConfigHandler.sendBackupReminderMessageToThoseWithAccessOnDeath) {
			if (player.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) {
				MessageFunctions.sendMessage(player, ConfigHandler.backupReminderMessage, ChatFormatting.DARK_GRAY);
			}
		}
	}

	public static void onDeathLootStart(LivingEntity livingEntity) {
		if (!(livingEntity instanceof ServerPlayer player)) {
			return;
		}

		String deathDropTag = Variables.deathDropTags.remove(player.getUUID());
		if (deathDropTag == null) {
			return;
		}

		Variables.activeDeathDropTag = deathDropTag;
	}

	public static void onDeathLootEnd() {
		Variables.activeDeathDropTag = "";
	}

	public static void onFreshEntity(Entity entity) {
		if (Variables.activeDeathDropTag.isEmpty()) {
			return;
		}

		if (!Util.isDeathDrop(entity)) {
			return;
		}

		entity.addTag(Variables.activeDeathDropTag);
	}
}
