package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ping

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.random
import dev.aaronhowser.mods.excessive_utilities.block.TransferNodeBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

class BreadthFirstTransferNodePing(
	homePos: BlockPos,
	homePlacedOnDirection: Direction
) : TransferNodePing(homePos, homePlacedOnDirection) {

	override val searchMode: SearchMode = SearchMode.BREADTH_FIRST

	private val positionsToVisit = ArrayDeque<PositionToVisit>()
	private val visitedPositions = mutableSetOf(homePos)
	private val parentByPos = mutableMapOf<BlockPos, BlockPos>()

	override fun reset() {
		super.reset()
		positionsToVisit.clear()
		visitedPositions.clear()
		visitedPositions.add(homePos)
		parentByPos.clear()
	}

	override fun isCurrentPathValid(level: Level): Boolean {
		return isChainValid(level, currentPingPos)
	}

	private fun isChainValid(level: Level, targetPos: BlockPos): Boolean {
		if (targetPos == homePos) {
			return level.isLoaded(homePos) && level.getBlockState(homePos).block is TransferNodeBlock
		}

		var child = targetPos
		var steps = 0
		val maxSteps = parentByPos.size + 1

		while (child != homePos) {
			if (steps++ > maxSteps) return false
			val parent = parentByPos[child] ?: return false
			if (!isEdgeTraversable(level, parent, child)) return false
			child = parent
		}

		return true
	}

	override fun march(level: Level) {
		if (currentPingPos != homePos) {
			validatePath(level)
		}

		val currentVersion = getTopologyVersion(level)
		val directions = getMarchableDirections(level, directionBuffer)

		while (directions.isNotEmpty()) {
			val direction = directions.random(level.random)
			directions.remove(direction)
			val nextPos = currentPingPos.relative(direction)
			if (nextPos in visitedPositions) continue

			parentByPos[nextPos] = currentPingPos
			positionsToVisit.addLast(PositionToVisit(nextPos, direction.opposite, currentVersion))
			visitedPositions.add(nextPos)
		}

		while (positionsToVisit.isNotEmpty()) {
			val nextPosition = positionsToVisit.removeFirst()
			val latestVersion = getTopologyVersion(level)
			if (nextPosition.queuedVersion != latestVersion && !isChainValid(level, nextPosition.pos)) {
				continue
			}

			move(nextPosition.pos, nextPosition.cameFrom)
			lastValidatedVersion = latestVersion
			return
		}

		reset()
	}

	private data class PositionToVisit(
		val pos: BlockPos,
		val cameFrom: Direction,
		val queuedVersion: Long
	)
}