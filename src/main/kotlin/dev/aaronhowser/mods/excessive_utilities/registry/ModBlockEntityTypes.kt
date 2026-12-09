package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.registry.AaronBlockEntityTypeRegistry
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.*
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.*
import dev.aaronhowser.mods.excessive_utilities.block_entity.mill.*
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.EnergyTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.FluidTransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ItemTransferNodeBlockEntity
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister

object ModBlockEntityTypes : AaronBlockEntityTypeRegistry() {

	val BLOCK_ENTITY_REGISTRY: DeferredRegister<BlockEntityType<*>> =
		DeferredRegister.create(
			BuiltInRegistries.BLOCK_ENTITY_TYPE,
			ExcessiveUtilities.MOD_ID
		)

	override fun getBlockEntityRegistry(): DeferredRegister<BlockEntityType<*>> = BLOCK_ENTITY_REGISTRY

	val MAGNUM_TORCH: DeferredHolder<BlockEntityType<*>, BlockEntityType<MagnumTorchBlockEntity>> =
		register("magnum_torch", ::MagnumTorchBlockEntity, ModBlocks.MAGNUM_TORCH)
	val CHANDELIER: DeferredHolder<BlockEntityType<*>, BlockEntityType<ChandelierBlockEntity>> =
		register("chandelier", ::ChandelierBlockEntity, ModBlocks.CHANDELIER)
	val PEACEFUL_TABLE: DeferredHolder<BlockEntityType<*>, BlockEntityType<PeacefulTableBlockEntity>> =
		register("peaceful_table", ::PeacefulTableBlockEntity, ModBlocks.PEACEFUL_TABLE)
	val WIRELESS_FE_BATTERY: DeferredHolder<BlockEntityType<*>, BlockEntityType<WirelessFeBatteryBlockEntity>> =
		register("wireless_fe_battery", ::WirelessFeBatteryBlockEntity, ModBlocks.WIRELESS_FE_BATTERY)
	val WIRELESS_FE_TRANSMITTER: DeferredHolder<BlockEntityType<*>, BlockEntityType<WirelessFeTransmitterBlockEntity>> =
		register("wireless_fe_transmitter", ::WirelessFeTransmitterBlockEntity, ModBlocks.WIRELESS_FE_TRANSMITTER)
	val ENCHANTER: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnchanterBlockEntity>> =
		register("enchanter", ::EnchanterBlockEntity, ModBlocks.ENCHANTER)
	val CRUSHER: DeferredHolder<BlockEntityType<*>, BlockEntityType<CrusherBlockEntity>> =
		register("crusher", ::CrusherBlockEntity, ModBlocks.CRUSHER)
	val SLIGHTLY_LARGER_CHEST: DeferredHolder<BlockEntityType<*>, BlockEntityType<SlightlyLargerChestBlockEntity>> =
		register("slightly_larger_chest", ::SlightlyLargerChestBlockEntity, ModBlocks.SLIGHTLY_LARGER_CHEST)
	val MINI_CHEST: DeferredHolder<BlockEntityType<*>, BlockEntityType<MiniChestBlockEntity>> =
		register("mini_chest", ::MiniChestBlockEntity, ModBlocks.MINI_CHEST)
	val MECHANICAL_MINER: DeferredHolder<BlockEntityType<*>, BlockEntityType<MechanicalMinerBlockEntity>> =
		register("mechanical_miner", ::MechanicalMinerBlockEntity, ModBlocks.MECHANICAL_MINER)
	val MECHANICAL_USER: DeferredHolder<BlockEntityType<*>, BlockEntityType<MechanicalUserBlockEntity>> =
		register("mechanical_user", ::MechanicalUserBlockEntity, ModBlocks.MECHANICAL_USER)
	val RESONATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<ResonatorBlockEntity>> =
		register("resonator", ::ResonatorBlockEntity, ModBlocks.RESONATOR)
	val TRASH_CAN: DeferredHolder<BlockEntityType<*>, BlockEntityType<TrashCanBlockEntity>> =
		register("trash_can", ::TrashCanBlockEntity, ModBlocks.TRASH_CAN, ModBlocks.TRASH_CAN_CHEST)
	val FLUID_TRASH_CAN: DeferredHolder<BlockEntityType<*>, BlockEntityType<FluidTrashCanBlockEntity>> =
		register("fluid_trash_can", ::FluidTrashCanBlockEntity, ModBlocks.TRASH_CAN_FLUID)
	val ENERGY_TRASH_CAN: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnergyTrashCanBlockEntity>> =
		register("energy_trash_can", ::EnergyTrashCanBlockEntity, ModBlocks.TRASH_CAN_ENERGY)
	val ENDER_QUARRY: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnderQuarryBlockEntity>> =
		register("ender_quarry", ::EnderQuarryBlockEntity, ModBlocks.ENDER_QUARRY)
	val FILING_CABINET: DeferredHolder<BlockEntityType<*>, BlockEntityType<FilingCabinetBlockEntity>> =
		register("filing_cabinet", ::FilingCabinetBlockEntity, ModBlocks.FILING_CABINET, ModBlocks.ADVANCED_FILING_CABINET)
	val QUANTUM_QUARRY: DeferredHolder<BlockEntityType<*>, BlockEntityType<QuantumQuarryBlockEntity>> =
		register("quantum_quarry", ::QuantumQuarryBlockEntity, ModBlocks.QUANTUM_QUARRY)
	val QUANTUM_QUARRY_ACTUATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<QuantumQuarryActuatorBlockEntity>> =
		register("quantum_quarry_actuator", ::QuantumQuarryActuatorBlockEntity, ModBlocks.QUANTUM_QUARRY_ACTUATOR)
	val SOUND_MUFFLER: DeferredHolder<BlockEntityType<*>, BlockEntityType<SoundMufflerBlockEntity>> =
		register("sound_muffler", ::SoundMufflerBlockEntity, ModBlocks.SOUND_MUFFLER)
	val QED: DeferredHolder<BlockEntityType<*>, BlockEntityType<QedBlockEntity>> =
		register("qed", ::QedBlockEntity, ModBlocks.QED)
	val FURNACE: DeferredHolder<BlockEntityType<*>, BlockEntityType<EUFurnaceBlockEntity>> =
		register("furnace", ::EUFurnaceBlockEntity, ModBlocks.FURNACE)
	val MAGICAL_SNOW_GLOBE: DeferredHolder<BlockEntityType<*>, BlockEntityType<MagicalSnowGlobeBlockEntity>> =
		register("magical_snow_globe", ::MagicalSnowGlobeBlockEntity, ModBlocks.MAGICAL_SNOW_GLOBE)
	val RESTURBED_MOB_SPAWNER: DeferredHolder<BlockEntityType<*>, BlockEntityType<ResturbedMobSpawnerBlockEntity>> =
		register("resturbed_mob_spawner", ::ResturbedMobSpawnerBlockEntity, ModBlocks.RESTURBED_MOB_SPAWNER)
	val ENDER_PORCUPINE: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnderPorcupineBlockEntity>> =
		register("ender_porcupine", ::EnderPorcupineBlockEntity, ModBlocks.ENDER_PORCUPINE)
	val ENDER_COLLECTOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnderCollectorBlockEntity>> =
		register("ender_collector", ::EnderCollectorBlockEntity, ModBlocks.ENDER_COLLECTOR)
	val LAST_MILLENNIUM_PORTAL: DeferredHolder<BlockEntityType<*>, BlockEntityType<LastMillenniumPortalBlockEntity>> =
		register("last_millennium_portal", ::LastMillenniumPortalBlockEntity, ModBlocks.LAST_MILLENNIUM_PORTAL)

