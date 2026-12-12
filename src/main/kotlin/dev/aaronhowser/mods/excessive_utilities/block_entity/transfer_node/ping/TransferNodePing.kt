package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ping

import dev.aaronhowser.mods.excessive_utilities.block.TransferNodeBlock
import dev.aaronhowser.mods.excessive_utilities.block.TransferPipeBlock
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicLong

sealed class TransferNodePing(
	protected val homePos: BlockPos,
	protected val homePlacedOnDirection: Direction
) {

	abstract val searchMode: SearchMode

	var currentPingPos: BlockPos = homePos
		protected set

	protected var cameFromDirection: Direction = homePlacedOnDirection
	protected var lastValidatedVersion: Long = -1L

	protected val directionBuffer: MutableList<Direction> = ArrayList(Direction.entries.size)

	open fun reset() {
		currentPingPos = homePos
		cameFromDirection = homePlacedOnDirection
		lastValidatedVersion = -1L
	}

	fun validatePath(level: Level): Boolean {
		val currentVersion = getTopologyVersion(level)
		if (currentPingPos == homePos) {
			lastValidatedVersion = currentVersion
			return true
		}

		if (lastValidatedVersion == currentVersion) {
			return true
		}

		if (!isCurrentPathValid(level)) {
			reset()
			lastValidatedVersion = currentVersion
			return false
		}

		lastValidatedVersion = currentVersion
		return true
	}

	protected abstract fun isCurrentPathValid(level: Level): Boolean

	protected fun isPathValid(level: Level, path: List<BlockPos>): Boolean {
		if (path.isEmpty()) return false
		if (path.first() != homePos || path.last() != currentPingPos) return false
		if (!level.isLoaded(homePos)) return false

		if (path.size == 1) {
			return level.getBlockState(homePos).block is TransferNodeBlock
		}

		for (i in 0 until path.lastIndex) {
			if (!isEdgeTraversable(level, path[i], path[i + 1])) return false
		}

		return true
	}

	protected fun isEdgeTraversable(level: Level, fromPos: BlockPos, toPos: BlockPos): Boolean {
		val direction = Direction.fromDelta(
			toPos.x - fromPos.x,
			toPos.y - fromPos.y,
			toPos.z - fromPos.z
		) ?: return false

		if (!level.isLoaded(fromPos) || !level.isLoaded(toPos)) return false

		val fromState = level.getBlockState(fromPos)
		if (!canLeave(fromState, direction)) return false

		val toState = level.getBlockState(toPos)
		return canEnter(toState, direction)
	}

	private fun canLeave(state: BlockState, direction: Direction): Boolean {
		return when (state.block) {
			is TransferPipeBlock -> state.getValue(TransferPipeBlock.CONNECTIONS[direction.ordinal]).allowsTravel
			is TransferNodeBlock -> state.getValue(TransferNodeBlock.PLACED_ON) != direction
			else -> false
		}
	}

	private fun canEnter(state: BlockState, marchDirection: Direction): Boolean {
		return when (state.block) {
			is TransferPipeBlock -> {
				val incomingProperty = TransferPipeBlock.CONNECTIONS[marchDirection.opposite.ordinal]
				state.getValue(incomingProperty).allowsTravel
			}

			is TransferNodeBlock -> {
				state.getValue(TransferNodeBlock.PLACED_ON) != marchDirection.opposite
			}

			else -> false
		}
	}

	abstract fun march(level: Level)

	protected fun getMarchableDirections(level: Level): List<Direction> {
		return getMarchableDirections(level, ArrayList(Direction.entries.size))
	}

	protected fun getMarchableDirections(level: Level, out: MutableList<Direction>): MutableList<Direction> {
		getNextDirections(level, out)
		if (out.isEmpty()) return out

		var writeIndex = 0
		for (i in 0 until out.size) {
			val direction = out[i]
			if (canMarchTo(level, currentPingPos.relative(direction), direction)) {
				out[writeIndex++] = direction
			}
		}
		while (out.size > writeIndex) {
			out.removeAt(out.lastIndex)
		}

		return out
	}

	protected fun move(direction: Direction) {
		currentPingPos = currentPingPos.relative(direction)
		cameFromDirection = direction.opposite
	}

	protected fun move(pos: BlockPos, cameFrom: Direction) {
		currentPingPos = pos
		cameFromDirection = cameFrom
	}

	private fun canMarchTo(level: Level, pos: BlockPos, marchDirection: Direction): Boolean {
		if (!level.isLoaded(pos)) return false
		return canEnter(level.getBlockState(pos), marchDirection)
	}

	/** @return A list of directions that Transfer Pipes are allowed to search from, or that the Ping can march to */
	fun getNextDirections(level: Level): List<Direction> {
		return getNextDirections(level, ArrayList(Direction.entries.size))
	}

	fun getNextDirections(level: Level, out: MutableList<Direction>): List<Direction> {
		out.clear()
		if (!level.isLoaded(currentPingPos)) {
			reset()
			return out
		}

		val stateAtPingPos = level.getBlockState(currentPingPos)
		when (stateAtPingPos.block) {
			is TransferPipeBlock -> {
				for (direction in Direction.entries) {
					if (direction == cameFromDirection) continue
					val property = TransferPipeBlock.CONNECTIONS[direction.ordinal]
					if (stateAtPingPos.getValue(property).allowsTravel) {
						out.add(direction)
					}
				}
			}

			is TransferNodeBlock -> {
				val placedOnDirection = stateAtPingPos.getValue(TransferNodeBlock.PLACED_ON)
				for (direction in Direction.entries) {
					if (direction == cameFromDirection || direction == placedOnDirection) continue
					out.add(direction)
				}
			}

			else -> {
				reset()
			}
		}

		return out
	}

	enum class SearchMode {
		RANDOM,
		DEPTH_FIRST,
		BREADTH_FIRST;

		fun create(homePos: BlockPos, homePlacedOnDirection: Direction): TransferNodePing {
			return when (this) {
				RANDOM -> RandomTransferNodePing(homePos, homePlacedOnDirection)
				DEPTH_FIRST -> DepthFirstTransferNodePing(homePos, homePlacedOnDirection)
				BREADTH_FIRST -> BreadthFirstTransferNodePing(homePos, homePlacedOnDirection)
			}
		}
	}

	companion object {
		private val topologyVersions = WeakHashMap<Level, AtomicLong>()

		private fun getVersionCounter(level: Level): AtomicLong {
			return synchronized(topologyVersions) {
				topologyVersions.getOrPut(level) { AtomicLong(0L) }
			}
		}

		fun getTopologyVersion(level: Level): Long {
			return getVersionCounter(level).get()
		}

		fun invalidateTopology(level: Level) {
			if (level.isClientSide) return
			getVersionCounter(level).incrementAndGet()
		}
	}

}