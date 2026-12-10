package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig

object ResonatorProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("resonator")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val be = accessor.blockEntity as? ResonatorBlockEntity ?: return
		data.putInt("Progress", be.getProgress())
		data.putInt("MaxProgress", ResonatorBlockEntity.CRAFT_TIME)
		data.putDouble("GpUsage", be.getGpUsage())
		data.putBoolean("Overloaded", be.isGridOverloaded())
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