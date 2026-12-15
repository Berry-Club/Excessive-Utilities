package dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator

import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.FurnaceFuelGeneratorBlockEntity
import net.minecraft.world.item.Items
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.neoforged.neoforge.items.wrapper.InvWrapper

open class GeneratorContainer(
	private val blockEntity: BlockEntity,
	val amountInputs: Int
) : ImprovedSimpleContainer(blockEntity, amountInputs + 1) {

	override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(blockEntity, player)

	final override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
		return when (slot) {
			INPUT_SLOT -> canPlaceInput(stack)
			UPGRADE_SLOT -> canPlaceUpgrade(stack)
			SECONDARY_INPUT_SLOT -> canPlaceSecondaryInput(stack)
			else -> false
		}
	}

	protected open fun canPlaceInput(stack: ItemStack): Boolean = false
	protected open fun canPlaceUpgrade(stack: ItemStack): Boolean = stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
	protected open fun canPlaceSecondaryInput(stack: ItemStack): Boolean = false

	fun getSpeed(): Int {
		val upgradeStack = getItem(UPGRADE_SLOT)
		if (!canPlaceUpgrade(upgradeStack)) return 1

		return upgradeStack.count + 1
	}

	open val itemHandler: InvWrapper =
		object : InvWrapper(this) {
			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
				if (blockEntity !is FurnaceFuelGeneratorBlockEntity || slot != INPUT_SLOT || amount <= 0) return ItemStack.EMPTY
				if (!getItem(INPUT_SLOT).isItem(Items.BUCKET)) return ItemStack.EMPTY
				return super.extractItem(slot, amount, simulate)
			}
		}

	companion object {
		const val INPUT_SLOT = 0
		const val UPGRADE_SLOT = 1
		const val SECONDARY_INPUT_SLOT = 2
	}

}