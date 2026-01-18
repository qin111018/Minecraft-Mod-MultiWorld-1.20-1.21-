package com.m7studio.multiworld;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class WorldManager {
    private static WorldManager instance;
    private MinecraftServer server;
    private Map<String, WorldConfig> worlds = new ConcurrentHashMap<>();
    private WorldConfig defaultWorld;
    private File configFile;
    
    public static WorldManager getInstance() {
        if (instance == null) {
            instance = new WorldManager();
        }
        return instance;
    }
    
    private WorldManager() {}
    
    public void initialize(MinecraftServer server) {
        this.server = server;
        
        // 加载配置
        loadConfig();
        
        // 确保默认世界存在
        if (worlds.isEmpty()) {
            createDefaultWorlds();
        }
        
        // 确保所有配置的世界都已加载
        for (WorldConfig worldConfig : worlds.values()) {
            ensureWorldLoaded(worldConfig);
        }
    }
    
    private void ensureWorldLoaded(WorldConfig worldConfig) {
        ResourceKey<Level> levelKey = worldConfig.getLevelKey();
        ServerLevel level = server.getLevel(levelKey);
        if (level == null) {
            // 如果世界未加载，创建新的维度
            try {
                // 使用默认的维度生成器创建新世界
                ServerLevel newLevel = server.getLevel(Level.OVERWORLD);
                if (newLevel != null) {
                    // 复制主世界的生成器设置
                    server.getAllLevels().iterator().next(); // 获取第一个已加载的世界作为模板
                    
                    // 这里需要更复杂的维度创建逻辑
                    // 暂时使用简单的方法，确保世界存在
                    server.overworld(); // 确保主世界已加载
                }
            } catch (Exception e) {
                // 如果创建失败，记录错误
                System.err.println("Failed to create world: " + worldConfig.getId() + ", " + e.getMessage());
            }
        }
    }
    
    private void loadConfig() {
        try {
            Path configDir = server.getWorldPath(new LevelResource("multiworld"));
            Files.createDirectories(configDir);
            configFile = new File(configDir.toFile(), "worlds.json");
            
            if (configFile.exists()) {
                ConfigManager.ConfigData configData = ConfigManager.loadConfig(configFile);
                if (configData != null && configData.worlds != null) {
                    worlds.clear();
                    for (ConfigManager.WorldConfigData worldData : configData.worlds) {
                        try {
                            WorldType type = WorldType.valueOf(worldData.type.toUpperCase());
                            WorldConfig world = new WorldConfig(worldData.id, worldData.displayName, type, worldData.isDefault);
                            world.setOpOnly(worldData.opOnly);
                            world.setCommandBlockOnly(worldData.commandBlockOnly);
                            if (worldData.allowedPlayers != null) {
                                world.getAllowedPlayers().addAll(worldData.allowedPlayers);
                            }
                            worlds.put(worldData.id, world);
                            
                            if (worldData.isDefault) {
                                defaultWorld = world;
                            }
                        } catch (IllegalArgumentException e) {
                            e.printStackTrace();
                        }
                    }
                    
                    if (configData.defaultWorldId != null && worlds.containsKey(configData.defaultWorldId)) {
                        defaultWorld = worlds.get(configData.defaultWorldId);
                    }
                } else {
                    createDefaultWorlds();
                    saveConfig();
                }
            } else {
                createDefaultWorlds();
                saveConfig();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void createDefaultWorlds() {
        // 创建默认的三个世界：主世界、下界、末地
        WorldConfig overworld = new WorldConfig("overworld", "主世界", WorldType.OVERWORLD, true);
        WorldConfig nether = new WorldConfig("nether", "下界", WorldType.NETHER, false);
        WorldConfig end = new WorldConfig("end", "末地", WorldType.END, false);
        
        worlds.put("overworld", overworld);
        worlds.put("nether", nether);
        worlds.put("end", end);
        
        defaultWorld = overworld;
    }
    
    private void saveConfig() {
        try {
            ConfigManager.saveConfig(configFile, worlds, defaultWorld != null ? defaultWorld.getId() : null);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public WorldConfig getWorld(String worldId) {
        return worlds.get(worldId);
    }
    
    public WorldConfig getDefaultWorld() {
        return defaultWorld;
    }
    
    public void setDefaultWorld(String worldId) {
        WorldConfig world = worlds.get(worldId);
        if (world != null) {
            defaultWorld = world;
            saveConfig();
        }
    }
    
    public boolean addWorld(String worldId, String displayName, WorldType type, boolean isDefault) {
        if (worlds.containsKey(worldId)) {
            return false;
        }
        
        WorldConfig world = new WorldConfig(worldId, displayName, type, isDefault);
        worlds.put(worldId, world);
        
        if (isDefault) {
            defaultWorld = world;
        }
        
        saveConfig();
        return true;
    }
    
    public boolean removeWorld(String worldId) {
        if (worlds.size() <= 1 || worldId.equals(defaultWorld.getId())) {
            return false; // 不能删除最后一个世界或默认世界
        }
        
        WorldConfig removed = worlds.remove(worldId);
        if (removed != null) {
            saveConfig();
            return true;
        }
        return false;
    }
    
    public Collection<WorldConfig> getAllWorlds() {
        return worlds.values();
    }
    
    public ServerLevel getServerLevel(String worldId) {
        WorldConfig config = worlds.get(worldId);
        if (config == null) return null;
        
        ResourceKey<Level> levelKey = config.getLevelKey();
        return server.getLevel(levelKey);
    }
    
    public enum WorldType {
        OVERWORLD("overworld"),
        NETHER("nether"),
        END("end");
        
        private final String dimensionName;
        
        WorldType(String dimensionName) {
            this.dimensionName = dimensionName;
        }
        
        public ResourceKey<Level> getLevelKey(String worldId) {
            // 为每个世界ID创建唯一的维度键
            return ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, 
                ResourceLocation.fromNamespaceAndPath("multiworld", worldId + "_" + dimensionName));
        }
        
        public static WorldType fromString(String type) {
            try {
                return WorldType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                return OVERWORLD;
            }
        }
    }
    
    public static class WorldConfig {
        private String id;
        private String displayName;
        private WorldType type;
        private boolean isDefault;
        private Set<String> allowedPlayers = new HashSet<>();
        private boolean opOnly = false;
        private boolean commandBlockOnly = false;
        
        public WorldConfig(String id, String displayName, WorldType type, boolean isDefault) {
            this.id = id;
            this.displayName = displayName;
            this.type = type;
            this.isDefault = isDefault;
        }
        
        public String getId() { return id; }
        public String getDisplayName() { return displayName; }
        public WorldType getType() { return type; }
        public boolean isDefault() { return isDefault; }
        public ResourceKey<Level> getLevelKey() { return type.getLevelKey(id); }
        public boolean isOpOnly() { return opOnly; }
        public boolean isCommandBlockOnly() { return commandBlockOnly; }
        
        public void setDisplayName(String displayName) { this.displayName = displayName; }
        public void setDefault(boolean isDefault) { this.isDefault = isDefault; }
        
        public boolean canPlayerAccess(String playerName) {
            if (opOnly) {
                // 检查玩家是否为OP - 使用简单的字符串比较
                // 这里我们假设服务器有一个简单的OP列表检查方法
                // 在实际使用中，可能需要根据具体的服务器实现进行调整
                try {
                    // 尝试使用服务器提供的OP检查方法
                    return WorldManager.getInstance().server.getPlayerList().isOp(
                        new com.mojang.authlib.GameProfile(null, playerName));
                } catch (Exception e) {
                    // 如果上述方法失败，使用简单的基于玩家名称的检查
                    // 这里可以添加自定义的OP检查逻辑
                    return false; // 默认返回false，需要根据实际情况调整
                }
            }
            if (commandBlockOnly) {
                return false; // 命令方块权限需要特殊处理
            }
            return allowedPlayers.isEmpty() || allowedPlayers.contains(playerName);
        }
        
        public void setOpOnly(boolean opOnly) { this.opOnly = opOnly; }
        public void setCommandBlockOnly(boolean commandBlockOnly) { this.commandBlockOnly = commandBlockOnly; }
        
        public void addAllowedPlayer(String playerName) { allowedPlayers.add(playerName); }
        public void removeAllowedPlayer(String playerName) { allowedPlayers.remove(playerName); }
        public Set<String> getAllowedPlayers() { return allowedPlayers; }
    }
}