package com.m7studio.multiworld;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    
    public static void saveConfig(File configFile, Map<String, WorldManager.WorldConfig> worlds, String defaultWorldId) {
        try {
            ConfigData configData = new ConfigData();
            configData.defaultWorldId = defaultWorldId;
            configData.worlds = new ArrayList<>();
            
            for (WorldManager.WorldConfig worldConfig : worlds.values()) {
                WorldConfigData worldData = new WorldConfigData();
                worldData.id = worldConfig.getId();
                worldData.displayName = worldConfig.getDisplayName();
                worldData.type = worldConfig.getType().name();
                worldData.isDefault = worldConfig.isDefault();
                worldData.opOnly = worldConfig.isOpOnly();
                worldData.commandBlockOnly = worldConfig.isCommandBlockOnly();
                worldData.allowedPlayers = new ArrayList<>(worldConfig.getAllowedPlayers());
                
                configData.worlds.add(worldData);
            }
            
            String json = GSON.toJson(configData);
            try (FileWriter writer = new FileWriter(configFile, StandardCharsets.UTF_8)) {
                writer.write(json);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public static ConfigData loadConfig(File configFile) {
        if (!configFile.exists()) {
            return null;
        }
        
        try {
            StringBuilder content = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new FileReader(configFile, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    content.append(line);
                }
            }
            
            return GSON.fromJson(content.toString(), ConfigData.class);
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    public static class ConfigData {
        public String defaultWorldId;
        public List<WorldConfigData> worlds = new ArrayList<>();
    }
    
    public static class WorldConfigData {
        public String id;
        public String displayName;
        public String type;
        public boolean isDefault;
        public boolean opOnly;
        public boolean commandBlockOnly;
        public List<String> allowedPlayers = new ArrayList<>();
    }
}