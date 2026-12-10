package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.handler.rainbow_generator.RainbowGeneratorHandler
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig

object GeneratorProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("generator")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val be = accessor.blockEntity as? GeneratorBlockEntity ?: return
		data.putInt("FePerTick", be.generatedEnergyLastTick)
		data.putInt("BurnTime", be.remainingBurnTime)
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