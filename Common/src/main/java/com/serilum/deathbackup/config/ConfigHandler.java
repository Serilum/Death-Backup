package com.serilum.deathbackup.config;

import com.serilum.collective.config.DuskConfig;
import com.serilum.deathbackup.util.Reference;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

public class ConfigHandler extends DuskConfig {
	public static HashMap<String, List<String>> configMetaData = new HashMap<String, List<String>>();

	@Entry public static boolean sendBackupReminderMessageToThoseWithAccessOnDeath = true;
	@Entry public static String backupReminderMessage = "A backup of your inventory before your death has been created and can be loaded with '/deathbackup load 0'.";
	@Entry public static boolean backupsCanOnlyBeLoadedOnce = false;
	@Entry public static boolean loadingAddsExperience = false;
	@Entry public static boolean loadingBackupsUndoesTheDeathStatistic = false;
	@Entry public static boolean loadingBackupsRemovesDroppedItems = true;

	public static void initConfig() {
		configMetaData.put("sendBackupReminderMessageToThoseWithAccessOnDeath", Arrays.asList(
			"When enabled, sends a message to a player when they die and have cheat-access that a backup has been created and can be loaded."
		));
		configMetaData.put("backupReminderMessage", Arrays.asList(
			"The message sent to players with cheat-access when 'sendBackupReminderMessageToThoseWithAccessOnDeath' is enabled."
		));
		configMetaData.put("backupsCanOnlyBeLoadedOnce", Arrays.asList(
			"Whether a backup is deleted once it has been loaded, so it can't be loaded again."
		));
		configMetaData.put("loadingAddsExperience", Arrays.asList(
			"Whether loading a backup adds its experience to the player's current experience, instead of replacing it."
		));
		configMetaData.put("loadingBackupsUndoesTheDeathStatistic", Arrays.asList(
			"Whether loading a death backup lowers the player's death statistic and death count scoreboards by 1."
		));
		configMetaData.put("loadingBackupsRemovesDroppedItems", Arrays.asList(
			"Whether loading a death backup removes the items and experience orbs that death dropped."
		));

		DuskConfig.init(Reference.NAME, Reference.MOD_ID, ConfigHandler.class);
	}
}