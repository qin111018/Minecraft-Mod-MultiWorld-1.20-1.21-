# MultiWorld Transport - Minecraft 1.20.1 Forge 插件

这是一个Minecraft 1.20.1 Forge服务器插件，允许在同一个服务器中创建和管理多个世界，并支持玩家在世界之间传送。

## 功能特性

### 核心功能

- **多世界管理**: 支持创建多个主世界、下界和末地
- **世界传送**: 玩家可以在不同世界之间传送
- **权限控制**: 支持设置OP权限、命令方块权限和特定玩家权限
- **默认出生世界**: 服主可以设置玩家的默认出生世界

### 权限系统

- **OP限制**: 可以设置只有OP才能进入的世界
- **命令方块限制**: 可以设置只有命令方块才能传送的世界
- **玩家白名单**: 可以为特定世界设置允许访问的玩家列表

## 安装方法

1. 将编译后的 `.jar` 文件放入服务器的 `mods` 文件夹
2. 启动服务器，插件会自动生成默认配置
3. 配置文件位于 `世界文件夹/multiworld/worlds.json`

## 命令使用

### 基本命令

- `/multiworld list` - 列出所有可用世界
- `/multiworld tp <世界ID>` - 传送到指定世界
- `/multiworld tp <世界ID> <玩家>` - 将其他玩家传送到指定世界

### 管理命令 (需要权限)

- `/multiworld setdefault <世界ID>` - 设置默认出生世界 (需要OP权限)
- `/multiworld add <世界ID> <显示名称> <类型>` - 添加新世界 (需要3级权限)
- `/multiworld remove <世界ID>` - 删除世界 (需要3级权限)

### 权限管理命令 (需要3级权限)

- `/multiworld permission <世界ID> oponly [true/false]` - 设置OP限制
- `/multiworld permission <世界ID> commandblockonly [true/false]` - 设置命令方块限制
- `/multiworld permission <世界ID> allow <玩家名>` - 允许玩家访问世界
- `/multiworld permission <世界ID> deny <玩家名>` - 禁止玩家访问世界

## 世界类型

- `OVERWORLD` - 主世界
- `NETHER` - 下界
- `END` - 末地

## 默认配置

插件启动时会自动创建三个默认世界：

- `overworld` (主世界) - 默认出生世界
- `nether` (下界)
- `end` (末地)

## 配置示例

```json
{
  "defaultWorldId": "overworld",
  "worlds": [
    {
      "id": "overworld",
      "displayName": "主世界",
      "type": "OVERWORLD",
      "isDefault": true,
      "opOnly": false,
      "commandBlockOnly": false,
      "allowedPlayers": []
    },
    {
      "id": "nether",
      "displayName": "下界",
      "type": "NETHER",
      "isDefault": false,
      "opOnly": false,
      "commandBlockOnly": false,
      "allowedPlayers": []
    }
  ]
}
```

## 技术特性

- **线程安全**: 使用ConcurrentHashMap确保多线程环境下的安全性
- **JSON配置**: 使用Gson库进行配置文件的序列化和反序列化
- **事件驱动**: 基于Forge事件系统，与Minecraft原生系统无缝集成
- **错误处理**: 完善的异常处理机制，确保服务器稳定性

## 开发信息

- **包名**: `com.m7studio.multiworld`
- **Mod ID**: `multiworld`
- **Minecraft版本**: 1.20.1
- **Forge版本**: 47.4.15+
- **Java版本**: 17

## 注意事项

1. 不能删除最后一个世界或默认世界
2. 玩家死亡后会在默认世界重生
3. 新玩家登录时会自动传送到默认世界
4. 权限设置会立即生效，无需重启服务器

## 故障排除

如果遇到问题，请检查：

1. 服务器日志中是否有错误信息
2. 配置文件格式是否正确
3. 玩家是否有足够的权限
4. 世界ID是否正确拼写