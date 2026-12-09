package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.DrumBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.FilingCabinetBlock
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block.QuantumQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.ResonatorBlock
import dev.aaronhowser.mods.excessive_utilities.block.base.GpSourceBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.DrumBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.handler.rainbow_generator.RainbowGeneratorHandler
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.IWailaClientRegistration
import snownee.jade.api.IWailaCommonRegistration
import snownee.jade.api.IWailaPlugin
import snownee.jade.api.WailaPlugin
import snownee.jade.api.config.IPluginConfig

@WailaPlugin
class ModJadePlugin : IWailaPlugin {

	override fun register(registration: IWailaCommonRegistration) {
		registration.registerBlockDataProvider(EnderQuarryProvider, EnderQuarryBlockEntity::class.java)
		registration.registerBlockDataProvider(QuantumQuarryProvider, QuantumQuarryBlockEntity::class.java)
		registration.registerBlockDataProvider(GeneratorProvider, GeneratorBlockEntity::class.java)
		registration.registerBlockDataProvider(ResonatorProvider, ResonatorBlockEntity::class.java)
		registration.registerBlockDataProvider(GpSourceProvider, GpSourceBlockEntity::class.java)
		registration.registerBlockDataProvider(FilingCabinetProvider, FilingCabinetBlockEntity::class.java)
		registration.registerBlockDataProvider(DrumProvider, DrumBlockEntity::class.java)
	}

	override fun registerClient(registration: IWailaClientRegistration) {
		registration.registerBlockComponent(EnderQuarryProvider, EnderQuarryBlock::class.java)
		registration.registerBlockComponent(QuantumQuarryProvider, QuantumQuarryBlock::class.java)
		registration.registerBlockComponent(GeneratorProvider, GeneratorBlock::class.java)
		registration.registerBlockComponent(ResonatorProvider, ResonatorBlock::class.java)
		registration.registerBlockComponent(GpSourceProvider, GpSourceBlock::class.java)
		registration.registerBlockComponent(FilingCabinetProvider, FilingCabinetBlock::class.java)
		registration.registerBlockComponent(DrumProvider, DrumBlock::class.java)
	}

	private object EnderQuarryProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("ender_quarry")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? EnderQuarryBlockEntity ?: return
			data.putString("Status", be.lastStatusReason.id)
			data.putInt("Buffered", be.getBufferedItemCount())

			val target = be.targetPos
			if (target != null) {
				data.putBoolean("HasTarget", true)
				data.putInt("TargetX", target.x)
				data.putInt("TargetY", target.y)
				data.putInt("TargetZ", target.z)
			}

