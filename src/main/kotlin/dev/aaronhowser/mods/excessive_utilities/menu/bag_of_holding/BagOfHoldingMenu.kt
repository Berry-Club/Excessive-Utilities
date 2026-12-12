package dev.aaronhowser.mods.excessive_utilities.menu.bag_of_holding

import dev.aaronhowser.mods.aaron.menu.HeldItemMenu
import dev.aaronhowser.mods.aaron.menu.UnmodifiableSlot
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.excessive_utilities.handler.bag_of_holding.BagOfHolding
import dev.aaronhowser.mods.excessive_utilities.item.BagOfHoldingItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.util.*

// Most of my mod menus have the player slots first and the menu slots second
// This is using the vanilla one which uses the reverse order so some stuff has to be reimplemented
class BagOfHoldingMenu(
	containerId: Int,
	playerInventory: Inventory,
	private val bag: BagOfHolding,
	private val bagId: UUID,
	usedHand: InteractionHand
) : HeldItemMenu(ModMenuTypes.BAG_OF_HOLDING.get(), containerId, playerInventory, usedHand) {

	init {
		checkContainerSize(bag.container, BAG_SLOT_COUNT)
		bag.container.startOpen(playerInventory.player)
		addContainerSlots()
		addPlayerInventorySlots(103 + (BAG_ROWS - 4) * SLOT_SPACING)
	}

	override fun addContainerSlots() {
		for (row in 0 until BAG_ROWS) {
			for (column in 0 until SLOTS_PER_ROW) {
				val slotIndex = column + row * SLOTS_PER_ROW
				val slot = ContainerSlot(
					bag.container,
					slotIndex,
					8 + column * SLOT_SPACING,
					18 + row * SLOT_SPACING
				)

				addSlot(slot)
			}
		}
	}

	override fun isValidHeldItem(heldItem: ItemStack): Boolean {
		return bag.isActive &&
				heldItem.item is BagOfHoldingItem &&
				heldItem.get(ModDataComponents.BAG_OF_HOLDING_ID) == bagId
	}

	override fun quickMoveStack(player: Player, clickedSlotIndex: Int): ItemStack {
		val clickedSlot = slots.getOrNull(clickedSlotIndex)
		if (clickedSlot == null || !clickedSlot.hasItem()) return ItemStack.EMPTY

		if (clickedSlot is UnmodifiableSlot) return ItemStack.EMPTY
		if (
			usedHand == InteractionHand.MAIN_HAND
			&& clickedSlot.container === playerInventory
			&& clickedSlot.slotIndex == playerInventory.selected
		) {
			return ItemStack.EMPTY
		}

		val clickedStack = clickedSlot.item
		val originalStack = clickedStack.copy()
		val wasMoved = if (clickedSlotIndex < BAG_SLOT_COUNT) {
			moveItemStackTo(clickedStack, BAG_SLOT_COUNT, slots.size, true)
		} else {
			moveItemStackTo(clickedStack, 0, BAG_SLOT_COUNT, false)
		}

		if (!wasMoved) return ItemStack.EMPTY

		if (clickedStack.isEmpty) {
			clickedSlot.setByPlayer(ItemStack.EMPTY)
		} else {
			clickedSlot.setChanged()
		}

		if (clickedStack.count == originalStack.count) return ItemStack.EMPTY

		clickedSlot.onTake(player, clickedStack)
		return originalStack
	}

	override fun removed(player: Player) {
		super.removed(player)
		bag.container.stopOpen(player)
	}

	companion object {
		private const val BAG_ROWS = 6
		private const val BAG_SLOT_COUNT = BAG_ROWS * 9
		private const val SLOTS_PER_ROW = 9
		private const val SLOT_SPACING = 18

		fun fromNetwork(
			containerId: Int,
			playerInventory: Inventory,
			data: RegistryFriendlyByteBuf
		): BagOfHoldingMenu {
			val bagId = data.readUUID()
			val usedHand = data.readEnum(InteractionHand::class.java)
			val clientBag = BagOfHolding(bagId) {}
			return BagOfHoldingMenu(containerId, playerInventory, clientBag, bagId, usedHand)
		}
	}
}