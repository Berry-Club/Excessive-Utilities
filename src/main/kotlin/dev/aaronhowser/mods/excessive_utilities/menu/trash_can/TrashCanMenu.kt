package dev.aaronhowser.mods.excessive_utilities.menu.trash_can

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.TrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.item.ItemFilterItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.inventory.Slot
import net.minecraft.world.item.ItemStack

class TrashCanMenu(
	menuType: MenuType<TrashCanMenu>,
	containerId: Int,
	playerInventory: Inventory,
	val filterContainer: Container,
	val isChest: Boolean
) : MenuWithInventory(menuType, containerId, playerInventory) {

	private val trashBuffer: Container = if (isChest) {
		SimpleContainer(CHEST_SLOTS)
	} else {
		object : SimpleContainer(1) {
			override fun setItem(slot: Int, stack: ItemStack) {
				// Immediately void items placed into the single-slot Trash Can
				super.setItem(slot, ItemStack.EMPTY)
			}
		}
	}

	init {
		checkContainerSize(filterContainer, 1)
		addSlots(if (isChest) 108 else 84)
	}

	override fun addContainerSlots() {
		val filterSlot = object : ContainerSlot(filterContainer, TrashCanBlockEntity.FILTER_SLOT, 153, 5) {
			override fun mayPlace(stack: ItemStack): Boolean = stack.isItem(ModItems.ITEM_FILTER)
			override fun getMaxStackSize(): Int = 1
		}
		this.addSlot(filterSlot)

		if (isChest) {
			for (row in 0 until 3) {
				for (column in 0 until 9) {
					val index = column + row * 9
					val x = 8 + column * 18
					val y = 24 + row * 18
					this.addSlot(createTrashSlot(index, x, y))
				}
			}
		} else {
			this.addSlot(createTrashSlot(0, 80, 34))
		}
	}

	private fun createTrashSlot(index: Int, x: Int, y: Int): Slot {
		return object : Slot(trashBuffer, index, x, y) {
			override fun mayPlace(stack: ItemStack): Boolean {
				if (stack.isItem(ModItems.ITEM_FILTER)) return false
				val filterStack = filterContainer.getItem(TrashCanBlockEntity.FILTER_SLOT)
				if (filterStack.isEmpty) return true
				return ItemFilterItem.passesFilter(filterStack, stack)
			}
		}
	}

	override fun removed(player: Player) {
		super.removed(player)
		// Void everything left inside the Trash Chest buffer when closed
		trashBuffer.clearContent()
	}

	override fun stillValid(player: Player): Boolean {
		return filterContainer.stillValid(player)
	}

	companion object {
		const val CHEST_SLOTS = 27

		fun trashCan(containerId: Int, playerInventory: Inventory): TrashCanMenu {
			return TrashCanMenu(ModMenuTypes.TRASH_CAN.get(), containerId, playerInventory, SimpleContainer(1), isChest = false)
		}

		fun trashCan(containerId: Int, playerInventory: Inventory, filterContainer: Container): TrashCanMenu {
			return TrashCanMenu(ModMenuTypes.TRASH_CAN.get(), containerId, playerInventory, filterContainer, isChest = false)
		}

		fun trashChest(containerId: Int, playerInventory: Inventory): TrashCanMenu {
			return TrashCanMenu(ModMenuTypes.TRASH_CHEST.get(), containerId, playerInventory, SimpleContainer(1), isChest = true)
		}

		fun trashChest(containerId: Int, playerInventory: Inventory, filterContainer: Container): TrashCanMenu {
			return TrashCanMenu(ModMenuTypes.TRASH_CHEST.get(), containerId, playerInventory, filterContainer, isChest = true)
		}
	}

}