	val SPIKE: DeferredHolder<BlockEntityType<*>, BlockEntityType<SpikeBlockEntity>> =
		register(
			"spike",
			::SpikeBlockEntity,
			ModBlocks.WOODEN_SPIKE,
			ModBlocks.STONE_SPIKE,
			ModBlocks.IRON_SPIKE,
			ModBlocks.GOLDEN_SPIKE,
			ModBlocks.DIAMOND_SPIKE,
			ModBlocks.NETHERITE_SPIKE,
			ModBlocks.CREATIVE_SPIKE
		)

	val ENDER_QUARRY_UPGRADE: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnderQuarryUpgradeBlockEntity>> =
		register(
			"ender_quarry_upgrade",
			::EnderQuarryUpgradeBlockEntity,
			ModBlocks.ENDER_QUARRY_UPGRADE_BASE,
			ModBlocks.ENDER_QUARRY_FORTUNE_UPGRADE,
			ModBlocks.ENDER_QUARRY_FORTUNE_TWO_UPGRADE,
			ModBlocks.ENDER_QUARRY_FORTUNE_THREE_UPGRADE,
			ModBlocks.ENDER_QUARRY_SILK_TOUCH_UPGRADE,
			ModBlocks.ENDER_QUARRY_SPEED_UPGRADE,
			ModBlocks.ENDER_QUARRY_SPEED_TWO_UPGRADE,
			ModBlocks.ENDER_QUARRY_SPEED_THREE_UPGRADE,
			ModBlocks.ENDER_QUARRY_WORLD_HOLE_UPGRADE
		)

