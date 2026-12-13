package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isFluid
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.tags.FluidTags
import net.minecraft.world.level.block.state.BlockState

class LavaMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.LAVA_MILL.get(), pos, blockState) {

	private val horizontalNeighbors: Array<BlockPos> = arrayOf(
		worldPosition.north(),
		worldPosition.east(),
		worldPosition.south(),
		worldPosition.west()
	)

	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0

		for (neighborPos in horizontalNeighbors) {
			if (level.getFluidState(neighborPos).isFluid(FluidTags.LAVA)) {
				return ServerConfig.CONFIG.lavaMillGeneration.get()
			}
		}

		return 0.0
	}

}