package com.serilum.deathbackup.events;

import com.serilum.collective.functions.DateFunctions;
import com.serilum.collective.functions.MessageFunctions;
import com.serilum.deathbackup.config.ConfigHandler;
import com.serilum.deathbackup.util.Util;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

public class DeathBackupEvent {

	public static void onPlayerDeath(ServerLevel serverLevel, ServerPlayer player) {
		String backupString = Util.getPlayerBackupString(player);
		if (backupString.isEmpty()) {
			return;
		}

		Util.writeGearStringToFile(serverLevel.getServer(), player.getName().getString(), DateFunctions.getNowInYmdhis(), backupString);

		if (ConfigHandler.sendBackupReminderMessageToThoseWithAccessOnDeath) {
			if (player.permissions().hasPermission(Permissions.COMMANDS_ADMIN)) {
				MessageFunctions.sendMessage(player, ConfigHandler.backupReminderMessage, ChatFormatting.DARK_GRAY);
			}
		}
	}
}