			val upgrades = be.getUpgrades()
			if (upgrades.isNotEmpty()) {
				val names = upgrades.joinToString(", ") { upgrade ->
					upgrade.id.lowercase().split('_').joinToString(" ") { part ->
						part.replaceFirstChar(Char::uppercase)
					}
				}
				data.putString("Upgrades", names)
			}
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("Status")) return

			val statusId = data.getString("Status")
			val color = when (statusId) {
				EnderQuarryBlockEntity.StatusReason.ACTIVE.id -> ChatFormatting.GREEN
				EnderQuarryBlockEntity.StatusReason.STALLED_OUTPUT.id -> ChatFormatting.RED
				EnderQuarryBlockEntity.StatusReason.FINISHED.id -> ChatFormatting.AQUA
				EnderQuarryBlockEntity.StatusReason.REDSTONE_PAUSED.id,
				EnderQuarryBlockEntity.StatusReason.LOW_ENERGY.id -> ChatFormatting.YELLOW
				else -> ChatFormatting.GRAY
			}
			tooltip.add(
				Component.translatable("jade.excessive_utilities.ender_quarry.status.$statusId").withStyle(color)
			)

			if (data.getBoolean("HasTarget")) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.ender_quarry.target",
						data.getInt("TargetX"),
						data.getInt("TargetY"),
						data.getInt("TargetZ")
					).withStyle(ChatFormatting.GRAY)
				)
			}

			val buffered = data.getInt("Buffered")
			if (buffered > 0) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.ender_quarry.buffered",
						String.format("%,d", buffered)
					).withStyle(ChatFormatting.RED)
				)
			}

			if (data.contains("Upgrades")) {
				val upgrades = data.getString("Upgrades")
				if (upgrades.isNotEmpty()) {
					tooltip.add(
						Component.translatable("jade.excessive_utilities.ender_quarry.upgrades", upgrades)
							.withStyle(ChatFormatting.LIGHT_PURPLE)
					)
				}
			}
		}
	}

	private object QuantumQuarryProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("quantum_quarry")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? QuantumQuarryBlockEntity ?: return
			val status = when {
				!be.hasAllActuators() -> "missing_actuators"
				be.isOutputStalled() -> "stalled_output"
				be.isRedstonePaused() -> "redstone_paused"
				be.getStoredEnergy() < ServerConfig.CONFIG.quantumQuarryFePerBlock.get() -> "low_energy"
				else -> "active"
			}
			data.putString("Status", status)
			data.putInt("BlocksBroken", be.getBlocksBroken())

			val biomeKey = be.getTargetBiomeKey()
			if (biomeKey != null) {
				data.putString("Biome", biomeKey.location().toString())
			}
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("Status")) return

			val status = data.getString("Status")
			val color = when (status) {
				"active" -> ChatFormatting.GREEN
				"missing_actuators", "stalled_output" -> ChatFormatting.RED
				else -> ChatFormatting.YELLOW
			}
			tooltip.add(
				Component.translatable("jade.excessive_utilities.quantum_quarry.status.$status").withStyle(color)
			)

			val mined = data.getInt("BlocksBroken")
			tooltip.add(
				Component.translatable(
					"jade.excessive_utilities.quantum_quarry.mined",
					String.format("%,d", mined)
				).withStyle(ChatFormatting.GRAY)
			)

			if (data.contains("Biome")) {
				val biomeId = ResourceLocation.tryParse(data.getString("Biome"))
				if (biomeId != null) {
					val biomeName = Component.translatable("biome.${biomeId.namespace}.${biomeId.path}")
					tooltip.add(
						Component.translatable("jade.excessive_utilities.quantum_quarry.biome", biomeName)
							.withStyle(ChatFormatting.AQUA)
					)
				}
			}
		}
	}

	private object GeneratorProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("generator")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? GeneratorBlockEntity ?: return
			data.putInt("FePerTick", be.getActiveFePerTick())
			data.putInt("BurnTime", be.getRemainingBurnTime())
			data.putDouble("GpUsage", be.getGpUsage())

			if (be is RainbowGeneratorBlockEntity) {
				data.putBoolean("IsRainbow", true)
				val level = be.level as? ServerLevel
				val owner = be.ownerUuid
				val required = GeneratorType.NON_RAINBOW.size
				val activeCount = if (level != null && owner != null) {
					val network = RainbowGeneratorHandler.get(level).getGeneratorNetwork(owner)
					network.getActiveGeneratorTypes().count { it in GeneratorType.NON_RAINBOW }
				} else {
					0
				}
				data.putInt("RainbowActive", activeCount)
				data.putInt("RainbowRequired", required)
			}
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("FePerTick")) return

			if (data.getBoolean("IsRainbow")) {
				val active = data.getInt("RainbowActive")
				val required = data.getInt("RainbowRequired")
				val color = if (active >= required) ChatFormatting.GREEN else ChatFormatting.YELLOW
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.generator.rainbow_network",
						active,
						required
					).withStyle(color)
				)
			}

			val fePerTick = data.getInt("FePerTick")
			if (fePerTick > 0) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.generator.generating",
						String.format("%,d", fePerTick)
					).withStyle(ChatFormatting.GOLD)
				)
			}

			val burnTime = data.getInt("BurnTime")
			if (burnTime > 0 && !data.getBoolean("IsRainbow")) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.generator.burn_time",
						String.format("%.1f", burnTime / 20.0)
					).withStyle(ChatFormatting.GRAY)
				)
			}

			val gpUsage = data.getDouble("GpUsage")
			if (gpUsage > 0.0) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.gp_usage",
						ClientGridPower.format(gpUsage)
					).withStyle(ChatFormatting.LIGHT_PURPLE)
				)
			}
		}
	}

	private object ResonatorProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("resonator")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? ResonatorBlockEntity ?: return
			data.putInt("Progress", be.getProgress())
			data.putInt("MaxProgress", ResonatorBlockEntity.CRAFT_TIME)
			data.putDouble("GpUsage", be.getGpUsage())
			data.putBoolean("Overloaded", be.isOverloaded())
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("MaxProgress")) return

			if (data.getBoolean("Overloaded")) {
				tooltip.add(
					Component.translatable("jade.excessive_utilities.gp_overloaded").withStyle(ChatFormatting.RED)
				)
			}

			val progress = data.getInt("Progress")
			val maxProgress = data.getInt("MaxProgress")
			if (progress > 0 && maxProgress > 0) {
				val percent = ((progress.toDouble() / maxProgress) * 100.0).toInt().coerceIn(0, 100)
				tooltip.add(
					Component.translatable("jade.excessive_utilities.progress", percent)
						.withStyle(ChatFormatting.AQUA)
				)
			}

			val gpUsage = data.getDouble("GpUsage")
			if (gpUsage > 0.0) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.gp_usage",
						ClientGridPower.format(gpUsage)
					).withStyle(ChatFormatting.LIGHT_PURPLE)
				)
			}
		}
	}

	private object GpSourceProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("gp_source")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? GpSourceBlockEntity ?: return
			data.putDouble("GpGen", be.getGpGeneration())
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("GpGen")) return

			val gpGen = data.getDouble("GpGen")
			tooltip.add(
				Component.translatable(
					"jade.excessive_utilities.gp_generation",
					ClientGridPower.format(gpGen)
				).withStyle(ChatFormatting.LIGHT_PURPLE)
			)
		}
	}

	private object FilingCabinetProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("filing_cabinet")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? FilingCabinetBlockEntity ?: return
			data.putInt("Count", be.getItemCount())
			data.putInt("Capacity", be.getMaxAmount())

			val item = be.getStoredItem()
			if (item != null) {
				data.putString("ItemId", BuiltInRegistries.ITEM.getKey(item).toString())
			}
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (!data.contains("Capacity")) return

			val count = data.getInt("Count")
			val capacity = data.getInt("Capacity")
			val capacityStr = String.format("%,d", capacity)

			val itemIdStr = data.getString("ItemId")
			val item = if (itemIdStr.isNotEmpty()) {
				ResourceLocation.tryParse(itemIdStr)?.let { BuiltInRegistries.ITEM.getOptional(it).orElse(null) }
			} else {
				null
			}

			if (item != null && count > 0) {
				tooltip.add(
					Component.translatable(
						"jade.excessive_utilities.filing_cabinet.stored",
						item.description,
						String.format("%,d", count),
						capacityStr
					).withStyle(ChatFormatting.GRAY)
				)
			} else {
				tooltip.add(
					Component.translatable("jade.excessive_utilities.filing_cabinet.empty", capacityStr)
						.withStyle(ChatFormatting.GRAY)
				)
			}
		}
	}

	private object DrumProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
		private val UID = ExcessiveUtilities.modResource("drum")

		override fun getUid(): ResourceLocation = UID

		override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
			val be = accessor.blockEntity as? DrumBlockEntity ?: return
			data.putBoolean("Creative", be.isCreativeDrum())
		}

		override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
			val data = accessor.serverData
			if (data.getBoolean("Creative")) {
				tooltip.add(
					Component.translatable("jade.excessive_utilities.drum.creative_infinite")
						.withStyle(ChatFormatting.LIGHT_PURPLE)
				)
			}
		}
	}

}
