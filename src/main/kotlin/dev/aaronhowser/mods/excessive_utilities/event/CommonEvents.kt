package dev.aaronhowser.mods.excessive_utilities.event

import dev.aaronhowser.mods.aaron.fake_player.BetterFakePlayerFactory
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.actor.InversionRitualActor
import dev.aaronhowser.mods.excessive_utilities.attachment.SoulDebt
import dev.aaronhowser.mods.excessive_utilities.block.AngelBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.*
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.SimpleMachineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.ItemAndFluidInputDataDrivenGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.MagmaticGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.command.ModCommands
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.datapack.worldgen.DepthsDimConstants
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.datamap.InversionRitualEnemyWeight
import dev.aaronhowser.mods.excessive_utilities.datamap.NetherLavaDunkConversion
import dev.aaronhowser.mods.excessive_utilities.datamap.ReversingHoeConversion
import dev.aaronhowser.mods.excessive_utilities.effect.OilyEffect
import dev.aaronhowser.mods.excessive_utilities.effect.PurgingEffect
import dev.aaronhowser.mods.excessive_utilities.effect.SecondChanceEffect
import dev.aaronhowser.mods.excessive_utilities.entity.FlatTransferNodeEntity
import dev.aaronhowser.mods.excessive_utilities.handler.CurseHandler
import dev.aaronhowser.mods.excessive_utilities.handler.DepthsHandler
import dev.aaronhowser.mods.excessive_utilities.handler.SoulRendHandler
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilActivation
import dev.aaronhowser.mods.excessive_utilities.handler.division_sigil.DivisionSigilInversion
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.handler.key_handler.KeyHandler
import dev.aaronhowser.mods.excessive_utilities.handler.rainbow_generator.RainbowGeneratorHandler
import dev.aaronhowser.mods.excessive_utilities.item.*
import dev.aaronhowser.mods.excessive_utilities.item.component.FluidFilterComponent
import dev.aaronhowser.mods.excessive_utilities.item.component.ItemFilterComponent
import dev.aaronhowser.mods.excessive_utilities.packet.ModPacketHandler
import dev.aaronhowser.mods.excessive_utilities.registry.*
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.inventory.AnvilMenu
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.ItemEnchantments
import net.neoforged.bus.api.SubscribeEvent
import net.neoforged.fml.common.EventBusSubscriber
import net.neoforged.fml.event.config.ModConfigEvent
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent
import net.neoforged.neoforge.event.AddReloadListenerEvent
import net.neoforged.neoforge.event.AnvilUpdateEvent
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.TagsUpdatedEvent
import net.neoforged.neoforge.event.VanillaGameEvent
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent
import net.neoforged.neoforge.event.entity.living.*
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent
import net.neoforged.neoforge.event.furnace.FurnaceFuelBurnTimeEvent
import net.neoforged.neoforge.event.level.BlockDropsEvent
import net.neoforged.neoforge.event.level.BlockEvent
import net.neoforged.neoforge.event.level.LevelEvent
import net.neoforged.neoforge.event.tick.EntityTickEvent
import net.neoforged.neoforge.event.tick.PlayerTickEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent
import kotlin.jvm.optionals.getOrNull


@EventBusSubscriber(
	modid = ExcessiveUtilities.MOD_ID
)
object CommonEvents {

	@SubscribeEvent
	fun onConfigLoading(event: ModConfigEvent.Loading) {
		ServerConfig.updateCachedValues(event.config)
	}

	@SubscribeEvent
	fun onConfigReloading(event: ModConfigEvent.Reloading) {
		ServerConfig.updateCachedValues(event.config)
	}

	@SubscribeEvent
	fun registerPayloads(event: RegisterPayloadHandlersEvent) {
		ModPacketHandler.registerPayloads(event)
	}

	@SubscribeEvent
	fun onMobSpawn(event: MobSpawnEvent.SpawnPlacementCheck) {
		MagnumTorchBlockEntity.handleSpawnEvent(event)
		ChandelierBlockEntity.handleSpawnEvent(event)
	}

	@SubscribeEvent
	fun onVanillaGameEvent(event: VanillaGameEvent) {
		SoundMufflerBlockEntity.handleVanillaGameEvent(event)
	}

