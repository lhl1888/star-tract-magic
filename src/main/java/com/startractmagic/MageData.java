package com.startractmagic;

import net.minecraft.nbt.NbtCompound;

/**
 * 保存单个玩家的法师数据。
 * 数据会写入玩家 NBT，退出游戏后不会丢失。
 */
public class MageData {

    // NBT 中使用的键名
    public static final String NBT_LEVEL = "MageLevel";
    public static final String NBT_MANA = "MageMana";
    public static final String NBT_MAX_MANA = "MageMaxMana";
    public static final String NBT_ELEMENT = "MageElement";

    private int level;
    private int mana;
    private int maxMana;
    private String element;

    public MageData() {
        // 新玩家默认数据
        this.level = 1;
        this.maxMana = 100;
        this.mana = 100;
        this.element = "无";
    }

    /**
     * 从玩家 NBT 中读取法师数据。
     * 如果没有保存过，就返回默认数据。
     */
    public static MageData fromNbt(NbtCompound nbt) {
        MageData data = new MageData();

        if (nbt.contains(NBT_LEVEL)) {
            data.level = nbt.getInt(NBT_LEVEL);
        }

        if (nbt.contains(NBT_MANA)) {
            data.mana = nbt.getInt(NBT_MANA);
        }

        if (nbt.contains(NBT_MAX_MANA)) {
            data.maxMana = nbt.getInt(NBT_MAX_MANA);
        }

        if (nbt.contains(NBT_ELEMENT)) {
            data.element = nbt.getString(NBT_ELEMENT);
        }

        // 防止旧数据或异常数据导致魔力超过最大值
        data.mana = Math.min(data.mana, data.maxMana);

        return data;
    }

    /**
     * 将法师数据写入玩家 NBT。
     */
    public void writeToNbt(NbtCompound nbt) {
        nbt.putInt(NBT_LEVEL, level);
        nbt.putInt(NBT_MANA, mana);
        nbt.putInt(NBT_MAX_MANA, maxMana);
        nbt.putString(NBT_ELEMENT, element);
    }

    /**
     * 消耗魔力。
     */
    public boolean consumeMana(int amount) {
        if (amount <= 0) {
            return false;
        }

        if (mana < amount) {
            return false;
        }

        mana -= amount;
        return true;
    }

    /**
     * 恢复魔力，不能超过最大魔力。
     */
    public void restoreMana(int amount) {
        if (amount <= 0) {
            return;
        }

        mana = Math.min(maxMana, mana + amount);
    }

    /**
     * 升级：最大魔力增加，并恢复满魔力。
     */
    public void levelUp() {
        level++;
        maxMana += 20;
        mana = maxMana;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public int getMana() {
        return mana;
    }

    public void setMana(int mana) {
        this.mana = mana;
    }

    public int getMaxMana() {
        return maxMana;
    }

    public void setMaxMana(int maxMana) {
        this.maxMana = maxMana;
    }

    public String getElement() {
        return element;
    }

    public void setElement(String element) {
        this.element = element;
    }
}
