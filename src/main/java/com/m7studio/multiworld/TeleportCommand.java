package com.m7studio.multiworld;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class TeleportCommand {
    
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("multiworld")
            .then(Commands.literal("tp")
                .then(Commands.argument("world", StringArgumentType.string())
                    .executes(context -> teleportSelf(context, StringArgumentType.getString(context, "world")))
                    .then(Commands.argument("target", EntityArgument.players())
                        .executes(context -> teleportOthers(context, StringArgumentType.getString(context, "world"), EntityArgument.getPlayers(context, "target"))))))
            .then(Commands.literal("list")
                .executes(context -> listWorlds(context)))
            .then(Commands.literal("setdefault")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("world", StringArgumentType.string())
                    .executes(context -> setDefaultWorld(context, StringArgumentType.getString(context, "world")))))
            .then(Commands.literal("add")
                .requires(source -> source.hasPermission(3))
                .then(Commands.argument("world", StringArgumentType.string())
                    .then(Commands.argument("displayName", StringArgumentType.string())
                        .then(Commands.argument("type", StringArgumentType.string())
                            .executes(context -> addWorld(context, StringArgumentType.getString(context, "world"), 
                                StringArgumentType.getString(context, "displayName"), 
                                StringArgumentType.getString(context, "type")))))))
            .then(Commands.literal("remove")
                .requires(source -> source.hasPermission(3))
                .then(Commands.argument("world", StringArgumentType.string())
                    .executes(context -> removeWorld(context, StringArgumentType.getString(context, "world")))))
            .then(Commands.literal("permission")
                .requires(source -> source.hasPermission(3))
                .then(Commands.argument("world", StringArgumentType.string())
                    .then(Commands.literal("oponly")
                        .executes(context -> setOpOnly(context, StringArgumentType.getString(context, "world"), true))
                        .then(Commands.literal("false")
                            .executes(context -> setOpOnly(context, StringArgumentType.getString(context, "world"), false))))
                    .then(Commands.literal("commandblockonly")
                        .executes(context -> setCommandBlockOnly(context, StringArgumentType.getString(context, "world"), true))
                        .then(Commands.literal("false")
                            .executes(context -> setCommandBlockOnly(context, StringArgumentType.getString(context, "world"), false))))
                    .then(Commands.literal("allow")
                        .then(Commands.argument("player", StringArgumentType.string())
                            .executes(context -> allowPlayer(context, StringArgumentType.getString(context, "world"), StringArgumentType.getString(context, "player")))))
                    .then(Commands.literal("deny")
                        .then(Commands.argument("player", StringArgumentType.string())
                            .executes(context -> denyPlayer(context, StringArgumentType.getString(context, "world"), StringArgumentType.getString(context, "player"))))))));
    }
    
    private static int teleportSelf(CommandContext<CommandSourceStack> context, String worldId) {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayer();
        
        if (player == null) {
            source.sendFailure(Component.literal("只有玩家可以使用此命令"));
            return 0;
        }
        
        return teleportPlayer(player, worldId, source);
    }
    
    private static int teleportOthers(CommandContext<CommandSourceStack> context, String worldId, Collection<ServerPlayer> targets) {
        CommandSourceStack source = context.getSource();
        final int[] successCount = {0};
        
        for (ServerPlayer target : targets) {
            if (teleportPlayer(target, worldId, source) > 0) {
                successCount[0]++;
            }
        }
        
        if (successCount[0] > 0) {
            final int finalCount = successCount[0];
            source.sendSuccess(() -> Component.literal("成功传送 " + finalCount + " 个玩家到世界 " + worldId), true);
        }
        
        return successCount[0];
    }
    
    private static int teleportPlayer(ServerPlayer player, String worldId, CommandSourceStack source) {
        WorldManager.WorldConfig worldConfig = WorldManager.getInstance().getWorld(worldId);
        
        if (worldConfig == null) {
            source.sendFailure(Component.literal("世界 " + worldId + " 不存在"));
            return 0;
        }
        
        if (!worldConfig.canPlayerAccess(player.getGameProfile().getName())) {
            source.sendFailure(Component.literal("你没有权限进入世界 " + worldConfig.getDisplayName()));
            return 0;
        }
        
        ServerLevel targetLevel = WorldManager.getInstance().getServerLevel(worldId);
        if (targetLevel == null) {
            source.sendFailure(Component.literal("无法加载世界 " + worldConfig.getDisplayName()));
            return 0;
        }
        
        // 获取安全出生点，确保玩家不会传送到虚空
        net.minecraft.core.BlockPos spawnPos = targetLevel.getSharedSpawnPos();
        
        // 查找安全的地面位置
        net.minecraft.core.BlockPos safePos = findSafeSpawnPosition(targetLevel, spawnPos);
        
        // 传送到目标世界的安全位置
        player.teleportTo(targetLevel, 
            safePos.getX() + 0.5, 
            safePos.getY() + 1.0, 
            safePos.getZ() + 0.5, 
            player.getYRot(), 
            player.getXRot());
            
        
        source.sendSuccess(() -> Component.literal("成功传送到世界 " + worldConfig.getDisplayName()), true);
        return 1;
    }
    
    private static net.minecraft.core.BlockPos findSafeSpawnPosition(ServerLevel level, net.minecraft.core.BlockPos pos) {
        // 从出生点开始向下查找安全的地面位置
        int x = pos.getX();
        int z = pos.getZ();
        int y = level.getMaxBuildHeight();
        
        // 向下查找第一个非空气方块
        while (y > level.getMinBuildHeight() && level.isEmptyBlock(new net.minecraft.core.BlockPos(x, y, z))) {
            y--;
        }
        
        // 如果找到了地面，返回地面上的位置
        if (y > level.getMinBuildHeight()) {
            // 确保玩家站在地面上方
            return new net.minecraft.core.BlockPos(x, y + 1, z);
        }
        
        // 如果没有找到安全位置，返回原始出生点
        return pos;
    }
    
    private static int listWorlds(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Collection<WorldManager.WorldConfig> worlds = WorldManager.getInstance().getAllWorlds();
        
        source.sendSuccess(() -> Component.literal("=== 可用世界列表 ==="), false);
        for (WorldManager.WorldConfig world : worlds) {
            String status = world.isDefault() ? " [默认]" : "";
            source.sendSuccess(() -> Component.literal("- " + world.getId() + " (" + world.getDisplayName() + ")" + status), false);
        }
        
        return worlds.size();
    }
    
    private static int setDefaultWorld(CommandContext<CommandSourceStack> context, String worldId) {
        CommandSourceStack source = context.getSource();
        WorldManager.getInstance().setDefaultWorld(worldId);
        source.sendSuccess(() -> Component.literal("已将世界 " + worldId + " 设置为默认世界"), true);
        return 1;
    }
    
    private static int addWorld(CommandContext<CommandSourceStack> context, String worldId, String displayName, String typeStr) {
        CommandSourceStack source = context.getSource();
        
        WorldManager.WorldType type;
        try {
            type = WorldManager.WorldType.valueOf(typeStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            source.sendFailure(Component.literal("无效的世界类型。可用类型: OVERWORLD, NETHER, END"));
            return 0;
        }
        
        boolean success = WorldManager.getInstance().addWorld(worldId, displayName, type, false);
        if (success) {
            source.sendSuccess(() -> Component.literal("成功添加世界 " + worldId + " (" + displayName + ")"), true);
            return 1;
        } else {
            source.sendFailure(Component.literal("世界 " + worldId + " 已存在"));
            return 0;
        }
    }
    
    private static int removeWorld(CommandContext<CommandSourceStack> context, String worldId) {
        CommandSourceStack source = context.getSource();
        
        boolean success = WorldManager.getInstance().removeWorld(worldId);
        if (success) {
            source.sendSuccess(() -> Component.literal("成功删除世界 " + worldId), true);
            return 1;
        } else {
            source.sendFailure(Component.literal("无法删除世界 " + worldId + " (可能是最后一个世界或默认世界)"));
            return 0;
        }
    }
    
    private static int setOpOnly(CommandContext<CommandSourceStack> context, String worldId, boolean opOnly) {
        CommandSourceStack source = context.getSource();
        WorldManager.WorldConfig world = WorldManager.getInstance().getWorld(worldId);
        
        if (world == null) {
            source.sendFailure(Component.literal("世界 " + worldId + " 不存在"));
            return 0;
        }
        
        world.setOpOnly(opOnly);
        source.sendSuccess(() -> Component.literal("世界 " + worldId + " 的OP限制已设置为: " + opOnly), true);
        return 1;
    }
    
    private static int setCommandBlockOnly(CommandContext<CommandSourceStack> context, String worldId, boolean commandBlockOnly) {
        CommandSourceStack source = context.getSource();
        WorldManager.WorldConfig world = WorldManager.getInstance().getWorld(worldId);
        
        if (world == null) {
            source.sendFailure(Component.literal("世界 " + worldId + " 不存在"));
            return 0;
        }
        
        world.setCommandBlockOnly(commandBlockOnly);
        source.sendSuccess(() -> Component.literal("世界 " + worldId + " 的命令方块限制已设置为: " + commandBlockOnly), true);
        return 1;
    }
    
    private static int allowPlayer(CommandContext<CommandSourceStack> context, String worldId, String playerName) {
        CommandSourceStack source = context.getSource();
        WorldManager.WorldConfig world = WorldManager.getInstance().getWorld(worldId);
        
        if (world == null) {
            source.sendFailure(Component.literal("世界 " + worldId + " 不存在"));
            return 0;
        }
        
        world.addAllowedPlayer(playerName);
        source.sendSuccess(() -> Component.literal("已允许玩家 " + playerName + " 进入世界 " + worldId), true);
        return 1;
    }
    
    private static int denyPlayer(CommandContext<CommandSourceStack> context, String worldId, String playerName) {
        CommandSourceStack source = context.getSource();
        WorldManager.WorldConfig world = WorldManager.getInstance().getWorld(worldId);
        
        if (world == null) {
            source.sendFailure(Component.literal("世界 " + worldId + " 不存在"));
            return 0;
        }
        
        world.removeAllowedPlayer(playerName);
        source.sendSuccess(() -> Component.literal("已禁止玩家 " + playerName + " 进入世界 " + worldId), true);
        return 1;
    }
}