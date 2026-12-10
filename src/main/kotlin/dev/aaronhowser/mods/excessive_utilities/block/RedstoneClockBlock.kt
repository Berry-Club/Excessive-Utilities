package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.SignalGetter
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty

class RedstoneClockBlock : Block(Properties.ofFullCopy(Blocks.STONE)) {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(POWERED, false)
				.setValue(ENABLED, false)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(POWERED, ENABLED)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(POWERED, context.level.hasNeighborSignal(context.clickedPos))
	}

	override fun isSignalSource(state: BlockState): Boolean = true
	override fun shouldCheckWeakPower(state: BlockState, level: SignalGetter, pos: BlockPos, side: Direction): Boolean = false

	override fun getSignal(state: BlockState, level: BlockGetter, pos: BlockPos, direction: Direction): Int {
		val isDisabledByRedstone = state.getValue(POWERED)
		if (isDisabledByRedstone) return 0

		val enabled = state.getValue(ENABLED)
		return if (enabled) 15 else 0
	}

	override fun neighborChanged(state: BlockState, level: Level, pos: BlockPos, neighborBlock: Block, neighborPos: BlockPos, movedByPiston: Boolean) {
		if (level !is ServerLevel) return
		// Ignore feedback from components powered by the current pulse.
		if (state.getValue(ENABLED)) return

		val wasPowered = state.getValue(POWERED)
		val shouldBePowered = level.hasNeighborSignal(pos)

		if (wasPowered != shouldBePowered) {
			val updated = state
				.setValue(POWERED, shouldBePowered)
				.setValue(ENABLED, false)
			level.setBlockAndUpdate(pos, updated)
		}

		if (!shouldBePowered && (wasPowered || !level.blockTicks.hasScheduledTick(pos, this))) {
			level.scheduleTick(pos, this, 1)
		}
	}

	override fun onPlace(state: BlockState, level: Level, pos: BlockPos, oldState: BlockState, movedByPiston: Boolean) {
		if (level is ServerLevel && !state.isBlock(oldState.block) && !state.getValue(POWERED)) {
			level.scheduleTick(pos, this, 1)
		}
	}

	override fun tick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		val isDisabledByRedstone = state.getValue(POWERED)
		if (isDisabledByRedstone) {
			if (state.getValue(ENABLED)) {
				level.setBlockAndUpdate(pos, state.setValue(ENABLED, false))
			}
			return
		}

		val enabled = state.getValue(ENABLED)
		if (enabled) {
			level.scheduleTick(pos, this, 19)
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, false))
		} else if (level.hasNeighborSignal(pos)) {
			level.setBlockAndUpdate(pos, state.setValue(POWERED, true))
		} else {
			level.setBlockAndUpdate(pos, state.setValue(ENABLED, true))
			level.scheduleTick(pos, this, 1)
		}
	}

	companion object {
		val POWERED: BooleanProperty = BlockStateProperties.POWERED
		val ENABLED: BooleanProperty = BlockStateProperties.ENABLED
	}

}