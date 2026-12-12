package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datamap.ReversingHoeConversion
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.HoeItem
import net.minecraft.world.item.component.Unbreakable
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.PitcherCropBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.level.material.Fluids

class ReversingHoeItem(properties: Properties) : HoeItem(UnstableTier, properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		val clickedPos = context.clickedPos
		val clickedState = level.getBlockState(clickedPos)
		val player = context.player

		if (player != null && (!level.mayInteract(player, clickedPos) || !player.mayUseItemAt(clickedPos, context.clickedFace, context.itemInHand))) {
			return InteractionResult.FAIL
		}

		val targetPos: BlockPos
		val targetState: BlockState
		if (clickedState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
			&& clickedState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER
		) {
			val lowerPos = clickedPos.below()
			val lowerState = level.getBlockState(lowerPos)
			if (!lowerState.`is`(clickedState.block)
				|| !lowerState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				|| lowerState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) != DoubleBlockHalf.LOWER
			) {
				return InteractionResult.PASS
			}

			if (player != null && (!level.mayInteract(player, lowerPos) || !player.mayUseItemAt(lowerPos, context.clickedFace, context.itemInHand))) {
				return InteractionResult.FAIL
			}

			targetPos = lowerPos
			targetState = lowerState
		} else {
			targetPos = clickedPos
			targetState = clickedState
		}

		val newState = getReversedState(targetState) ?: return InteractionResult.PASS
		if (!newState.canSurvive(level, targetPos)) {
			return InteractionResult.PASS
		}

		if (targetState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			val upperPos = targetPos.above()
			val upperState = level.getBlockState(upperPos)
			val hasMatchingUpper = upperState.`is`(targetState.block)
				&& upperState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
				&& upperState.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER

			if (hasMatchingUpper
				&& player != null
				&& (!level.mayInteract(player, upperPos) || !player.mayUseItemAt(upperPos, context.clickedFace, context.itemInHand))
			) {
				return InteractionResult.FAIL
			}

			if (targetState.block is PitcherCropBlock && newState.block is PitcherCropBlock) {
				val newAge = newState.getValue(PitcherCropBlock.AGE)
				if (newAge >= 3) {
					if (!hasMatchingUpper) return InteractionResult.PASS
					val newUpperState = newState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
					level.setBlock(targetPos, newState, Block.UPDATE_CLIENTS)
					level.setBlockAndUpdate(upperPos, newUpperState)
				} else {
					level.setBlock(targetPos, newState, Block.UPDATE_CLIENTS)
					if (hasMatchingUpper) {
						val replacement = if (upperState.fluidState.`is`(Fluids.WATER)) {
							Blocks.WATER.defaultBlockState()
						} else {
							Blocks.AIR.defaultBlockState()
						}
						level.setBlockAndUpdate(upperPos, replacement)
					}
					level.setBlockAndUpdate(targetPos, newState)
				}
				return InteractionResult.sidedSuccess(level.isClientSide)
			}

			if (newState.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
				if (!hasMatchingUpper) return InteractionResult.PASS
				val newUpperState = newState.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER)
				level.setBlock(targetPos, newState, Block.UPDATE_CLIENTS)
				level.setBlockAndUpdate(upperPos, newUpperState)
				return InteractionResult.sidedSuccess(level.isClientSide)
			}

			level.setBlock(targetPos, newState, Block.UPDATE_CLIENTS)
			if (hasMatchingUpper) {
				val replacement = if (upperState.fluidState.`is`(Fluids.WATER)) {
					Blocks.WATER.defaultBlockState()
				} else {
					Blocks.AIR.defaultBlockState()
				}
				level.setBlockAndUpdate(upperPos, replacement)
			}
			level.setBlockAndUpdate(targetPos, newState)
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		level.setBlockAndUpdate(targetPos, newState)
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	private fun getReversedState(state: BlockState): BlockState? {
		val ageProperty = state.properties.find { it.name == "age" }
		if (ageProperty is IntegerProperty) {
			val currentAge = state.getValue(ageProperty)
			val newAge = currentAge - 1
			if (newAge in ageProperty.possibleValues) {
				return state.setValue(ageProperty, newAge)
			}
		}

		if (state.hasProperty(BlockStateProperties.STAGE)) {
			if (state.getValue(BlockStateProperties.STAGE) == 1) {
				return state.setValue(BlockStateProperties.STAGE, 0)
			}
		}

		return ReversingHoeConversion.getResult(state)
	}

	companion object {
		val DEFAULT_PROPERTIES: Properties = Properties()
			.stacksTo(1)
			.setNoRepair()
			.component(DataComponents.UNBREAKABLE, Unbreakable(false))
			.attributes(
				createAttributes(UnstableTier, -3f, 0f)
					.withModifierAdded(
						Attributes.BLOCK_INTERACTION_RANGE,
						AttributeModifier(
							ExcessiveUtilities.modResource("reversing_hoe_range"),
							4.0,
							AttributeModifier.Operation.ADD_VALUE
						),
						EquipmentSlotGroup.MAINHAND
					)
			)
	}

}