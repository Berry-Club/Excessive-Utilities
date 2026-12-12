package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderQuarryUpgradeBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.EnderQuarryUpgradeType
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

class EnderQuarryUpgradeBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.ENDER_QUARRY_UPGRADE.get(), pos, state) {

	var upgradeType: EnderQuarryUpgradeType = EnderQuarryUpgradeType.NONE
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	var parentBlock: BlockPos? = null
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	fun getQuarryPos(): BlockPos? {
		val level = level ?: return null
		val visited = mutableSetOf(blockPos)
		var currentPos: BlockPos? = parentBlock
		var depth = 0

		while (currentPos != null && depth < MAX_PARENT_DEPTH) {
			if (!visited.add(currentPos)) return null

			if (level.getBlockState(currentPos).isBlock(ModBlocks.ENDER_QUARRY)) {
				return currentPos
			}

			val parentBe = level.getBlockEntity(currentPos) as? EnderQuarryUpgradeBlockEntity ?: return null
			currentPos = parentBe.parentBlock
			depth++
		}

		return null
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putString(UPGRADE_TYPE_TAG, upgradeType.id)
		val pos = parentBlock
		if (pos != null) {
			tag.putLong(PARENT_POS_TAG, pos.asLong())
		}
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		val upgradeTypeId = tag.getString(UPGRADE_TYPE_TAG)
		upgradeType = EnderQuarryUpgradeType.entries.firstOrNull { it.id == upgradeTypeId }
			?: (blockState.block as? EnderQuarryUpgradeBlock)?.type
			?: EnderQuarryUpgradeType.NONE
		if (tag.contains(PARENT_POS_TAG)) {
			parentBlock = BlockPos.of(tag.getLong(PARENT_POS_TAG))
		} else {
			parentBlock = null
		}
	}

	companion object {
		const val UPGRADE_TYPE_TAG = "UpgradeType"
		const val PARENT_POS_TAG = "ParentPos"
		const val MAX_PARENT_DEPTH = 16
	}

}