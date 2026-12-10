package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.DrumBlockEntity
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig

object DrumProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("drum")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val be = accessor.blockEntity as? DrumBlockEntity ?: return
		data.putBoolean("Creative", be.isCreativeDrum && !be.tank.fluid.isEmpty)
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