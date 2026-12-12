package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ping

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.random
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level

class RandomTransferNodePing(
	homePos: BlockPos,
	homePlacedOnDirection: Direction
) : TransferNodePing(homePos, homePlacedOnDirection) {

	override val searchMode: SearchMode = SearchMode.RANDOM

	private val path = mutableListOf(homePos)
	private val pathIndex = mutableMapOf(homePos to 0)

	override fun reset() {
		super.reset()
		path.clear()
		path.add(homePos)
		pathIndex.clear()
		pathIndex[homePos] = 0
	}

	override fun isCurrentPathValid(level: Level): Boolean {
		return isPathValid(level, path)
	}

	override fun march(level: Level) {
		if (currentPingPos != homePos) {
			validatePath(level)
		}

		val currentVersion = getTopologyVersion(level)
		val nextDirections = getMarchableDirections(level, directionBuffer)
		if (nextDirections.isEmpty()) {
			reset()
			return
		}

		move(nextDirections.random(level.random))
		recordStep(currentPingPos)
		lastValidatedVersion = currentVersion
	}

	private fun recordStep(pos: BlockPos) {
		val existingIndex = pathIndex[pos]
		if (existingIndex != null) {
			for (i in path.lastIndex downTo existingIndex + 1) {
				val removed = path.removeAt(i)
				pathIndex.remove(removed)
			}
			return
		}

		pathIndex[pos] = path.size
		path.add(pos)
	}
}