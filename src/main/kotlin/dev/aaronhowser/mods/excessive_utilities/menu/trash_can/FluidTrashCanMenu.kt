package dev.aaronhowser.mods.excessive_utilities.menu.trash_can

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.FluidTrashCanBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack

class FluidTrashCanMenu(
	containerId: Int,
	playerInventory: Inventory,
	val filterContainer: Container
) : MenuWithInventory(ModMenuTypes.FLUID_TRASH_CAN.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(containerId, playerInventory, SimpleContainer(1))

	init {
		checkContainerSize(filterContainer, 1)
		addSlots(84)
	}

	override fun addContainerSlots() {
		val filterSlot = object : ContainerSlot(filterContainer, FluidTrashCanBlockEntity.FILTER_SLOT, 80, 34) {
			override fun mayPlace(stack: ItemStack): Boolean = stack.isItem(ModItems.FLUID_FILTER)
			override fun getMaxStackSize(): Int = 1
		}
		this.addSlot(filterSlot)
	}

	override fun stillValid(player: Player): Boolean {
		return filterContainer.stillValid(player)
	}

}
