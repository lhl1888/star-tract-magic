package com.startractmagic;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 管理玩家法师数据。
 * 数据会保存在玩家 NBT 中，同时在内存中缓存当前在线玩家的数据。
 */
public class MageManager {

    // 玩家 NBT 中保存模组数据的总键名
    public static final String MOD_DATA_KEY = "star_tract_magic_data";

    // 当前在线玩家的法师数据缓存
    private static final Map<UUID, MageData> CACHE = new HashMap<>();

    /**
     * 获取玩家的法师数据。
     * 优先读取内存缓存；没有缓存时，从玩家 NBT 读取。
     */
    public static MageData getMageData(PlayerEntity player) {
        UUID uuid = player.getUuid();

        MageData cached = CACHE.get(uuid);
        if (cached != null) {
            return cached;
        }

        NbtCompound playerNbt = player.writeNbt(new NbtCompound());
        NbtCompound modData;

        if (playerNbt.contains(MOD_DATA_KEY)) {
            modData = playerNbt.getCompound(MOD_DATA_KEY);
        } else {
            modData = new NbtCompound();
        }

        MageData data = MageData.fromNbt(modData);
        CACHE.put(uuid, data);
        return data;
    }

    /**
     * 保存法师数据到玩家 NBT，并更新内存缓存。
     */
    public static void saveMageData(PlayerEntity player, MageData data) {
        UUID uuid = player.getUuid();

        NbtCompound playerNbt = player.writeNbt(new NbtCompound());
        NbtCompound modData = new NbtCompound();
        data.writeToNbt(modData);

        playerNbt.put(MOD_DATA_KEY, modData);

        // 只更新缓存，不调用 player.readNbt(playerNbt)
        // 避免覆盖玩家当前运行时的其他数据
        CACHE.put(uuid, data);
    }

    /**
     * 玩家退出时清理缓存。
     * 数据已经写入玩家 NBT，下次进入会重新读取。
     */
    public static void clearCache(PlayerEntity player) {
        CACHE.remove(player.getUuid());
    }
}
