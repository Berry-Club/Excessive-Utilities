package dev.aaronhowser.mods.excessive_utilities.menu.item_filter_menu

import dev.aaronhowser.mods.aaron.menu.HeldItemMenu
import dev.aaronhowser.mods.aaron.menu.MenuWithButtons
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.item.ItemFilterItem
import dev.aaronhowser.mods.excessive_utilities.item.component.ItemFilterComponent
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.items.ItemStackHandler
import net.neoforged.neoforge.items.SlotItemHandler

class ItemFilterMenu(
	containerId: Int,
	playerInventory: Inventory,
	val hand: InteractionHand
) : HeldItemMenu(ModMenuTypes.ITEM_FILTER.get(), containerId, playerInventory, hand), MenuWithButtons {

	constructor(
		containerId: Int,
		playerInventory: Inventory,
		data: RegistryFriendlyByteBuf
	) : this(containerId, playerInventory, data.readEnum(InteractionHand::class.java))

	private val filterItems =
		object : ItemStackHandler(ItemFilterComponent.CONTAINER_SIZE) {
			override fun onContentsChanged(slot: Int) {
				val stackThere = getStackInSlot(slot)
				val filterStack = getFilterStack()
				ItemFilterItem.setStack(filterStack, slot, stackThere)
			}
		}

	private val flagData: ContainerData =
		if (playerInventory.player.level().isClientSide) {
			val component = getFlagComponent()
			SimpleContainerData(FLAG_DATA_SIZE).apply {
				set(INVERTED_DATA_INDEX, if (component.isInverted) 1 else 0)
				set(USE_TAGS_DATA_INDEX, if (component.useTags) 1 else 0)
				set(IGNORE_DAMAGE_DATA_INDEX, if (component.ignoreDamage) 1 else 0)
				set(IGNORE_ALL_COMPONENTS_DATA_INDEX, if (component.ignoreAllComponents) 1 else 0)
			}
		} else {
			object : ContainerData {
				override fun get(index: Int): Int {
					val component = getFlagComponent()
					return when (index) {
						INVERTED_DATA_INDEX -> if (component.isInverted) 1 else 0
						USE_TAGS_DATA_INDEX -> if (component.useTags) 1 else 0
						IGNORE_DAMAGE_DATA_INDEX -> if (component.ignoreDamage) 1 else 0
						IGNORE_ALL_COMPONENTS_DATA_INDEX -> if (component.ignoreAllComponents) 1 else 0
						else -> 0
					}
				}

				override fun set(index: Int, value: Int) {}
				override fun getCount(): Int = FLAG_DATA_SIZE
			}
		}

	init {
		val filterStack = getFilterStack()
		val container = ItemFilterItem.getFilterItems(filterStack)
		for ((i, ghostStack) in container.withIndex()) {
			filterItems.setStackInSlot(i, ghostStack)
		}

		addSlots(159)
		addDataSlots(flagData)
	}

	private fun getFilterStack(): ItemStack = playerInventory.player.getItemInHand(hand)

	private fun getFlagComponent(): ItemFilterComponent = ItemFilterItem.getFilterComponent(getFilterStack())

	fun isInverted(): Boolean = flagData.get(INVERTED_DATA_INDEX) != 0
	fun useTags(): Boolean = flagData.get(USE_TAGS_DATA_INDEX) != 0
	fun ignoreDamage(): Boolean = flagData.get(IGNORE_DAMAGE_DATA_INDEX) != 0
	fun ignoreAllComponents(): Boolean = flagData.get(IGNORE_ALL_COMPONENTS_DATA_INDEX) != 0

	override fun addContainerSlots() {
		for (i in 0 until ItemFilterComponent.CONTAINER_SIZE) {
			val x = 53 + (i % 4) * 18
			val y = 29 + (i / 4) * 18

			val slot = object : SlotItemHandler(filterItems, i, x, y) {
				override fun mayPlace(stack: ItemStack): Boolean = stack !== getFilterStack()
				override fun mayPickup(player: Player): Boolean = true
				override fun getMaxStackSize(): Int = 1
				override fun getMaxStackSize(stack: ItemStack): Int = 1
			}

			addSlot(slot)
		}
	}

	override fun isValidHeldItem(heldItem: ItemStack): Boolean {
		return heldItem.isItem(ModItems.ITEM_FILTER)
	}

	override fun handleButtonPressed(buttonId: Int, isShiftDown: Boolean) {
		val filterStack = getFilterStack()

		val toggledFlag = when (buttonId) {
			TOGGLE_INVERTED_BUTTON_ID -> ItemFilterComponent.Flag.INVERTED
			TOGGLE_USE_TAGS_BUTTON_ID -> ItemFilterComponent.Flag.USE_TAGS
			TOGGLE_IGNORE_DAMAGE_BUTTON_ID -> ItemFilterComponent.Flag.IGNORE_DAMAGE
			TOGGLE_IGNORE_ALL_COMPONENTS_BUTTON_ID -> ItemFilterComponent.Flag.IGNORE_ALL_COMPONENTS
			else -> return
		}

		val flags = getFlagComponent().flags.toMutableList()

		if (toggledFlag in flags) {
			flags.remove(toggledFlag)
		} else {
			flags.add(toggledFlag)
		}

		ItemFilterItem.setFlags(filterStack, flags)
		broadcastChanges()
	}

	companion object {
		const val TOGGLE_INVERTED_BUTTON_ID = 0
		const val TOGGLE_USE_TAGS_BUTTON_ID = 1
		const val TOGGLE_IGNORE_DAMAGE_BUTTON_ID = 2
		const val TOGGLE_IGNORE_ALL_COMPONENTS_BUTTON_ID = 3

		private const val INVERTED_DATA_INDEX = 0
		private const val USE_TAGS_DATA_INDEX = 1
		private const val IGNORE_DAMAGE_DATA_INDEX = 2
		private const val IGNORE_ALL_COMPONENTS_DATA_INDEX = 3
		private const val FLAG_DATA_SIZE = 4
	}

}