	val MANUAL_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<ManualMillBlockEntity>> =
		register("manual_mill", ::ManualMillBlockEntity, ModBlocks.MANUAL_MILL)
	val WIND_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<WindMillBlockEntity>> =
		register("wind_mill", ::WindMillBlockEntity, ModBlocks.WIND_MILL)
	val GP_PANEL: DeferredHolder<BlockEntityType<*>, BlockEntityType<GpPanelBlockEntity>> =
		register("gp_panel", ::GpPanelBlockEntity, ModBlocks.SOLAR_PANEL, ModBlocks.LUNAR_PANEL)
	val LAVA_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<LavaMillBlockEntity>> =
		register("lava_mill", ::LavaMillBlockEntity, ModBlocks.LAVA_MILL)
	val FIRE_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<FireMillBlockEntity>> =
		register("fire_mill", ::FireMillBlockEntity, ModBlocks.FIRE_MILL)
	val WATER_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<WaterMillBlockEntity>> =
		register("water_mill", ::WaterMillBlockEntity, ModBlocks.WATER_MILL)
	val DRAGON_EGG_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<DragonEggMillBlockEntity>> =
		register("dragon_egg_mill", ::DragonEggMillBlockEntity, ModBlocks.DRAGON_EGG_MILL)
	val CREATIVE_MILL: DeferredHolder<BlockEntityType<*>, BlockEntityType<CreativeMillBlockEntity>> =
		register("creative_mill", ::CreativeMillBlockEntity, ModBlocks.CREATIVE_MILL)

	val DRUM: DeferredHolder<BlockEntityType<*>, BlockEntityType<DrumBlockEntity>> =
		register(
			"drum",
			::DrumBlockEntity,
			ModBlocks.STONE_DRUM,
			ModBlocks.IRON_DRUM,
			ModBlocks.REINFORCED_LARGE_DRUM,
			ModBlocks.DEMONICALLY_GARGANTUAN_DRUM,
			ModBlocks.BEDROCKIUM_DRUM,
			ModBlocks.CREATIVE_DRUM
		)

