package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isServerSide
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult

class FilingCabinetBlock : Block(Properties.ofFullCopy(Blocks.IRON_BLOCK)), EntityBlock {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(FACING, context.horizontalDirection.opposite)
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
		return FilingCabinetBlockEntity(pos, state)
	}

	override fun onRemove(state: BlockState, level: Level, pos: BlockPos, newState: BlockState, movedByPiston: Boolean) {
		if (!state.isBlock(newState.block)) {
			val be = level.getBlockEntity(pos)
			if (be is FilingCabinetBlockEntity) {
				be.dropAllItems()
			}
		}

		super.onRemove(state, level, pos, newState, movedByPiston)
	}

	override fun useWithoutItem(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hitResult: BlockHitResult
	): InteractionResult {
		if (level.isServerSide) {
			val blockEntity = level.getBlockEntity(pos)

			if (blockEntity is FilingCabinetBlockEntity) {
				val count = blockEntity.getItemCount()
				val capacityStr = "%,d".format(java.util.Locale.ROOT, blockEntity.getMaxAmount())
				val storedItem = blockEntity.getStoredItem()

				val message = if (storedItem != null && count > 0) {
					ModMenuLang.FILING_CABINET_STATUS_STORED.toComponent(
						storedItem.description,
						"%,d".format(java.util.Locale.ROOT, count),
						capacityStr
					)
				} else {
					ModMenuLang.FILING_CABINET_STATUS_EMPTY.toComponent(capacityStr)
				}

				player.displayClientMessage(message, true)
			}
		}

		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
	}

}