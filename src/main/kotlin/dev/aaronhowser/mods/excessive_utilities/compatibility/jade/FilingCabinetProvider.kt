package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import net.minecraft.ChatFormatting
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig
import java.util.Locale

object FilingCabinetProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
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
		val capacityStr = String.format(Locale.ROOT, "%,d", capacity)

		val itemIdStr = data.getString("ItemId")
		val item = if (itemIdStr.isNotEmpty()) {
			val itemId = ResourceLocation.tryParse(itemIdStr)
			if (itemId == null) null else BuiltInRegistries.ITEM.getOptional(itemId).orElse(null)
		} else {
			null
		}

		if (item != null && count > 0) {
			tooltip.add(
				Component.translatable(
					"jade.excessive_utilities.filing_cabinet.stored",
					item.description,
					String.format(Locale.ROOT, "%,d", count),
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