	@SubscribeEvent
	fun onRegisterCapabilities(event: RegisterCapabilitiesEvent) {

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.DRUM.get(),
			DrumBlockEntity::getFluidCapability
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.RESONATOR.get(),
			ResonatorBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.ENCHANTER.get(),
			EnchanterBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.ENCHANTER.get(),
			EnchanterBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.CRUSHER.get(),
			CrusherBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.CRUSHER.get(),
			CrusherBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.WIRELESS_FE_BATTERY.get(),
			WirelessFeBatteryBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.WIRELESS_FE_TRANSMITTER.get(),
			WirelessFeTransmitterBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.SLIGHTLY_LARGER_CHEST.get(),
			SlightlyLargerChestBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.TRASH_CAN.get(),
			TrashCanBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.CREATIVE_CHEST.get(),
			CreativeChestBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.FLUID_TRASH_CAN.get(),
			FluidTrashCanBlockEntity::getFluidHandler
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.ENERGY_TRASH_CAN.get(),
			EnergyTrashCanBlockEntity::getEnergyStorage
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.MINI_CHEST.get(),
			MiniChestBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.MECHANICAL_MINER.get(),
			MechanicalMinerBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.MECHANICAL_USER.get(),
			MechanicalUserBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.FILING_CABINET.get(),
			FilingCabinetBlockEntity::getItemHandler
		)

		val generators = listOf(
			ModBlockEntityTypes.CULINARY_GENERATOR.get(),
			ModBlockEntityTypes.DISENCHANTMENT_GENERATOR.get(),
			ModBlockEntityTypes.ENDER_GENERATOR.get(),
			ModBlockEntityTypes.EXPLOSIVE_GENERATOR.get(),
			ModBlockEntityTypes.FROSTY_GENERATOR.get(),
			ModBlockEntityTypes.FURNACE_GENERATOR.get(),
			ModBlockEntityTypes.HALITOSIS_GENERATOR.get(),
			ModBlockEntityTypes.HEATED_REDSTONE_GENERATOR.get(),
			ModBlockEntityTypes.MAGMATIC_GENERATOR.get(),
			ModBlockEntityTypes.NETHER_STAR_GENERATOR.get(),
			ModBlockEntityTypes.OVERCLOCKED_GENERATOR.get(),
			ModBlockEntityTypes.PINK_GENERATOR.get(),
			ModBlockEntityTypes.POTION_GENERATOR.get(),
			ModBlockEntityTypes.SLIMY_GENERATOR.get(),
			ModBlockEntityTypes.SURVIVALIST_GENERATOR.get(),
			ModBlockEntityTypes.DEATH_GENERATOR.get(),
			ModBlockEntityTypes.RAINBOW_GENERATOR.get()
		)

