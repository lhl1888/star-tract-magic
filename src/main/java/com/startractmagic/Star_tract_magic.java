package com.startractmagic;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;

public class Star_tract_magic implements ModInitializer {

	public static final String MOD_ID = "star_tract_magic";

	public static final Item STAR_DUST = new Item(new FabricItemSettings());

	public static final RegistryKey<ItemGroup> STAR_TRACT_MAGIC_GROUP_KEY =
			RegistryKey.of(
					Registries.ITEM_GROUP.getKey(),
					net.minecraft.util.Identifier.of(MOD_ID, "star_tract_magic")
			);

	public static final ItemGroup STAR_TRACT_MAGIC_GROUP =
			FabricItemGroup.builder()
					.displayName(Text.translatable("itemGroup.star_tract_magic"))
					.icon(() -> new ItemStack(STAR_DUST))
					.build();

	// 用于统计服务器 tick，每 20 tick 执行一次魔力恢复
	private static int tickCounter = 0;

	@Override
	public void onInitialize() {
		Registry.register(
				Registries.ITEM,
				net.minecraft.util.Identifier.of(MOD_ID, "star_dust"),
				STAR_DUST
		);

		Registry.register(
				Registries.ITEM_GROUP,
				STAR_TRACT_MAGIC_GROUP_KEY,
				STAR_TRACT_MAGIC_GROUP
		);

		ItemGroupEvents.modifyEntriesEvent(STAR_TRACT_MAGIC_GROUP_KEY).register(entries -> {
			entries.add(STAR_DUST);
		});

		// 玩家进入游戏时读取法师数据
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			var player = handler.getPlayer();
			MageData data = MageManager.getMageData(player);

			player.sendMessage(
					Text.literal("法师数据已加载：等级 " + data.getLevel()
							+ "，魔力 " + data.getMana() + "/" + data.getMaxMana()),
					false
			);
		});

		// 玩家退出时保存数据并清理缓存
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			var player = handler.getPlayer();
			MageData data = MageManager.getMageData(player);
			MageManager.saveMageData(player, data);
			MageManager.clearCache(player);
		});

		// 死亡重生后保留法师数据
		ServerPlayerEvents.COPY_FROM.register((oldPlayer, newPlayer, alive) -> {
			MageData oldData = MageManager.getMageData(oldPlayer);
			MageManager.saveMageData(newPlayer, oldData);
		});

		// 每 20 tick，也就是大约 1 秒，恢复一次魔力
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			tickCounter++;

			if (tickCounter % 20 != 0) {
				return;
			}

			for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
				MageData data = MageManager.getMageData(player);

				// 每秒恢复 2 点魔力
				data.restoreMana(2);

				// 保存到玩家 NBT
				MageManager.saveMageData(player, data);
			}
		});

		UseItemCallback.EVENT.register((player, world, hand) -> {
			ItemStack stack = player.getStackInHand(hand);

			if (stack.getItem() != STAR_DUST) {
				return TypedActionResult.pass(stack);
			}

			if (!world.isClient()) {
				MageData mageData = MageManager.getMageData(player);

				boolean manaEnough = mageData.consumeMana(10);

				if (!manaEnough) {
					player.sendMessage(
							Text.literal("魔力不足！当前魔力："
									+ mageData.getMana() + "/" + mageData.getMaxMana()),
							true
					);

					return TypedActionResult.fail(stack);
				}

				MageManager.saveMageData(player, mageData);

				ServerWorld serverWorld = (ServerWorld) world;

				Vec3d look = player.getRotationVector();
				Vec3d spawnPos = player.getEyePos().add(look.multiply(1.5));

				for (int i = 0; i < 30; i++) {
					Vec3d offset = new Vec3d(
							(world.random.nextDouble() - 0.5) * 0.8,
							(world.random.nextDouble() - 0.5) * 0.8,
							(world.random.nextDouble() - 0.5) * 0.8
					);

					serverWorld.spawnParticles(
							ParticleTypes.END_ROD,
							spawnPos.x + offset.x,
							spawnPos.y + offset.y,
							spawnPos.z + offset.z,
							1,
							look.x * 0.3,
							look.y * 0.3,
							look.z * 0.3,
							0.02
					);
				}

				player.playSound(
						SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME,
						1.0f,
						1.2f
				);

				// 只有生存模式才消耗物品
				if (!player.getAbilities().creativeMode) {
					stack.decrement(1);
				}
			}

			return TypedActionResult.success(stack, world.isClient());
		});
	}
}
