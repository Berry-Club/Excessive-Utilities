package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentUtils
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
			val notSet = ModMessageLang.ENDER_QUARRY_NOT_SET.toComponent()
			player.tell(Component.translatable("jade.excessive_utilities.ender_quarry.status.${be.lastStatusReason.id}"))
			player.tell(ModMessageLang.ENDER_QUARRY_MIN.toComponent(be.minBoundary?.toShortString() ?: notSet))
			player.tell(ModMessageLang.ENDER_QUARRY_MAX.toComponent(be.maxBoundary?.toShortString() ?: notSet))
			val target = be.targetPos
			if (target != null) {
				player.tell(ModMenuLang.JADE_ENDER_QUARRY_TARGET.toComponent(target.x, target.y, target.z))
			}

			val upgrades = be.getUpgrades()
			if (upgrades.isNotEmpty()) {
				val names = ComponentUtils.formatList(upgrades) { ModMenuLang.enderQuarryUpgradeKey(it.id).toComponent() }
				player.tell(ModMenuLang.JADE_ENDER_QUARRY_UPGRADES.toComponent(names))
			}
			val buffered = be.getBufferedItemCount()
			if (buffered > 0) {
				player.tell(ModMessageLang.ENDER_QUARRY_BUFFERED.toComponent(buffered))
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