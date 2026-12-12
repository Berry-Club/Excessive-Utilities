package dev.aaronhowser.mods.excessive_utilities.menu.quantum_quarry

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items

class QuantumQuarryMenu(
	containerId: Int,
	playerInventory: Inventory,
	val upgradesContainer: Container,
	val quarryContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.QUANTUM_QUARRY.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				object : SimpleContainer(QuantumQuarryBlockEntity.UPGRADE_CONTAINER_SIZE) {
					override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
						return when (slot) {
							QuantumQuarryBlockEntity.ITEM_FILTER_SLOT_INDEX -> stack.isItem(ModItems.ITEM_FILTER)
							QuantumQuarryBlockEntity.ENCHANTED_BOOK_SLOT_INDEX -> stack.isItem(Items.ENCHANTED_BOOK)
							QuantumQuarryBlockEntity.BIOME_FILTER_SLOT_INDEX -> stack.isItem(ModItems.BIOME_MARKER)
							else -> false
						}
					}
				},
				SimpleContainerData(QuantumQuarryBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(upgradesContainer, QuantumQuarryBlockEntity.UPGRADE_CONTAINER_SIZE)
		checkContainerDataCount(quarryContainerData, QuantumQuarryBlockEntity.CONTAINER_DATA_SIZE)

		addSlots(116)
		addDataSlots(quarryContainerData)
	}

	override fun addContainerSlots() {
		val filterSlot = ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.ITEM_FILTER_SLOT_INDEX, 10, 24)
		val enchantedBookSlot = ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.ENCHANTED_BOOK_SLOT_INDEX, 10, 42)
		val biomeFilterSlot = ContainerSlot(upgradesContainer, QuantumQuarryBlockEntity.BIOME_FILTER_SLOT_INDEX, 10, 60)

		addSlot(filterSlot)
		addSlot(enchantedBookSlot)
		addSlot(biomeFilterSlot)
	}

	fun getCurrentEnergy(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.CURRENT_ENERGY_DATA_INDEX)
	fun getTargetX(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.TARGET_X_DATA_INDEX)
	fun getTargetY(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.TARGET_Y_DATA_INDEX)
	fun getTargetZ(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.TARGET_Z_DATA_INDEX)
	fun getProgress(): Float = quarryContainerData.get(QuantumQuarryBlockEntity.PROGRESS_PERCENT_DATA_INDEX) / 100f
	fun getAmountBlocksBroken(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.AMOUNT_BLOCKS_BROKEN_DATA_INDEX)
	fun getBiomeId(): Int = quarryContainerData.get(QuantumQuarryBlockEntity.BIOME_ID_DATA_INDEX)

	override fun stillValid(player: Player): Boolean {
		return upgradesContainer.stillValid(player)
	}
}