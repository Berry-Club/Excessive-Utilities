package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.excessive_utilities.block.GpPanelBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.state.BlockState

class GpPanelBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.GP_PANEL.get(), pos, blockState) {

	private val abovePos: BlockPos = worldPosition.above()

	var requiresDay: Boolean = (blockState.block as? GpPanelBlock)?.requiresDay ?: true

	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0
		if (!level.dimensionType().hasSkyLight()) return 0.0

		val dayRequired = (blockState.block as? GpPanelBlock)?.requiresDay ?: requiresDay
		if (requiresDay != dayRequired) {
			requiresDay = dayRequired
		}

		val amount = if (dayRequired) {
			ServerConfig.CONFIG.solarPanelGeneration.get()
		} else {
			ServerConfig.CONFIG.lunarPanelGeneration.get()
		}

		val canSeeSky = level.canSeeSky(abovePos)
		val isProducing = canSeeSky && dayRequired == level.isDay

		if (!isProducing) return 0.0
		return if (level.isRaining) amount * 0.95 else amount
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		tag.putBoolean(REQUIRES_DAY_NBT, (blockState.block as? GpPanelBlock)?.requiresDay ?: requiresDay)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		requiresDay = (blockState.block as? GpPanelBlock)?.requiresDay
			?: if (tag.contains(REQUIRES_DAY_NBT)) tag.getBoolean(REQUIRES_DAY_NBT) else requiresDay
	}

	companion object {
		const val REQUIRES_DAY_NBT = "RequiresDay"
	}

}