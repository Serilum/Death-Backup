package com.serilum.deathbackup.util;

import com.natamus.collective.functions.DateFunctions;
import com.natamus.collective.functions.ExperienceFunctions;
import com.natamus.collective.functions.GearFunctions;
import com.natamus.collective.functions.ItemFunctions;
import com.natamus.collective.functions.ModSlotFunctions;
import com.natamus.collective.functions.PlayerFunctions;
import com.natamus.collective.functions.TaskFunctions;
import com.natamus.collective.functions.WorldFunctions;
import com.serilum.deathbackup.config.ConfigHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stat;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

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
	private static final String backupDataPrefix = Reference.MOD_ID + ":";
	private static final String experienceKey = "experience";
	private static final String deathPositionKey = "deathposition";
	private static final String deathUndoneKey = "deathundone";
	private static final long maxMillisToLoadDeathChunks = 10000;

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
		int experience = ExperienceFunctions.getPlayerXP(player);
		if (player.getInventory().isEmpty() && modSlotGearString.isEmpty() && experience <= 0) {
			return "";
		}

		String backupString = PlayerFunctions.getPlayerGearString(player);
		if (!modSlotGearString.isEmpty()) {
			backupString = backupString + "\n" + modSlotGearString;
		}

		return addBackupData(backupString, experienceKey, String.valueOf(experience));
	}

	public static String addBackupData(String backupString, String key, String value) {
		return backupString.stripTrailing() + "\n" + backupDataPrefix + key + "=" + value;
	}

	public static String getBackupData(String backupString, String key) {
		String keyPrefix = backupDataPrefix + key + "=";

		for (String line : backupString.split("\\R")) {
			if (line.startsWith(keyPrefix)) {
				return line.substring(keyPrefix.length()).strip();
			}
		}

		return "";
	}

	public static String getGearStringWithoutBackupData(String backupString) {
		StringBuilder gearString = new StringBuilder();

		for (String line : backupString.split("\\R")) {
			if (line.startsWith(backupDataPrefix)) {
				continue;
			}

			if (!gearString.isEmpty()) {
				gearString.append("\n");
			}
			gearString.append(line);
		}

		return gearString.toString();
	}

	public static void setPlayerGearFromBackupString(ServerPlayer player, String backupString) {
		String gearString = getGearStringWithoutBackupData(backupString);
		PlayerFunctions.setPlayerGearFromString(player, ModSlotFunctions.getGearStringWithoutModSlots(gearString));
		ModSlotFunctions.setPlayerModSlotGearFromString(player, ModSlotFunctions.getModSlotGearString(gearString));
	}

	public static List<ItemStack> getItemsFromBackupString(Level level, String backupString) {
		String gearString = getGearStringWithoutBackupData(backupString);
		List<ItemStack> backupItems = new ArrayList<>();

		for (ItemStack itemStack : GearFunctions.getItemStackListFromGearString(level, ModSlotFunctions.getGearStringWithoutModSlots(gearString))) {
			if (!itemStack.isEmpty()) {
				backupItems.add(itemStack);
			}
		}

		backupItems.addAll(ModSlotFunctions.getModSlotItems(level, ModSlotFunctions.getModSlotGearString(gearString)));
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

	public static int getBackupExperience(String backupString) {
		try {
			return Integer.parseInt(getBackupData(backupString, experienceKey));
		} catch (NumberFormatException ignored) { }

		return -1;
	}

	public static boolean hasBackupExperience(String backupString) {
		return getBackupExperience(backupString) >= 0;
	}

	public static boolean shouldAddExperience(String backupName) {
		return ConfigHandler.loadingAddsExperience && !isBackupBeforeLoad(backupName);
	}

	public static void loadExperienceFromBackupString(ServerPlayer player, String backupString, boolean addExperience) {
		int backupExperience = getBackupExperience(backupString);
		if (backupExperience < 0) {
			return;
		}

		if (!addExperience) {
			player.setExperienceLevels(0);
			player.setExperiencePoints(0);
		}

		player.giveExperiencePoints(backupExperience);
	}

	public static void undoDeath(MinecraftServer server, ServerPlayer player, String backupName, String backupString) {
		if (ConfigHandler.loadingBackupsRemovesDroppedItems) {
			removeDeathDrops(server, player.getName().getString(), backupName, backupString);
		}

		if (ConfigHandler.loadingBackupsUndoesTheDeathStatistic && !isDeathUndone(backupString)) {
			undoDeathStatistic(server, player, backupName, backupString);
		}
	}

	public static boolean isDeathUndone(String backupString) {
		return getBackupData(backupString, deathUndoneKey).equals("true");
	}

	public static void undoDeathStatistic(MinecraftServer server, ServerPlayer player, String backupName, String backupString) {
		Stat<Identifier> deathStat = Stats.CUSTOM.get(Stats.DEATHS);
		if (player.getStats().getValue(deathStat) > 0) {
			player.awardStat(deathStat, -1);
		}

		player.level().getScoreboard().forAllObjectives(ObjectiveCriteria.DEATH_COUNT, player, score -> {
			if (score.get() > 0) {
				score.add(-1);
			}
		});

		writeGearStringToFile(server, player.getName().getString(), backupName, addBackupData(backupString, deathUndoneKey, "true"));
	}

	public static String addDeathPosition(String backupString, ServerPlayer player) {
		BlockPos deathPos = player.blockPosition();
		String deathPosition = player.level().dimension().identifier() + " " + deathPos.getX() + " " + deathPos.getY() + " " + deathPos.getZ();
		return addBackupData(backupString, deathPositionKey, deathPosition);
	}

	public static String getDeathDropTag(String playerName, String backupName) {
		return Reference.MOD_ID + ".drop." + playerName.toLowerCase() + "." + backupName;
	}

	public static boolean isDeathDrop(Entity entity) {
		return entity instanceof ItemEntity || entity instanceof ExperienceOrb;
	}

	public static ServerLevel getDeathLevel(MinecraftServer server, String backupString) {
		String deathDimension = getBackupData(backupString, deathPositionKey).split(" ")[0];

		for (ServerLevel serverLevel : server.getAllLevels()) {
			if (serverLevel.dimension().identifier().toString().equals(deathDimension)) {
				return serverLevel;
			}
		}

		return null;
	}

	public static ChunkPos getDeathChunk(String backupString) {
		String[] deathPosition = getBackupData(backupString, deathPositionKey).split(" ");
		int chunkX = SectionPos.blockToSectionCoord(Integer.parseInt(deathPosition[1]));
		int chunkZ = SectionPos.blockToSectionCoord(Integer.parseInt(deathPosition[3]));
		return new ChunkPos(chunkX, chunkZ);
	}

	public static void removeDeathDrops(MinecraftServer server, String playerName, String backupName, String backupString) {
		String deathDropTag = getDeathDropTag(playerName, backupName);
		ServerLevel deathLevel = getDeathLevel(server, backupString);
		if (deathLevel == null) {
			discardDeathDrops(server, deathDropTag);
			return;
		}

		List<ChunkPos> forcedChunks = forceUnloadedChunksAround(deathLevel, getDeathChunk(backupString));
		discardDeathDropsOnceLoaded(deathLevel, forcedChunks, deathDropTag, System.currentTimeMillis() + maxMillisToLoadDeathChunks);
	}

	public static List<ChunkPos> forceUnloadedChunksAround(ServerLevel serverLevel, ChunkPos centerChunk) {
		List<ChunkPos> forcedChunks = new ArrayList<>();

		for (int chunkX = centerChunk.x() - 1; chunkX <= centerChunk.x() + 1; chunkX++) {
			for (int chunkZ = centerChunk.z() - 1; chunkZ <= centerChunk.z() + 1; chunkZ++) {
				if (serverLevel.areEntitiesLoaded(ChunkPos.pack(chunkX, chunkZ))) {
					continue;
				}

				if (serverLevel.setChunkForced(chunkX, chunkZ, true)) {
					forcedChunks.add(new ChunkPos(chunkX, chunkZ));
				}
			}
		}

		return forcedChunks;
	}

	public static boolean areEntitiesLoaded(ServerLevel serverLevel, List<ChunkPos> chunks) {
		for (ChunkPos chunkPos : chunks) {
			if (!serverLevel.areEntitiesLoaded(chunkPos.pack())) {
				return false;
			}
		}

		return true;
	}

	public static void discardDeathDropsOnceLoaded(ServerLevel deathLevel, List<ChunkPos> forcedChunks, String deathDropTag, long giveUpTime) {
		MinecraftServer server = deathLevel.getServer();
		if (!areEntitiesLoaded(deathLevel, forcedChunks) && System.currentTimeMillis() < giveUpTime) {
			TaskFunctions.enqueueCollectiveServerTask(server, () -> discardDeathDropsOnceLoaded(deathLevel, forcedChunks, deathDropTag, giveUpTime), 1);
			return;
		}

		discardDeathDrops(server, deathDropTag);

		for (ChunkPos chunkPos : forcedChunks) {
			deathLevel.setChunkForced(chunkPos.x(), chunkPos.z(), false);
		}
	}

	public static void discardDeathDrops(MinecraftServer server, String deathDropTag) {
		List<Entity> deathDrops = new ArrayList<>();

		for (ServerLevel serverLevel : server.getAllLevels()) {
			for (Entity entity : serverLevel.getAllEntities()) {
				if (entity.entityTags().contains(deathDropTag)) {
					deathDrops.add(entity);
				}
			}
		}

		for (Entity deathDrop : deathDrops) {
			deathDrop.discard();
		}
	}
}
