package com.serilum.deathbackup.cmds;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.natamus.collective.functions.CommandConfirmFunctions;
import com.natamus.collective.functions.MessageFunctions;
import com.serilum.deathbackup.config.ConfigHandler;
import com.serilum.deathbackup.util.Reference;
import com.serilum.deathbackup.util.Util;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class CommandDeathBackup {
	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("deathbackup").requires((iCommandSender) -> iCommandSender.permissions().hasPermission(Permissions.COMMANDS_ADMIN))
			.executes((command) -> {
				showUsage(command.getSource());
				return 1;
			})
			.then(Commands.literal("list")
			.executes((command) -> {
				ServerPlayer player = getSourcePlayer(command.getSource());
				if (player == null) {
					return 0;
				}

				return listBackups(command.getSource(), player);
			})
			.then(Commands.argument("player", EntityArgument.player())
			.executes((command) -> {
				return listBackups(command.getSource(), EntityArgument.getPlayer(command, "player"));
			})))
			.then(Commands.literal("load")
			.then(Commands.argument("backup_index", IntegerArgumentType.integer())
			.executes((command) -> {
				ServerPlayer player = getSourcePlayer(command.getSource());
				if (player == null) {
					return 0;
				}

				String backupName = getBackupName(command, player);
				if (backupName == null) {
					return 0;
				}

				return CommandConfirmFunctions.askToConfirm(command, getLoadWarning(command.getSource(), player, backupName), () -> loadBackup(command.getSource(), player, backupName));
			})
			.then(Commands.literal("confirm")
			.executes((command) -> {
				return CommandConfirmFunctions.confirm(command);
			}))
			.then(Commands.argument("player", EntityArgument.player())
			.executes((command) -> {
				ServerPlayer player = EntityArgument.getPlayer(command, "player");
				String backupName = getBackupName(command, player);
				if (backupName == null) {
					return 0;
				}

				return CommandConfirmFunctions.askToConfirm(command, getLoadWarning(command.getSource(), player, backupName), () -> loadBackup(command.getSource(), player, backupName));
			})
			.then(Commands.literal("confirm")
			.executes((command) -> {
				return CommandConfirmFunctions.confirm(command);
			})))))
			.then(Commands.literal("loadxp")
			.then(Commands.argument("backup_index", IntegerArgumentType.integer())
			.executes((command) -> {
				ServerPlayer player = getSourcePlayer(command.getSource());
				if (player == null) {
					return 0;
				}

				return askToLoadExperience(command, player);
			})
			.then(Commands.literal("confirm")
			.executes((command) -> {
				return CommandConfirmFunctions.confirm(command);
			}))
			.then(Commands.argument("player", EntityArgument.player())
			.executes((command) -> {
				return askToLoadExperience(command, EntityArgument.getPlayer(command, "player"));
			})
			.then(Commands.literal("confirm")
			.executes((command) -> {
				return CommandConfirmFunctions.confirm(command);
			})))))
			.then(Commands.literal("view")
			.then(Commands.argument("backup_index", IntegerArgumentType.integer())
			.executes((command) -> {
				ServerPlayer player = getSourcePlayer(command.getSource());
				if (player == null) {
					return 0;
				}

				return viewBackup(command, player, player);
			})
			.then(Commands.argument("player", EntityArgument.player())
			.executes((command) -> {
				ServerPlayer viewer = getSourcePlayer(command.getSource());
				if (viewer == null) {
					return 0;
				}

				return viewBackup(command, viewer, EntityArgument.getPlayer(command, "player"));
			}))))
		);
	}

	private static void showUsage(CommandSourceStack source) {
		MessageFunctions.sendCommandUsageHeader(source, Reference.NAME);
		MessageFunctions.sendCommandUsageLine(source, "deathbackup list [player]", "collective.deathbackup.message.usagelist");
		MessageFunctions.sendCommandUsageLine(source, "deathbackup load <index> [player]", "collective.deathbackup.message.usageload");
		MessageFunctions.sendCommandUsageLine(source, "deathbackup loadxp <index> [player]", "collective.deathbackup.message.usageloadxp");
		MessageFunctions.sendCommandUsageLine(source, "deathbackup view <index> [player]", "collective.deathbackup.message.usageview");
	}

	private static ServerPlayer getSourcePlayer(CommandSourceStack source) {
		ServerPlayer player = source.getPlayer();
		if (player == null) {
			MessageFunctions.sendTranslatableMessage(source, "collective.shared.message.playeronly", ChatFormatting.RED);
		}

		return player;
	}

	private static boolean isSourcePlayer(CommandSourceStack source, ServerPlayer player) {
		return source.getEntity() == player;
	}

	private static int listBackups(CommandSourceStack source, ServerPlayer player) {
		String playerName = player.getName().getString();
		List<String> backups = Util.getListOfBackups(source.getServer(), playerName);
		if (backups.isEmpty()) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.nobackups", ChatFormatting.YELLOW, playerName);
			return 0;
		}

		if (isSourcePlayer(source, player)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.lastdeathbackups", true, ChatFormatting.DARK_GREEN);
		}
		else {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.lastdeathbackupsof", true, ChatFormatting.DARK_GREEN, playerName);
		}

		int shownBackups = Math.min(backups.size(), 10);
		for (int index = 0; index < shownBackups; index++) {
			sendBackupLine(source, index, backups.get(index));
		}

		if (isSourcePlayer(source, player)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.loadbackupdeathbackup", ChatFormatting.YELLOW);
		}
		else {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.loadbackupdeathbackupof", ChatFormatting.YELLOW, playerName);
		}

		return 1;
	}

	private static void sendBackupLine(CommandSourceStack source, int index, String backupName) {
		String backupLine = " " + index + ": " + Util.getReadableBackupDate(backupName);
		if (Util.isBackupBeforeLoad(backupName)) {
			MessageFunctions.sendTranslatableMessage(source, backupLine + " ", "collective.deathbackup.message.beforeloadlabel", ChatFormatting.DARK_GREEN);
			return;
		}

		MessageFunctions.sendMessage(source, backupLine, ChatFormatting.DARK_GREEN);
	}

	private static String getBackupName(CommandContext<CommandSourceStack> command, ServerPlayer player) {
		CommandSourceStack source = command.getSource();
		List<String> backups = Util.getListOfBackups(source.getServer(), player.getName().getString());

		int backupIndex = IntegerArgumentType.getInteger(command, "backup_index");
		if (backupIndex < 0 || backupIndex >= backups.size()) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.indexinvalid", ChatFormatting.RED, backupIndex);
			return null;
		}

		return backups.get(backupIndex);
	}

	private static MutableComponent getLoadWarning(CommandSourceStack source, ServerPlayer player, String backupName) {
		return MessageFunctions.getTranslatableMessageComponent(source, "collective.deathbackup.message.loadwarning", Util.getReadableBackupDate(backupName), player.getName().getString()).withStyle(ChatFormatting.YELLOW);
	}

	private static String getLoadCommand(CommandSourceStack source, ServerPlayer player, int backupIndex) {
		String loadCommand = "/deathbackup load " + backupIndex;
		if (isSourcePlayer(source, player)) {
			return loadCommand;
		}

		return loadCommand + " " + player.getName().getString();
	}

	private static int viewBackup(CommandContext<CommandSourceStack> command, ServerPlayer viewer, ServerPlayer player) {
		String backupName = getBackupName(command, player);
		if (backupName == null) {
			return 0;
		}

		String backupString = Util.getGearStringFromFile(command.getSource().getServer(), player.getName().getString(), backupName);
		List<ItemStack> backupItems = Util.getItemsFromBackupString(viewer.level(), backupString);

		SimpleContainer backupContainer = new SimpleContainer(54);
		for (int slot = 0; slot < backupItems.size() && slot < backupContainer.getContainerSize(); slot++) {
			backupContainer.setItem(slot, backupItems.get(slot));
		}

		Component title = MessageFunctions.getTranslatableMessageComponent(viewer, "collective.deathbackup.gui.viewtitle", player.getName().getString(), Util.getReadableBackupDate(backupName));
		viewer.openMenu(new SimpleMenuProvider((containerId, inventory, menuPlayer) -> new ChestMenu(MenuType.GENERIC_9x6, containerId, inventory, backupContainer, 6) {
			@Override
			public void removed(Player removedPlayer) {
				super.removed(removedPlayer);
				Util.returnItemsNotFromBackup(removedPlayer, backupContainer, backupItems);
			}
		}, title));
		return 1;
	}

	private static void loadBackup(CommandSourceStack source, ServerPlayer player, String backupName) {
		MinecraftServer server = source.getServer();
		String playerName = player.getName().getString();

		String gearString = Util.getGearStringFromFile(server, playerName, backupName);
		if (gearString.equals("")) {
			MessageFunctions.sendTranslatableMessage(source, "[Error] ", "collective.deathbackup.message.unablereadbackup", ChatFormatting.RED);
			return;
		}

		String beforeLoadBackupName = Util.backupInventoryBeforeLoad(server, player);
		Util.setPlayerGearFromBackupString(player, gearString);
		Util.loadExperienceFromBackupString(player, gearString, Util.shouldAddExperience(backupName));
		if (!Util.isBackupBeforeLoad(backupName)) {
			Util.undoDeath(server, player, backupName, gearString);
		}

		if (ConfigHandler.backupsCanOnlyBeLoadedOnce) {
			Util.deleteBackup(server, playerName, backupName);
		}

		String readableDate = Util.getReadableBackupDate(backupName);
		if (isSourcePlayer(source, player)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.successfullyloadeddeath", ChatFormatting.DARK_GREEN, readableDate);
		}
		else {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.successfullyloadeddeathof", ChatFormatting.DARK_GREEN, readableDate, playerName);
			MessageFunctions.sendTranslatableMessage(player, "collective.deathbackup.message.backuploadedforyou", ChatFormatting.DARK_GREEN, readableDate);
		}

		if (!beforeLoadBackupName.isEmpty()) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.undoload", ChatFormatting.GRAY, getLoadCommand(source, player, 0));
		}
	}

	private static int askToLoadExperience(CommandContext<CommandSourceStack> command, ServerPlayer player) {
		CommandSourceStack source = command.getSource();
		String backupName = getBackupName(command, player);
		if (backupName == null) {
			return 0;
		}

		String backupString = Util.getGearStringFromFile(source.getServer(), player.getName().getString(), backupName);
		if (!Util.hasBackupExperience(backupString)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.noexperience", ChatFormatting.RED, Util.getReadableBackupDate(backupName));
			return 0;
		}

		MutableComponent loadExperienceWarning = MessageFunctions.getTranslatableMessageComponent(source, "collective.deathbackup.message.loadexperiencewarning", Util.getReadableBackupDate(backupName), player.getName().getString()).withStyle(ChatFormatting.YELLOW);
		return CommandConfirmFunctions.askToConfirm(command, loadExperienceWarning, () -> loadExperience(source, player, backupName, backupString));
	}

	private static void loadExperience(CommandSourceStack source, ServerPlayer player, String backupName, String backupString) {
		MinecraftServer server = source.getServer();
		String beforeLoadBackupName = Util.backupInventoryBeforeLoad(server, player);
		Util.loadExperienceFromBackupString(player, backupString, Util.shouldAddExperience(backupName));

		String readableDate = Util.getReadableBackupDate(backupName);
		if (isSourcePlayer(source, player)) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.successfullyloadedexperience", ChatFormatting.DARK_GREEN, readableDate);
		}
		else {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.successfullyloadedexperienceof", ChatFormatting.DARK_GREEN, readableDate, player.getName().getString());
			MessageFunctions.sendTranslatableMessage(player, "collective.deathbackup.message.experienceloadedforyou", ChatFormatting.DARK_GREEN, readableDate);
		}

		if (!beforeLoadBackupName.isEmpty()) {
			MessageFunctions.sendTranslatableMessage(source, "collective.deathbackup.message.undoload", ChatFormatting.GRAY, getLoadCommand(source, player, 0));
		}
	}
}
