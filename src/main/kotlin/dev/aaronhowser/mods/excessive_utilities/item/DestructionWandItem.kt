package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.block_walker.BlockWalker
import dev.aaronhowser.mods.aaron.block_walker.WalkType
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isClientSide
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.LevelEvent
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.event.level.BlockEvent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DestructionWandItem(properties: Properties) : Item(properties) {

	companion object {
		fun propertiesWithVolume(volume: Int): Properties {
			return Properties()
				.stacksTo(1)
				.component(ModDataComponents.AMOUNT_BLOCKS, volume)
		}

		private val activePlayers: MutableSet<UUID> = ConcurrentHashMap.newKeySet()

		fun handleBreakBlockEvent(event: BlockEvent.BreakEvent) {
			val player = event.player
			if (player.isClientSide || player !is ServerPlayer) return
			if (player.uuid in activePlayers) return

			val brokenState = event.state
			val usedStack = player.mainHandItem

			if (!player.hasInfiniteMaterials() &&
				brokenState.requiresCorrectToolForDrops()
				&& !usedStack.isCorrectToolForDrops(brokenState)
			) return

			var wandStack = ItemStack.EMPTY
			if (usedStack.item is DestructionWandItem) {
				wandStack = usedStack
			} else if (player.offhandItem.item is DestructionWandItem) {
				wandStack = player.offhandItem
			}

			if (wandStack.isEmpty) return

			val amount = wandStack.get(ModDataComponents.AMOUNT_BLOCKS) ?: return
			if (amount <= 0) return

			val hitResult = player.pick(
				player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE),
				1f,
				false
			)

			val blockPos = event.pos
			if (hitResult !is BlockHitResult || hitResult.type != HitResult.Type.BLOCK || hitResult.blockPos != blockPos) {
				return
			}

			val level = player.level()
			val face = if (player.isSecondaryUseActive) null else hitResult.direction

			val positions = getPositions(level, blockPos, brokenState.block, face, amount)
				.filter { it != blockPos }
			if (positions.isEmpty()) return

			breakBlocks(positions, level, player)
		}

		private fun breakBlocks(positions: List<BlockPos>, level: Level, player: ServerPlayer) {
			activePlayers.add(player.uuid)
			try {
				val initialTool = player.mainHandItem
				val hadToolBefore = !initialTool.isEmpty

				for (pos in positions) {
					if (!level.mayInteract(player, pos)) continue
					if (level.getBlockEntity(pos) != null) continue

					val stateThere = level.getBlockState(pos)
					if (stateThere.isAir) continue
					if (stateThere.getDestroySpeed(level, pos) < 0f && !player.isCreative) continue

					if (!player.hasInfiniteMaterials()) {
						val currentTool = player.mainHandItem
						if (hadToolBefore && currentTool.isEmpty) break
						if (stateThere.requiresCorrectToolForDrops() && !currentTool.isCorrectToolForDrops(stateThere)) break
					}

					if (player.gameMode.destroyBlock(pos)) {
						level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(stateThere))
					}
				}
			} finally {
				activePlayers.remove(player.uuid)
			}
		}

		fun getPositions(
			level: Level,
			startPos: BlockPos,
			originalBlock: Block,
			face: Direction?,
			maxCount: Int
		): List<BlockPos> {
			if (maxCount <= 0) return emptyList()

			val searchDirections =
				if (face == null) {
					WalkType.ALL_SURROUNDING.neighborOffsets
				} else {
					when (face.axis) {
						Direction.Axis.Y -> listOf(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
						Direction.Axis.X -> listOf(Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH)
						else -> listOf(Direction.UP, Direction.DOWN, Direction.EAST, Direction.WEST)
					}.map(Direction::getNormal)
				}

			val walker = BlockWalker
				.Builder(level)
				.searchOffsets(searchDirections)
				.startPos(startPos)
				.filter { _, _, state -> state.isBlock(originalBlock) }
				.maxTotalBlocks(maxCount.coerceAtMost(Int.MAX_VALUE / 2) * 2)
				.build()

			val positions = walker
				.locateAllImmediately()
				.asSequence()
				.map { it.block.pos }
				.sortedBy { it.distSqr(startPos) }
				.take(maxCount)
				.toList()

			return positions
		}
	}

}