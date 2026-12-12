package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isServerSide
import dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node.ping.TransferNodePing
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.util.StringRepresentable
import net.minecraft.world.InteractionHand
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.common.Tags

class TransferPipeBlock : Block(Properties.of().strength(0.5f).noOcclusion()) {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(NORTH, ConnectionType.NONE)
				.setValue(EAST, ConnectionType.NONE)
				.setValue(SOUTH, ConnectionType.NONE)
				.setValue(WEST, ConnectionType.NONE)
				.setValue(UP, ConnectionType.NONE)
				.setValue(DOWN, ConnectionType.NONE)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState {
		return updateConnections(context.level, context.clickedPos, defaultBlockState())
	}

	override fun updateShape(
		state: BlockState,
		direction: Direction,
		neighborState: BlockState,
		level: LevelAccessor,
		pos: BlockPos,
		neighborPos: BlockPos
	): BlockState {
		if (level is Level) {
			val newState = updateConnections(level, pos, state)
			if (hasLostTraversableConnection(state, newState)) {
				TransferNodePing.invalidateTopology(level)
			}
			return newState
		}

		return state
	}

	override fun onRemove(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		newState: BlockState,
		movedByPiston: Boolean
	) {
		if (!state.isBlock(newState.block) || hasLostTraversableConnection(state, newState)) {
			TransferNodePing.invalidateTopology(level)
		}

		super.onRemove(state, level, pos, newState, movedByPiston)
	}

	override fun useItemOn(
		stack: ItemStack,
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): ItemInteractionResult {
		if (!stack.isItem(Tags.Items.TOOLS_WRENCH)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION

		val delta = pos.center.vectorTo(hitResult.location)
		val direction = Direction.getNearest(delta)

		val currentConnection = state.getValue(CONNECTIONS[direction.ordinal])
		if (currentConnection == ConnectionType.NONE) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION

		if (level.isServerSide) {
			toggleBlocked(level, pos, direction)
		}

		return ItemInteractionResult.sidedSuccess(level.isClientSide)
	}

	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		var mask = 0

		for ((index, property) in CONNECTIONS.withIndex()) {
			val connection = state.getValue(property)
			if (connection.hasArm) {
				mask = mask or (1 shl index)
			}
		}

		return SHAPE_CACHE[mask]
	}

	companion object {
		val CENTER_SHAPE: VoxelShape = box(6.0, 6.0, 6.0, 10.0, 10.0, 10.0)
		val ARM_SHAPES: Array<VoxelShape?> =
			arrayOf(
				box(6.0, 0.0, 6.0, 10.0, 6.0, 10.0), // DOWN
				box(6.0, 10.0, 6.0, 10.0, 16.0, 10.0), // UP
				box(6.0, 6.0, 0.0, 10.0, 10.0, 6.0), // NORTH
				box(6.0, 6.0, 10.0, 10.0, 10.0, 16.0), // SOUTH
				box(0.0, 6.0, 6.0, 6.0, 10.0, 10.0), // WEST
				box(10.0, 6.0, 6.0, 16.0, 10.0, 10.0) // EAST
			)

		val SHAPE_CACHE: Array<VoxelShape> = Array(64) { shapeMask ->
			var shape = CENTER_SHAPE

			for (dir in Direction.entries) {
				val bit = 1 shl dir.ordinal

				if (shapeMask and bit != 0) {
					val armShape = ARM_SHAPES[dir.ordinal] ?: continue
					shape = Shapes.or(shape, armShape)
				}
			}

			shape
		}

		val DOWN: EnumProperty<ConnectionType> = connectedProperty("down")
		val UP: EnumProperty<ConnectionType> = connectedProperty("up")
		val NORTH: EnumProperty<ConnectionType> = connectedProperty("north")
		val SOUTH: EnumProperty<ConnectionType> = connectedProperty("south")
		val WEST: EnumProperty<ConnectionType> = connectedProperty("west")
		val EAST: EnumProperty<ConnectionType> = connectedProperty("east")

		// Same order as the Direction enum, so we can use the ordinal as an index
		val CONNECTIONS: Array<EnumProperty<ConnectionType>> = arrayOf(DOWN, UP, NORTH, SOUTH, WEST, EAST)

		private fun connectedProperty(name: String): EnumProperty<ConnectionType> {
			return EnumProperty.create(name, ConnectionType::class.java, *ConnectionType.entries.toTypedArray())
		}

		private fun updateConnections(level: Level, pos: BlockPos, oldState: BlockState): BlockState {
			var state = oldState

			for (dir in Direction.entries) {
				val property = CONNECTIONS[dir.ordinal]
				val canConnect = canConnectTo(level, pos, dir)
				val isBlocked = state.getValue(property) == ConnectionType.BLOCKED

				state = when {
					!canConnect -> state.setValue(property, ConnectionType.NONE)
					isBlocked -> state
					else -> state.setValue(property, ConnectionType.CONNECTED)
				}
			}

			return state
		}

		private fun canConnectTo(level: Level, pipePos: BlockPos, direction: Direction): Boolean {
			val neighborPos = pipePos.relative(direction)

			val neighborBlock = level.getBlockState(neighborPos).block
			if (neighborBlock is TransferPipeBlock) return true
			if (neighborBlock is TransferNodeBlock) return true

			val hasItemHandler = level.getCapability(Capabilities.ItemHandler.BLOCK, neighborPos, direction.opposite) != null
			if (hasItemHandler) return true

			val hasFluidHandler = level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, direction.opposite) != null
			if (hasFluidHandler) return true

			val hasEnergyHandler = level.getCapability(Capabilities.EnergyStorage.BLOCK, neighborPos, direction.opposite) != null
			return hasEnergyHandler
		}

		fun toggleBlocked(level: Level, pipePos: BlockPos, direction: Direction) {
			val state = level.getBlockState(pipePos)
			if (state.block !is TransferPipeBlock) return

			val property = CONNECTIONS[direction.ordinal]
			val currentConnection = state.getValue(property)

			val targetConnection = when (currentConnection) {
				ConnectionType.NONE -> return
				ConnectionType.BLOCKED -> ConnectionType.CONNECTED
				ConnectionType.CONNECTED -> ConnectionType.BLOCKED
			}

			val newState = updateConnections(level, pipePos, state.setValue(property, targetConnection))
			level.setBlockAndUpdate(pipePos, newState)

			TransferNodePing.invalidateTopology(level)
			val neighborPos = pipePos.relative(direction)
			val neighborState = level.getBlockState(neighborPos)
			if (neighborState.block is TransferPipeBlock) {
				val oppositeProperty = CONNECTIONS[direction.opposite.ordinal]
				val updatedNeighbor = updateConnections(
					level,
					neighborPos,
					neighborState.setValue(oppositeProperty, targetConnection)
				)
				level.setBlockAndUpdate(neighborPos, updatedNeighbor)
			}
		}

		private fun hasLostTraversableConnection(oldState: BlockState, newState: BlockState): Boolean {
			if (!oldState.isBlock(newState.block)) return true

			for (property in CONNECTIONS) {
				if (oldState.getValue(property).allowsTravel && !newState.getValue(property).allowsTravel) {
					return true
				}
			}

			return false
		}
	}

	enum class ConnectionType(
		val id: String,
		val allowsTravel: Boolean,
		val hasArm: Boolean
	) : StringRepresentable {
		NONE("none", allowsTravel = false, hasArm = false),
		BLOCKED("blocked", allowsTravel = false, hasArm = true),
		CONNECTED("connected", allowsTravel = true, hasArm = true)
		;

		override fun getSerializedName(): String = id
	}

}