	val SURVIVALIST_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<FurnaceFuelGeneratorBlockEntity>> =
		register("survivalist_generator", FurnaceFuelGeneratorBlockEntity::survival, ModBlocks.SURVIVALIST_GENERATOR)
	val FURNACE_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<FurnaceFuelGeneratorBlockEntity>> =
		register("furnace_generator", FurnaceFuelGeneratorBlockEntity::furnace, ModBlocks.FURNACE_GENERATOR)
	val OVERCLOCKED_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<FurnaceFuelGeneratorBlockEntity>> =
		register("overclocked_generator", FurnaceFuelGeneratorBlockEntity::overclocked, ModBlocks.OVERCLOCKED_GENERATOR)
	val ENDER_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> =
		register("ender_generator", SingleInputDataDrivenGeneratorBlockEntity::ender, ModBlocks.ENDER_GENERATOR)
	val EXPLOSIVE_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> =
		register("explosive_generator", SingleInputDataDrivenGeneratorBlockEntity::explosive, ModBlocks.EXPLOSIVE_GENERATOR)
	val PINK_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> =
		register("pink_generator", SingleInputDataDrivenGeneratorBlockEntity::pink, ModBlocks.PINK_GENERATOR)
	val NETHER_STAR_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<NetherStarGeneratorBlockEntity>> =
		register("nether_star_generator", ::NetherStarGeneratorBlockEntity, ModBlocks.NETHER_STAR_GENERATOR)
	val FROSTY_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> =
		register("frosty_generator", SingleInputDataDrivenGeneratorBlockEntity::frosty, ModBlocks.FROSTY_GENERATOR)
	val HALITOSIS_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<SingleInputDataDrivenGeneratorBlockEntity>> =
		register("halitosis_generator", SingleInputDataDrivenGeneratorBlockEntity::halitosis, ModBlocks.HALITOSIS_GENERATOR)
	val DEATH_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<DeathGeneratorBlockEntity>> =
		register("death_generator", ::DeathGeneratorBlockEntity, ModBlocks.DEATH_GENERATOR)
	val CULINARY_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<CulinaryGeneratorBlockEntity>> =
		register("culinary_generator", ::CulinaryGeneratorBlockEntity, ModBlocks.CULINARY_GENERATOR)
	val MAGMATIC_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<MagmaticGeneratorBlockEntity>> =
		register("magmatic_generator", ::MagmaticGeneratorBlockEntity, ModBlocks.MAGMATIC_GENERATOR)
	val POTION_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<PotionGeneratorBlockEntity>> =
		register("potion_generator", ::PotionGeneratorBlockEntity, ModBlocks.POTION_GENERATOR)
	val DISENCHANTMENT_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<DisenchantmentGeneratorBlockEntity>> =
		register("disenchantment_generator", ::DisenchantmentGeneratorBlockEntity, ModBlocks.DISENCHANTMENT_GENERATOR)
	val SLIMY_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<ItemAndFluidInputDataDrivenGeneratorBlockEntity>> =
		register("slimy_generator", ItemAndFluidInputDataDrivenGeneratorBlockEntity::slimy, ModBlocks.SLIMY_GENERATOR)
	val HEATED_REDSTONE_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<ItemAndFluidInputDataDrivenGeneratorBlockEntity>> =
		register("heated_redstone_generator", ItemAndFluidInputDataDrivenGeneratorBlockEntity::heatedRedstone, ModBlocks.HEATED_REDSTONE_GENERATOR)
	val RAINBOW_GENERATOR: DeferredHolder<BlockEntityType<*>, BlockEntityType<RainbowGeneratorBlockEntity>> =
		register("rainbow_generator", ::RainbowGeneratorBlockEntity, ModBlocks.RAINBOW_GENERATOR)

	val CREATIVE_HARVEST: DeferredHolder<BlockEntityType<*>, BlockEntityType<CreativeHarvestBlockEntity>> =
		register("creative_harvest", ::CreativeHarvestBlockEntity, ModBlocks.CREATIVE_HARVEST)
	val CREATIVE_ENERGY_SOURCE: DeferredHolder<BlockEntityType<*>, BlockEntityType<CreativeEnergySourceBlockEntity>> =
		register("creative_energy_source", ::CreativeEnergySourceBlockEntity, ModBlocks.CREATIVE_ENERGY_SOURCE)
	val CREATIVE_CHEST: DeferredHolder<BlockEntityType<*>, BlockEntityType<CreativeChestBlockEntity>> =
		register("creative_chest", ::CreativeChestBlockEntity, ModBlocks.CREATIVE_CHEST)

	val ITEM_TRANSFER_NODE: DeferredHolder<BlockEntityType<*>, BlockEntityType<ItemTransferNodeBlockEntity>> =
		register("item_transfer_node", ::ItemTransferNodeBlockEntity, ModBlocks.ITEM_TRANSFER_NODE, ModBlocks.ITEM_RETRIEVAL_NODE)
	val FLUID_TRANSFER_NODE: DeferredHolder<BlockEntityType<*>, BlockEntityType<FluidTransferNodeBlockEntity>> =
		register("fluid_transfer_node", ::FluidTransferNodeBlockEntity, ModBlocks.FLUID_TRANSFER_NODE, ModBlocks.FLUID_RETRIEVAL_NODE)
	val ENERGY_TRANSFER_NODE: DeferredHolder<BlockEntityType<*>, BlockEntityType<EnergyTransferNodeBlockEntity>> =
		register("energy_transfer_node", ::EnergyTransferNodeBlockEntity, ModBlocks.ENERGY_TRANSFER_NODE, ModBlocks.ENERGY_RETRIEVAL_NODE)

}