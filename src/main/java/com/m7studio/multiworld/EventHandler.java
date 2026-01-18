package com.m7studio.multiworld;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = MultiWorldMod.MODID)
public class EventHandler {
    
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        TeleportCommand.register(event.getDispatcher());
    }
    
    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // 确保玩家在默认世界出生
            WorldManager.WorldConfig defaultWorld = WorldManager.getInstance().getDefaultWorld();
            if (defaultWorld != null && !player.level().dimension().equals(defaultWorld.getLevelKey())) {
                ServerLevel targetLevel = player.server.getLevel(defaultWorld.getLevelKey());
                if (targetLevel != null) {
                    // 传送到默认世界的安全出生点
                    player.teleportTo(targetLevel, 
                        targetLevel.getSharedSpawnPos().getX(), 
                        targetLevel.getSharedSpawnPos().getY(), 
                        targetLevel.getSharedSpawnPos().getZ(), 
                        player.getYRot(), 
                        player.getXRot());
                }
            }
        }
    }
    
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !event.isEndConquered()) {
            // 玩家死亡后重生在默认世界
            WorldManager.WorldConfig defaultWorld = WorldManager.getInstance().getDefaultWorld();
            if (defaultWorld != null && !player.level().dimension().equals(defaultWorld.getLevelKey())) {
                ServerLevel targetLevel = player.server.getLevel(defaultWorld.getLevelKey());
                if (targetLevel != null) {
                    // 使用正确的API设置重生位置
                    player.setRespawnPosition(targetLevel.dimension(), 
                        targetLevel.getSharedSpawnPos(), 
                        player.getYRot(), 
                        true, 
                        false);
                    // 立即传送玩家到默认世界
                    player.teleportTo(targetLevel, 
                        targetLevel.getSharedSpawnPos().getX(), 
                        targetLevel.getSharedSpawnPos().getY(), 
                        targetLevel.getSharedSpawnPos().getZ(), 
                        player.getYRot(), 
                        player.getXRot());
                }
            }
        }
    }
}