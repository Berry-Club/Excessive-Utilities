package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isFluid
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.tags.FluidTags
import net.minecraft.world.level.block.state.BlockState

class WaterMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.WATER_MILL.get(), pos, blockState) {

	private val horizontalNeighbors: Array<BlockPos> = arrayOf(
		worldPosition.north(),
		worldPosition.east(),
		worldPosition.south(),
		worldPosition.west()
	)

	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0

		var amountTouchingWater = 0
		for (neighborPos in horizontalNeighbors) {
			val fluidStateThere = level.getFluidState(neighborPos)
			if (fluidStateThere.isFluid(FluidTags.WATER) && !fluidStateThere.isSource) {
				amountTouchingWater++
			}
		}

		return amountTouchingWater * ServerConfig.CONFIG.waterMillGenerationPerSide.get()
	}

}