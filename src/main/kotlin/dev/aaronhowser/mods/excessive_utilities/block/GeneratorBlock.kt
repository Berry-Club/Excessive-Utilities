package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.block.SimpleContainerBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.ItemAndFluidInputDataDrivenGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.MagmaticGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.handler.rainbow_generator.RainbowGeneratorHandler
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentUtils
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.BlockHitResult
import net.neoforged.neoforge.fluids.FluidUtil

class GeneratorBlock(
	val beTypeGetter: () -> BlockEntityType<out GeneratorBlockEntity>
) : SimpleContainerBlock(Properties.ofFullCopy(Blocks.IRON_BLOCK)), EntityBlock {

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(FACING, Direction.NORTH)
				.setValue(LIT, false)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING, LIT)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(FACING, context.horizontalDirection.opposite)
	}

	override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, placer: LivingEntity?, stack: ItemStack) {
		val blockEntity = level.getBlockEntity(pos)
		if (blockEntity is GeneratorBlockEntity && placer != null) {
			blockEntity.ownerUuid = placer.uuid
		}
	}

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity? {
		return beTypeGetter().create(pos, state)
	}

	override fun <T : BlockEntity> getTicker(
		level: Level,
		state: BlockState,
		blockEntityType: BlockEntityType<T>
	): BlockEntityTicker<T>? {
		return BaseEntityBlock.createTickerHelper(
			blockEntityType,
			beTypeGetter(),
			GeneratorBlockEntity.Companion::tick
		)
	}

	override fun useWithoutItem(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hitResult: BlockHitResult
	): InteractionResult {
		when (
			val blockEntity = level.getBlockEntity(pos)
		) {
			is RainbowGeneratorBlockEntity -> {
				if (level is ServerLevel) {
					val handler = RainbowGeneratorHandler.get(level).getGeneratorNetwork(player)

					val activeTypes = handler.getActiveGeneratorTypes()
					val (active, inactive) = GeneratorType.NON_RAINBOW.partition { it in activeTypes }

					fun names(types: List<GeneratorType>) = ComponentUtils.formatList(types) {
						Component.translatable("block.excessive_utilities.${it.name.lowercase()}_generator")
					}

					player.tell(ModMessageLang.RAINBOW_GENERATOR_STATUS.toComponent())
					if (active.isNotEmpty()) player.tell(ModMessageLang.RAINBOW_GENERATOR_ACTIVE.toComponent(names(active)))
					if (inactive.isNotEmpty()) player.tell(ModMessageLang.RAINBOW_GENERATOR_INACTIVE.toComponent(names(inactive)))
				}

				return InteractionResult.sidedSuccess(level.isClientSide)
			}

			is MagmaticGeneratorBlockEntity, is ItemAndFluidInputDataDrivenGeneratorBlockEntity -> {
				player.openMenu(blockEntity as MenuProvider) { it.writeBlockPos(pos) }
				return InteractionResult.sidedSuccess(level.isClientSide)
			}

			is MenuProvider -> {
				player.openMenu(blockEntity)
				return InteractionResult.sidedSuccess(level.isClientSide)
			}

			else -> return InteractionResult.PASS
		}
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
		val fluidTransferred = FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.direction)

		return if (fluidTransferred) {
			ItemInteractionResult.sidedSuccess(level.isClientSide)
		} else {
			ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
		}
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.HORIZONTAL_FACING
		val LIT: BooleanProperty = BlockStateProperties.LIT
	}

}