package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ping

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.random
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

class DepthFirstTransferNodePing(
	homePos: BlockPos,
	homePlacedOnDirection: Direction
) : TransferNodePing(homePos, homePlacedOnDirection) {

	override val searchMode: SearchMode = SearchMode.DEPTH_FIRST

	private val path = mutableListOf(homePos)
	private val visitedPositions = mutableSetOf(homePos)
	private val unvisitedBuffer = ArrayList<Direction>(Direction.entries.size)

	override fun reset() {
		super.reset()
		path.clear()
		path.add(homePos)
		visitedPositions.clear()
		visitedPositions.add(homePos)
	}

	override fun isCurrentPathValid(level: Level): Boolean {
		return isPathValid(level, path)
	}

	override fun march(level: Level) {
		if (currentPingPos != homePos) {
			validatePath(level)
		}

		val currentVersion = getTopologyVersion(level)
		val marchable = getMarchableDirections(level, directionBuffer)
		unvisitedBuffer.clear()
		for (i in 0 until marchable.size) {
			val direction = marchable[i]
			if (currentPingPos.relative(direction) !in visitedPositions) {
				unvisitedBuffer.add(direction)
			}
		}

		if (unvisitedBuffer.isNotEmpty()) {
			val nextDirection = unvisitedBuffer.random(level.random)
			move(nextDirection)
			path.add(currentPingPos)
			visitedPositions.add(currentPingPos)
			lastValidatedVersion = currentVersion
			return
		}

		while (path.size > 1) {
			val previousPos = path.removeLast()
			val nextPos = path.last()
			val cameFrom = Direction.fromDelta(
				previousPos.x - nextPos.x,
				previousPos.y - nextPos.y,
				previousPos.z - nextPos.z
			) ?: homePlacedOnDirection

			move(nextPos, cameFrom)

			val backtrackMarchable = getMarchableDirections(level, directionBuffer)
			var hasUnvisitedDirection = false
			for (i in 0 until backtrackMarchable.size) {
				if (currentPingPos.relative(backtrackMarchable[i]) !in visitedPositions) {
					hasUnvisitedDirection = true
					break
				}
			}

			if (hasUnvisitedDirection) {
				lastValidatedVersion = currentVersion
				return
			}
		}

		reset()
	}
}