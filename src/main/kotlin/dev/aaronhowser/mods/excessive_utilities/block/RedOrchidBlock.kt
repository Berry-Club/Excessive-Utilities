package dev.aaronhowser.mods.excessive_utilities.block

import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelReader
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.neoforged.neoforge.common.CommonHooks
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.level.block.Block
import net.minecraft.world.phys.BlockHitResult
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.ItemLike
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.common.Tags

class RedOrchidBlock : CropBlock(Properties.ofFullCopy(Blocks.WHEAT)) {

	override fun getBaseSeedId(): ItemLike = ModItems.RED_ORCHID.get()

	override fun mayPlaceOn(state: BlockState, level: BlockGetter, pos: BlockPos): Boolean {
		return state.isBlock(Tags.Blocks.ORES_REDSTONE)
	}

	override fun useWithoutItem(
		state: BlockState, level: Level, pos: BlockPos, player: Player, hitResult: BlockHitResult
	): InteractionResult {
		if (!isMaxAge(state)) return InteractionResult.PASS
		if (!level.isClientSide && level.mayInteract(player, pos)
			&& level.getBlockState(pos) == state && level.setBlock(pos, getStateForAge(0), Block.UPDATE_CLIENTS)
		) {
			popResource(level, pos, ItemStack(Items.REDSTONE))
		}
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
		val below = pos.below()
		return mayPlaceOn(level.getBlockState(below), level, below)
	}

	override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
		if (!level.isAreaLoaded(pos, 1)) return
		if (level.getRawBrightness(pos, 0) >= 9) {
			super.randomTick(state, level, pos, random)
			return
		}
		val age = getAge(state)
		if (age < maxAge && CommonHooks.canCropGrow(level, pos, state, random.nextInt(26) == 0)) {
			level.setBlock(pos, getStateForAge(age + 1), Block.UPDATE_CLIENTS)
			CommonHooks.fireCropGrowPost(level, pos, state)
		}
	}
}
