package com.serilum.deathbackup.util;

import com.serilum.collective.functions.DateFunctions;
import com.serilum.collective.functions.GearFunctions;
import com.serilum.collective.functions.ItemFunctions;
import com.serilum.collective.functions.ModSlotFunctions;
import com.serilum.collective.functions.PlayerFunctions;
import com.serilum.collective.functions.WorldFunctions;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.io.File;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Util {
	private static final String beforeLoadSuffix = "_beforeload";

	public static String getBackupFolderPath(MinecraftServer server, String playerName) {
		return WorldFunctions.getWorldPath(server) + File.separator + "data" + File.separator + "deathbackup" + File.separator + playerName.toLowerCase();
	}

	public static void writeGearStringToFile(MinecraftServer server, String playerName, String fileName, String gearString) {
		String deathBackupPath = getBackupFolderPath(server, playerName);
		File dir = new File(deathBackupPath);
		dir.mkdirs();

		try {
			PrintWriter writer = new PrintWriter(deathBackupPath + File.separator + fileName + ".txt", StandardCharsets.UTF_8);
			writer.println(gearString);
			writer.close();
		} catch (Exception ignored) { }
	}

	public static String getGearStringFromFile(MinecraftServer server, String playerName, String fileName) {
		String deathBackupPath = getBackupFolderPath(server, playerName);
		File file = new File(deathBackupPath + File.separator + fileName + ".txt");
		if (!file.isFile()) {
			return "";
		}

		try {
			return new String(Files.readAllBytes(Paths.get(file.getPath())), StandardCharsets.UTF_8);
		} catch (IOException ignored) { }

		return "";
	}

	public static void deleteBackup(MinecraftServer server, String playerName, String fileName) {
		File file = new File(getBackupFolderPath(server, playerName) + File.separator + fileName + ".txt");
		file.delete();
	}

	public static List<String> getListOfBackups(MinecraftServer server, String playerName) {
		List<String> backups = new ArrayList<>();

		File[] backupFiles = new File(getBackupFolderPath(server, playerName)).listFiles();
		if (backupFiles == null) {
			return backups;
		}

		for (File backupFile : backupFiles) {
			String fileName = backupFile.getName();
			if (backupFile.isFile() && fileName.endsWith(".txt")) {
				backups.add(fileName.replace(".txt", ""));
			}
		}

		Collections.sort(backups);
		Collections.reverse(backups);
		return backups;
	}

	public static String getPlayerBackupString(Player player) {
		String modSlotGearString = ModSlotFunctions.getModSlotGearStringFromPlayer(player);
		if (player.getInventory().isEmpty() && modSlotGearString.isEmpty()) {
			return "";
		}

		String gearString = PlayerFunctions.getPlayerGearString(player);
		if (modSlotGearString.isEmpty()) {
			return gearString;
		}

		return gearString + "\n" + modSlotGearString;
	}

	public static void setPlayerGearFromBackupString(ServerPlayer player, String backupString) {
		PlayerFunctions.setPlayerGearFromString(player, ModSlotFunctions.getGearStringWithoutModSlots(backupString));
		ModSlotFunctions.setPlayerModSlotGearFromString(player, ModSlotFunctions.getModSlotGearString(backupString));
	}

	public static List<ItemStack> getItemsFromBackupString(Level level, String backupString) {
		List<ItemStack> backupItems = new ArrayList<>();

		for (ItemStack itemStack : GearFunctions.getItemStackListFromGearString(level, ModSlotFunctions.getGearStringWithoutModSlots(backupString))) {
			if (!itemStack.isEmpty()) {
				backupItems.add(itemStack);
			}
		}

		backupItems.addAll(ModSlotFunctions.getModSlotItems(level, ModSlotFunctions.getModSlotGearString(backupString)));
		return backupItems;
	}

	public static void returnItemsNotFromBackup(Player player, Container container, List<ItemStack> backupItems) {
		for (int slot = 0; slot < container.getContainerSize(); slot++) {
			ItemStack itemStack = container.getItem(slot);
			if (itemStack.isEmpty() || backupItems.contains(itemStack)) {
				continue;
			}

			ItemFunctions.giveOrDropItemStack(player, itemStack);
		}
	}

	public static String backupInventoryBeforeLoad(MinecraftServer server, Player player) {
		String backupString = getPlayerBackupString(player);
		if (backupString.isEmpty()) {
			return "";
		}

		String backupName = DateFunctions.getNowInYmdhis() + beforeLoadSuffix;
		writeGearStringToFile(server, player.getName().getString(), backupName, backupString);
		return backupName;
	}

	public static boolean isBackupBeforeLoad(String backupName) {
		return backupName.endsWith(beforeLoadSuffix);
	}

	public static String getReadableBackupDate(String backupName) {
		return DateFunctions.ymdhisToReadable(backupName.replace(beforeLoadSuffix, ""));
	}
}
