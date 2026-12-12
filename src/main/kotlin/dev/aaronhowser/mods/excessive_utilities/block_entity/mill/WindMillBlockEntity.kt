package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.util.Mth
import net.minecraft.world.level.block.state.BlockState
import kotlin.math.sin

class WindMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.WIND_MILL.get(), pos, blockState) {

	private val northPos: BlockPos = worldPosition.north()
	private val southPos: BlockPos = worldPosition.south()

	override fun getGpGeneration(): Double {
		val level = level ?: return 0.0
		if (!level.isEmptyBlock(northPos) || !level.isEmptyBlock(southPos)) return 0.0

		val time = level.gameTime

		val base = 0.5
		val bonus = sin(time * (2 * Mth.PI) / 6000.0) + 1.0 // Slowly oscillating bonus between 0 and 2 over a 5-minute period
		val weatherBonus = (if (level.isRaining) 1.0 else 0.0) + (if (level.isThundering) 2.0 else 0.0)

		return base + bonus + weatherBonus
	}

}