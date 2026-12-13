package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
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

object GpDrainProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("gp_drain")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val be = accessor.blockEntity as? GpDrainBlockEntity ?: return
		if (be is ResonatorBlockEntity || be is GeneratorBlockEntity) return

		val gpUsage = be.getGpUsage()
		if (gpUsage > 0.0) {
			data.putDouble("GpUsage", gpUsage)
			val serverLevel = be.level as? ServerLevel ?: accessor.level as? ServerLevel
			val owner = be.ownerUuid
			val isOverloaded = serverLevel != null && owner != null && GridPowerHandler.get(serverLevel).isOverloaded(owner)
			data.putBoolean("Overloaded", isOverloaded)
		}
	}

	override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
		val be = accessor.blockEntity
		if (be is ResonatorBlockEntity || be is GeneratorBlockEntity) return

		val data = accessor.serverData
		if (!data.contains("GpUsage")) return

		val gpUsage = data.getDouble("GpUsage")
		if (gpUsage <= 0.0) return

		if (data.getBoolean("Overloaded")) {
			tooltip.add(
				Component.translatable(ModMenuLang.JADE_GP_OVERLOADED)
					.withStyle(ChatFormatting.RED)
			)
		}

		tooltip.add(
			Component.translatable(
				ModMenuLang.JADE_GP_USAGE,
				ClientGridPower.format(gpUsage)
			).withStyle(ChatFormatting.LIGHT_PURPLE)
		)
	}
}