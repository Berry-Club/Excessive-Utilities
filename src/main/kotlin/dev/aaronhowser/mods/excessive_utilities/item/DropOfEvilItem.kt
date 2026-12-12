package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.block.CursedEarthBlock
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionResult
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.item.Item
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.SpawnerBlockEntity

class DropOfEvilItem(properties: Properties) : Item(properties) {

	override fun useOn(context: UseOnContext): InteractionResult {
		val level = context.level
		val pos = context.clickedPos
		val blockState = level.getBlockState(pos)

		if (blockState.isBlock(ModBlockTagsProvider.CURSED_EARTH_REPLACEABLE)) {
			if (level is ServerLevel) {
				CursedEarthBlock.placeAndSpread(level, pos)
				context.itemInHand.consume(1, context.player)
			}

			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		if (blockState.isBlock(Blocks.SPAWNER)) {
			if (level is ServerLevel) {
				if (!makeResturbedSpawner(level, pos)) {
					return InteractionResult.PASS
				}

				context.itemInHand.consume(1, context.player)
			} else if (level.getBlockEntity(pos) !is SpawnerBlockEntity) {
				return InteractionResult.PASS
			}

			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		return InteractionResult.PASS
	}

	companion object {
		private fun makeResturbedSpawner(
			level: Level,
			pos: BlockPos
		): Boolean {
			val blockEntity = level.getBlockEntity(pos)
			if (blockEntity !is SpawnerBlockEntity) return false

			val stack = ModBlocks.RESTURBED_MOB_SPAWNER.toStack()
			blockEntity.saveToItem(stack, level.registryAccess())

			if (!level.removeBlock(pos, false)) return false

			val itemEntity = ItemEntity(level, pos.x + 0.5, pos.y + 0.5, pos.z + 0.5, stack)
			level.addFreshEntity(itemEntity)
			return true
		}
	}

}