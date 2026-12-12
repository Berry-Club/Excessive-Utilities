package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.block_entity.SyncingBlockEntity
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.nextRange
import dev.aaronhowser.mods.excessive_utilities.block.EnderCollectorBlock
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.AABB
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.ItemHandlerHelper

class EnderCollectorBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : SyncingBlockEntity(ModBlockEntityTypes.ENDER_COLLECTOR.get(), pos, blockState) {

	override val syncImmediately: Boolean = true

	var radius: Double = MIN_RADIUS
		private set

	fun cycleRadius(reverse: Boolean) {
		if (reverse) {
			val new = radius - 0.5
			radius = if (new < MIN_RADIUS) MAX_RADIUS else new
		} else {
			val new = radius + 0.5
			radius = if (new > MAX_RADIUS) MIN_RADIUS else new
		}
		setChanged()
	}

	private fun serverTick(level: ServerLevel) {
		val powered = blockState.getValue(EnderCollectorBlock.POWERED)
		if (powered) return

		val itemHandler = getItemHandler(level) ?: return

		val aabb = AABB(blockPos).inflate(radius)
		val itemEntities = level.getEntitiesOfClass(ItemEntity::class.java, aabb)
		var pickedUpAny = false

		for (itemEntity in itemEntities) {
			if (!itemEntity.isAlive || itemEntity.item.isEmpty) continue

			val stack = itemEntity.item
			val countBefore = stack.count

			val remaining = ItemHandlerHelper.insertItemStacked(itemHandler, stack.copy(), false)
			val countAfter = remaining.count

			if (countBefore == countAfter) continue

			pickedUpAny = true

			if (remaining.isEmpty) {
				itemEntity.discard()
			} else {
				itemEntity.item = remaining
			}
		}

		if (pickedUpAny) {
			level.playSound(
				null,
				this.blockPos,
				SoundEvents.ITEM_PICKUP,
				SoundSource.BLOCKS,
				0.2f,
				level.random.nextRange(0.6f, 3.4f)
			)
		}
	}

	private fun getItemHandler(level: ServerLevel): IItemHandler? {
		val facing = blockState.getValue(EnderCollectorBlock.FACING)
		val targetPos = worldPosition.relative(facing.opposite)
		if (!level.isLoaded(targetPos)) return null
		return level.getCapability(Capabilities.ItemHandler.BLOCK, targetPos, facing)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putDouble(RADIUS_NBT, radius)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		val savedRadius = if (tag.contains(RADIUS_NBT, Tag.TAG_ANY_NUMERIC.toInt())) {
			tag.getDouble(RADIUS_NBT)
		} else {
			MIN_RADIUS
		}
		radius = if (savedRadius.isFinite()) savedRadius.coerceIn(MIN_RADIUS, MAX_RADIUS) else MIN_RADIUS
	}

	companion object {
		const val MIN_RADIUS = 0.5
		const val MAX_RADIUS = 4.0
		const val RADIUS_NBT = "Radius"

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: EnderCollectorBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			}
		}
	}

}