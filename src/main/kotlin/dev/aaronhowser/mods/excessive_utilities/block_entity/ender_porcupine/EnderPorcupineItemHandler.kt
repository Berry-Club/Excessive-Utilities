package dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine

import net.minecraft.core.Direction
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.items.IItemHandler

class EnderPorcupineItemHandler(
	private val porcupine: EnderPorcupineBlockEntity,
	private val direction: Direction?
) : IItemHandler {

	override fun getSlots(): Int {
		return porcupine.withTargetItemHandler(direction, 0) { it.slots }
	}

	override fun getStackInSlot(slot: Int): ItemStack {
		return porcupine.withTargetItemHandler(direction, ItemStack.EMPTY) { it.getStackInSlot(slot) }
	}

	override fun insertItem(slot: Int, stack: ItemStack, simulate: Boolean): ItemStack {
		return porcupine.withTargetItemHandler(direction, stack) { it.insertItem(slot, stack, simulate) }
	}

	override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
		return porcupine.withTargetItemHandler(direction, ItemStack.EMPTY) { it.extractItem(slot, amount, simulate) }
	}

	override fun getSlotLimit(slot: Int): Int {
		return porcupine.withTargetItemHandler(direction, 0) { it.getSlotLimit(slot) }
	}

	override fun isItemValid(slot: Int, stack: ItemStack): Boolean {
		return porcupine.withTargetItemHandler(direction, false) { it.isItemValid(slot, stack) }
	}

}