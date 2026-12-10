package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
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

object GpSourceProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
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