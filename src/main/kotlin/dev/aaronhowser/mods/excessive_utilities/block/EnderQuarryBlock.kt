package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.StringRepresentable
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.BaseEntityBlock
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityTicker
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.EnumProperty
import net.minecraft.world.phys.BlockHitResult

class EnderQuarryBlock : SimpleContainerBlock(Properties.ofFullCopy(Blocks.OBSIDIAN)), EntityBlock {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(STATE, QuarryState.IDLE)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(STATE)
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
		return EnderQuarryBlockEntity(pos, state)
	}

	override fun <T : BlockEntity> getTicker(
		level: Level,
		state: BlockState,
		blockEntityType: BlockEntityType<T>
	): BlockEntityTicker<T>? {
		return BaseEntityBlock.createTickerHelper(
			blockEntityType,
			ModBlockEntityTypes.ENDER_QUARRY.get(),
			EnderQuarryBlockEntity::tick
		)
	}

	override fun useWithoutItem(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hitResult: BlockHitResult
	): InteractionResult {

		val be = level.getBlockEntity(pos)
		if (level is ServerLevel && be is EnderQuarryBlockEntity) {
			player.tell("Status: ${be.getStatusSummary()}")
			player.tell("Min Position: ${be.minBoundary ?: "Not Set"}")
			player.tell("Max Position: ${be.maxBoundary ?: "Not Set"}")
			val target = be.targetPos
			if (target != null) {
				player.tell("Mining Target: ${target.x}, ${target.y}, ${target.z}")
			}

			val upgrades = be.getUpgrades()
			if (upgrades.isNotEmpty()) {
				player.tell("Upgrades: ${upgrades.joinToString(", ")}")
			}
			val buffered = be.getBufferedItemCount()
			if (buffered > 0) {
				player.tell("Output Buffer: $buffered item(s) waiting for inventory")
			}
		}

		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	enum class QuarryState(val id: String) : StringRepresentable {
		IDLE("idle"),
		ACTIVE("active"),
		STALLED("stalled"),
		FINISHED("finished");

		override fun getSerializedName(): String = id
	}

	companion object {
		val STATE: EnumProperty<QuarryState> = EnumProperty.create("state", QuarryState::class.java)
	}

}