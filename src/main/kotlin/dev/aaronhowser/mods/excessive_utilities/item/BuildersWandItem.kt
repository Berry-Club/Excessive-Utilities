package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.block_walker.BlockWalker
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getDefaultInstance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.neoforged.neoforge.common.util.BlockSnapshot
import net.neoforged.neoforge.event.EventHooks

class BuildersWandItem(properties: Properties) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val player = context.player ?: return InteractionResult.PASS
		if (!player.mayBuild()) return InteractionResult.FAIL

		val level = context.level
		val clickedPos = context.clickedPos
		val clickedState = level.getBlockState(clickedPos)
		if (clickedState.isAir) return InteractionResult.PASS

		val clickedFace = context.clickedFace
		val wandStack = context.itemInHand
		val volume = wandStack.get(ModDataComponents.AMOUNT_BLOCKS) ?: return InteractionResult.FAIL
		if (volume <= 0) return InteractionResult.FAIL

		val block = clickedState.block
		if (countMatchingBlocks(player, block) <= 0) return InteractionResult.FAIL

		val positions = getPositions(level, clickedPos, clickedState, clickedFace, volume)
		if (positions.isEmpty()) return InteractionResult.FAIL

		if (level !is ServerLevel) {
			val sampleStack = findMatchingSampleStack(player, block)
			if (sampleStack.isEmpty) return InteractionResult.FAIL

			val canPlaceAny = positions.any { pos ->
				canPreviewPlace(
					level,
					player,
					context.hand,
					sampleStack,
					block,
					pos,
					clickedPos,
					clickedFace,
					context.clickLocation
				)
			}

			return if (canPlaceAny) InteractionResult.sidedSuccess(true) else InteractionResult.FAIL
		}

		val creativeTemplate = if (player.hasInfiniteMaterials()) {
			findMatchingSampleStack(player, block)
		} else {
			ItemStack.EMPTY
		}

		var searchSlot = 0
		var success = false

		for (pos in positions) {
			if (!level.isInWorldBounds(pos) || !level.mayInteract(player, pos)) continue

			val stackToUse = if (player.hasInfiniteMaterials()) {
				if (creativeTemplate.isEmpty) break
				creativeTemplate.copy()
			} else {
				var found = ItemStack.EMPTY
				while (searchSlot < player.inventory.containerSize) {
					val stackThere = player.inventory.getItem(searchSlot)
					if (!stackThere.isEmpty && isMatchingBlockItem(stackThere.item, block)) {
						found = stackThere
						break
					}
					searchSlot++
				}
				if (found.isEmpty) break
				found
			}

			val blockItem = stackToUse.item as? BlockItem ?: continue
			val placeContext = createPlaceContext(
				level,
				player,
				context.hand,
				stackToUse,
				pos,
				clickedPos,
				clickedFace,
				context.clickLocation
			)

			if (!placeContext.replacingClickedOnBlock() || placeContext.clickedPos != pos) continue

			val previousCapture = level.captureBlockSnapshots
			val firstSnapshot = level.capturedBlockSnapshots.size
			val sample = stackToUse.copy()
			val placement = createPlaceContext(
				level, player, context.hand, sample, pos, clickedPos, clickedFace, context.clickLocation
			)
			try {
				val captured = level.capturedBlockSnapshots
				val snapshots = mutableListOf<BlockSnapshot>()
				var accepted = false
				try {
					level.captureBlockSnapshots = true
					val placed = try {
						blockItem.place(placement).consumesAction()
					} finally {
						// The outer use may already own snapshots. Neither event callbacks
						// nor rollback may append to the outer transaction.
						level.captureBlockSnapshots = false
						val own = captured.subList(firstSnapshot, captured.size)
						snapshots.addAll(own)
						own.clear()
					}
					accepted = placed && when {
						snapshots.size > 1 -> !EventHooks.onMultiBlockPlace(player, snapshots, clickedFace)
						snapshots.size == 1 -> !EventHooks.onBlockPlace(player, snapshots[0], clickedFace)
						else -> true
					}
				} finally {
					if (!accepted && snapshots.isNotEmpty()) {
						val previousRestore = level.restoringBlockSnapshots
						try {
							level.captureBlockSnapshots = false
							level.restoringBlockSnapshots = true
							for (snapshot in snapshots.asReversed()) {
								snapshot.restore(snapshot.flags or Block.UPDATE_CLIENTS)
							}
						} finally {
							level.restoringBlockSnapshots = previousRestore
						}
					}
				}
				if (!accepted) continue

				if (!player.hasInfiniteMaterials()) {
					stackToUse.count = sample.count
					stackToUse.applyComponents(sample.components)
				}
				// Match NeoForge's normal successful block-place notifications.
				for (snapshot in snapshots) {
					val at = snapshot.pos
					val old = snapshot.state
					val current = level.getBlockState(at)
					current.onPlace(level, at, old, false)
					level.markAndNotifyBlock(at, level.getChunkAt(at), old, current, snapshot.flags, 512)
				}
			} finally {
				level.captureBlockSnapshots = previousCapture
			}
			success = true
		}

		return if (success) InteractionResult.sidedSuccess(false) else InteractionResult.FAIL
	}

	companion object {
		fun propertiesWithVolume(volume: Int): Properties {
			return Properties()
				.stacksTo(1)
				.component(ModDataComponents.AMOUNT_BLOCKS, volume)
		}

		fun isMatchingBlockItem(item: Item, block: Block): Boolean {
			return item is BlockItem && item != Items.AIR && (item == block.asItem() || item.block == block)
		}

		fun countMatchingBlocks(player: Player, block: Block): Int {
			if (player.hasInfiniteMaterials()) return Int.MAX_VALUE

			var total = 0
			for (slot in 0 until player.inventory.containerSize) {
				val stackThere = player.inventory.getItem(slot)
				if (!stackThere.isEmpty && isMatchingBlockItem(stackThere.item, block)) {
					total += stackThere.count
				}
			}
			return total
		}

		fun findMatchingSampleStack(player: Player, block: Block): ItemStack {
			if (player.hasInfiniteMaterials()) {
				val defaultStack = block.getDefaultInstance()
				if (!defaultStack.isEmpty && isMatchingBlockItem(defaultStack.item, block)) {
					return defaultStack.copy()
				}
			}

			for (slot in 0 until player.inventory.containerSize) {
				val stackThere = player.inventory.getItem(slot)
				if (!stackThere.isEmpty && isMatchingBlockItem(stackThere.item, block)) {
					return stackThere.copyWithCount(1)
				}
			}

			return ItemStack.EMPTY
		}

		fun createPlaceContext(
			level: Level,
			player: Player,
			hand: InteractionHand,
			stack: ItemStack,
			pos: BlockPos,
			clickedPos: BlockPos,
			clickedFace: Direction,
			clickLocation: Vec3
		): BlockPlaceContext {
			val subHitOffset = clickLocation.subtract(Vec3.atLowerCornerOf(clickedPos))
			val hitLocation = Vec3.atLowerCornerOf(pos).add(subHitOffset)
			return BlockPlaceContext(
				level,
				player,
				hand,
				stack,
				BlockHitResult(hitLocation, clickedFace, pos, false)
			)
		}

		fun canPreviewPlace(
			level: Level,
			player: Player,
			hand: InteractionHand,
			sampleStack: ItemStack,
			block: Block,
			pos: BlockPos,
			clickedPos: BlockPos,
			clickedFace: Direction,
			clickLocation: Vec3
		): Boolean {
			if (!level.isInWorldBounds(pos) || !level.mayInteract(player, pos)) return false
			val placeContext = createPlaceContext(level, player, hand, sampleStack, pos, clickedPos, clickedFace, clickLocation)
			if (!placeContext.replacingClickedOnBlock() || placeContext.clickedPos != pos) return false
			val stateToPlace = block.getStateForPlacement(placeContext) ?: return false
			return stateToPlace.canSurvive(level, pos) && level.isUnobstructed(stateToPlace, pos, CollisionContext.of(player))
		}

		fun getPositions(
			level: Level,
			clickedBlockPos: BlockPos,
			clickedBlockState: BlockState,
			clickedFace: Direction,
			maxCount: Int
		): List<BlockPos> {
			if (maxCount <= 0) return emptyList()

			val searchDirections =
				when (clickedFace.axis) {
					Direction.Axis.Y -> listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
					Direction.Axis.X -> listOf(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH)
					else -> listOf(Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST)
				}

			val walker = BlockWalker
				.Builder(level)
				.searchOffsets(searchDirections.map(Direction::getNormal))
				.startPos(clickedBlockPos)
				.filter { level, pos, state ->
					val posAtFce = pos.relative(clickedFace)
					!level.isOutsideBuildHeight(posAtFce) && state.isBlock(clickedBlockState.block) && level.getBlockState(posAtFce).canBeReplaced()
				}
				.maxTotalBlocks(maxCount.coerceAtMost(Int.MAX_VALUE / 2) * 2)
				.build()

			val positions = walker
				.locateAllImmediately()
				.asSequence()
				.map { it.block.pos }
				.sortedBy { it.distSqr(clickedBlockPos) }
				.take(maxCount)
				.map { it.relative(clickedFace) }
				.toList()

			return positions
		}
	}

}