		for (beType in generators) {
			event.registerBlockEntity(
				Capabilities.EnergyStorage.BLOCK,
				beType,
				GeneratorBlockEntity::getEnergyCapability
			)

			event.registerBlockEntity(
				Capabilities.ItemHandler.BLOCK,
				beType,
				GeneratorBlockEntity::getItemHandler
			)
		}

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.MAGMATIC_GENERATOR.get(),
			MagmaticGeneratorBlockEntity::getFluidCapability
		)

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.SLIMY_GENERATOR.get(),
			ItemAndFluidInputDataDrivenGeneratorBlockEntity::getFluidCapability
		)

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.HEATED_REDSTONE_GENERATOR.get(),
			ItemAndFluidInputDataDrivenGeneratorBlockEntity::getFluidCapability
		)

		event.registerItem(
			Capabilities.EnergyStorage.ITEM,
			HeatingCoilItem::getEnergyCapability,
			ModItems.HEATING_COIL.get()
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.ENDER_QUARRY.get(),
			EnderQuarryBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.QUANTUM_QUARRY.get(),
			QuantumQuarryBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.QUANTUM_QUARRY_ACTUATOR.get(),
			QuantumQuarryActuatorBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.CREATIVE_ENERGY_SOURCE.get(),
			CreativeEnergySourceBlockEntity::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.FURNACE.get(),
			SimpleMachineBlockEntity.Companion::getEnergyCapability
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.FURNACE.get(),
			EUFurnaceBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.ItemHandler.BLOCK,
			ModBlockEntityTypes.ENDER_PORCUPINE.get(),
			EnderPorcupineBlockEntity::getItemHandler
		)

		event.registerBlockEntity(
			Capabilities.FluidHandler.BLOCK,
			ModBlockEntityTypes.ENDER_PORCUPINE.get(),
			EnderPorcupineBlockEntity::getFluidHandler
		)

		event.registerBlockEntity(
			Capabilities.EnergyStorage.BLOCK,
			ModBlockEntityTypes.ENDER_PORCUPINE.get(),
			EnderPorcupineBlockEntity::getEnergyHandler
		)
	}

	@SubscribeEvent
	fun afterServerTick(event: ServerTickEvent.Post) {
		val overworld = event.server.overworld()
		GridPowerHandler.get(overworld).tick(overworld)
		RainbowGeneratorHandler.get(overworld).tick(overworld)
	}

	@SubscribeEvent
	fun registerDataMapTypes(event: RegisterDataMapTypesEvent) {
		event.register(NetherLavaDunkConversion.DATA_MAP)
		event.register(ReversingHoeConversion.DATA_MAP)
		event.register(InversionRitualEnemyWeight.DATA_MAP)
	}

	@SubscribeEvent
	fun onRightClickBlock(event: PlayerInteractEvent.RightClickBlock) {
		FlatTransferNodeEntity.handleRightClickBlock(event)
	}

	@SubscribeEvent
	fun onLeftClickBlock(event: PlayerInteractEvent.LeftClickBlock) {
		FlatTransferNodeEntity.handleLeftClickBlock(event)
	}

	@SubscribeEvent
	fun onBlockDrops(event: BlockDropsEvent) {
		AngelBlock.handleDropEvent(event)
		DestructionPickaxeItem.handleDropEvent(event)
		ErosionShovelItem.handleDropEvent(event)
		GlassCutterItem.handleDropEvent(event)
		TrowelItem.handleDropEvent(event)
	}

	@SubscribeEvent
	fun onPlayerLogout(event: PlayerEvent.PlayerLoggedOutEvent) {
		KeyHandler.remove(event.entity)
	}

	@SubscribeEvent
	fun onPlayerChangeDimension(event: PlayerEvent.PlayerChangedDimensionEvent) {
		KeyHandler.remove(event.entity)
	}

	@SubscribeEvent
	fun onPlayerRespawn(event: PlayerEvent.PlayerRespawnEvent) {
		SoulDebt.onRespawn(event)
	}

	@SubscribeEvent
	fun afterEntityTick(event: EntityTickEvent.Post) {
		val entity = event.entity

		if (entity is ItemEntity) {
			NetherLavaDunkConversion.tryConvert(entity)
		}

		CurseHandler.spawnParticles(entity)
		SoulRendHandler.lowerSoulRend(entity)
	}

	@SubscribeEvent
	fun beforePurgingTick(event: EntityTickEvent.Pre) {
		val entity = event.entity
		if (!entity.level().isClientSide && entity is LivingEntity && entity.hasEffect(ModMobEffects.PURGING)) {
			PurgingEffect.removeOtherEffects(entity)
		}
	}

	@SubscribeEvent
	fun onAnvilUpdate(event: AnvilUpdateEvent) {
		val leftStack = event.left
		val rightStack = event.right

		if (leftStack.isItem(ModItemTagsProvider.INFINITE_ENCHANT_STACKING) && rightStack.isItem(Items.ENCHANTED_BOOK)) {
			val currentEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(leftStack)
			val bookEnchantments = EnchantmentHelper.getEnchantmentsForCrafting(rightStack)
			if (bookEnchantments.isEmpty) return

			val newEnchantments = ItemEnchantments.Mutable(currentEnchantments)
			var operationCost = leftStack.getOrDefault(DataComponents.REPAIR_COST, 0).toLong()
			operationCost += rightStack.getOrDefault(DataComponents.REPAIR_COST, 0).toLong()

			var hasChanges = false
			for ((enchantment, level) in bookEnchantments.entrySet()) {
				val currentLevel = newEnchantments.getLevel(enchantment)
				val newLevel = if (currentLevel < enchantment.value().maxLevel) {
					if (currentLevel == level) {
						currentLevel + 1
					} else {
						maxOf(currentLevel, level)
					}
				} else {
					val combinedLevel = currentLevel.toLong() + level
					combinedLevel.coerceAtMost(255L).toInt()
				}

				val cappedLevel = newLevel.coerceAtMost(255)
				if (cappedLevel == currentLevel) continue

				newEnchantments.set(enchantment, cappedLevel)
				hasChanges = true

				val costPerLevel = maxOf(1, enchantment.value().anvilCost / 2)
				val enchantmentCost = costPerLevel.toLong() * cappedLevel
				operationCost += enchantmentCost.coerceAtMost(Long.MAX_VALUE - operationCost)
			}

			val output = leftStack.copy()
			EnchantmentHelper.setEnchantments(output, newEnchantments.toImmutable())

			val requestedName = event.name
			if (requestedName.isNullOrBlank()) {
				if (leftStack.has(DataComponents.CUSTOM_NAME)) {
					output.remove(DataComponents.CUSTOM_NAME)
					operationCost += 1L.coerceAtMost(Long.MAX_VALUE - operationCost)
					hasChanges = true
				}
			} else if (requestedName != leftStack.hoverName.string) {
				output.set(DataComponents.CUSTOM_NAME, Component.literal(requestedName))
				operationCost += 1L.coerceAtMost(Long.MAX_VALUE - operationCost)
				hasChanges = true
			}

			if (!hasChanges) {
				event.isCanceled = true
				return
			}

			val previousRepairCost = maxOf(
				leftStack.getOrDefault(DataComponents.REPAIR_COST, 0),
				rightStack.getOrDefault(DataComponents.REPAIR_COST, 0)
			)
			output.set(
				DataComponents.REPAIR_COST,
				AnvilMenu.calculateIncreasedRepairCost(previousRepairCost)
			)

			event.output = output
			event.cost = operationCost
		}
	}

	@SubscribeEvent
	fun onBlockBreak(event: BlockEvent.BreakEvent) {
		DestructionWandItem.handleBreakBlockEvent(event)
	}

	@SubscribeEvent
	fun onIncomingDamage(event: LivingIncomingDamageEvent) {
		SoulRendHandler.handleIncomingDamage(event)
		OilyEffect.handleIncomingDamage(event)
	}

	@SubscribeEvent
	fun onMobEffectRemove(event: MobEffectEvent.Remove) {
		ModMobEffects.handleRelapse(event)
	}

	@SubscribeEvent
	fun onRegisterBrewingRecipes(event: RegisterBrewingRecipesEvent) {
		ModPotions.registerRecipes(event)
	}

	@SubscribeEvent
	fun onEntityDeath(event: LivingDeathEvent) {
		SecondChanceEffect.cancelDeath(event)
		DivisionSigilActivation.handleEntityDeath(event)
		DivisionSigilInversion.handleEntityDeath(event)
		InversionRitualActor.handleDeath(event)
	}

	@SubscribeEvent
	fun onItemCrafted(event: PlayerEvent.ItemCraftedEvent) {
		UnstableIngotItem.handleCraftEvent(event)
	}

	@SubscribeEvent
	fun onRegisterFuels(event: FurnaceFuelBurnTimeEvent) {
		for (block in ModBlocks.COLORED_COAL_BLOCKS.values) {
			if (event.itemStack.isItem(block.asItem())) {
				event.burnTime = 16000
				return
			}
		}
	}

	@SubscribeEvent
	fun onFinalizeSpawn(event: FinalizeSpawnEvent) {
		val spawner = event.spawner

		if (spawner?.left()?.getOrNull() is ResturbedMobSpawnerBlockEntity) {
			CurseHandler.setCursed(event.entity, value = true)
		}
	}

	@SubscribeEvent
	fun onRegisterCommandsEvent(event: RegisterCommandsEvent) {
		ModCommands.register(event.dispatcher, event.buildContext)
	}

	@SubscribeEvent
	fun registerReloadListeners(event: AddReloadListenerEvent) {
	}

	@SubscribeEvent
	fun onDataMapsUpdated(event: DataMapsUpdatedEvent) {
		if (event.registryKey == Registries.ENTITY_TYPE) {
			InversionRitualEnemyWeight.invalidateCache()
		}
	}

	@SubscribeEvent
	fun onTagsUpdated(event: TagsUpdatedEvent) {
		if (event.shouldUpdateStaticData()) {
			ItemFilterComponent.invalidateTagCache()
			FluidFilterComponent.invalidateTagCache()
		}
	}

	@SubscribeEvent
	fun afterPlayerTick(event: PlayerTickEvent.Post) {
		val player = event.entity

		if (player is ServerPlayer && player.level().dimension() == DepthsDimConstants.LEVEL_KEY) {
			DepthsHandler.handleGrue(player)
		}

	}

	@SubscribeEvent
	fun onEntityAttributeModification(event: EntityAttributeModificationEvent) {
		for (type in event.types) {
			if (!event.has(type, ModAttributes.SOUL_RENDING)) {
				event.add(type, ModAttributes.SOUL_RENDING)
			}
		}
	}

	@SubscribeEvent
	fun onLevelUnload(event: LevelEvent.Unload) {
		val level = event.level
		if (level is ServerLevel) {
			BetterFakePlayerFactory.unloadLevel(level)
		}
	}

}