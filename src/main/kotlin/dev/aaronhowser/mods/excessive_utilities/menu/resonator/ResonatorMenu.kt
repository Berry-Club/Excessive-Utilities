package dev.aaronhowser.mods.excessive_utilities.menu.resonator

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack

class ResonatorMenu(
	containerId: Int,
	playerInventory: Inventory,
	val resonatorContainer: Container,
	val resonatorContainerData: ContainerData
) : MenuWithInventory(ModMenuTypes.RESONATOR.get(), containerId, playerInventory) {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				playerInventory,
				object : SimpleContainer(ResonatorBlockEntity.CONTAINER_SIZE) {
					override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
						return when (slot) {
							ResonatorBlockEntity.INPUT_SLOT -> true
							ResonatorBlockEntity.UPGRADE_SLOT -> stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
							else -> false
						}
					}
				},
				SimpleContainerData(ResonatorBlockEntity.CONTAINER_DATA_SIZE)
			)

	init {
		checkContainerSize(resonatorContainer, ResonatorBlockEntity.CONTAINER_SIZE)
		checkContainerDataCount(resonatorContainerData, ResonatorBlockEntity.CONTAINER_DATA_SIZE)

		addSlots(90)
		addDataSlots(resonatorContainerData)
	}

	override fun addContainerSlots() {
		val inputSlot = ContainerSlot(resonatorContainer, ResonatorBlockEntity.INPUT_SLOT, 51, 38)
		val outputSlot = ContainerSlot(resonatorContainer, ResonatorBlockEntity.OUTPUT_SLOT, 105, 37)
		val upgradeSlot = ContainerSlot(resonatorContainer, ResonatorBlockEntity.UPGRADE_SLOT, 153, 5)

		this.addSlot(inputSlot)
		this.addSlot(outputSlot)
		this.addSlot(upgradeSlot)
	}

	fun getProgress(): Int = resonatorContainerData.get(ResonatorBlockEntity.PROGRESS_DATA_INDEX)
	fun getMaxProgress(): Int = resonatorContainerData.get(ResonatorBlockEntity.MAX_PROGRESS_DATA_INDEX)
	fun getGpUsage(): Double = resonatorContainerData.get(ResonatorBlockEntity.GP_HUNDREDTHS_COST_DATA_INDEX) / 100.0

	override fun stillValid(player: Player): Boolean {
		return resonatorContainer.stillValid(player)
	}
}