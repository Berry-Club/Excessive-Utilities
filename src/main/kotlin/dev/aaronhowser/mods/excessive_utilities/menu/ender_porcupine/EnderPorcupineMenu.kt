package dev.aaronhowser.mods.excessive_utilities.menu.ender_porcupine

import dev.aaronhowser.mods.aaron.menu.MenuWithButtons
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack

class EnderPorcupineMenu(
	containerId: Int,
	val containerData: ContainerData,
	private val blockEntity: EnderPorcupineBlockEntity? = null
) : AbstractContainerMenu(ModMenuTypes.ENDER_PORCUPINE.get(), containerId), MenuWithButtons {

	constructor(containerId: Int, playerInventory: Inventory) :
			this(
				containerId,
				SimpleContainerData(EnderPorcupineBlockEntity.CONTAINER_DATA_SIZE),
			)

	init {
		checkContainerDataCount(containerData, EnderPorcupineBlockEntity.CONTAINER_DATA_SIZE)

		addDataSlots(containerData)
	}

	override fun handleButtonPressed(buttonId: Int, isShiftDown: Boolean) {
		val dataIndex = when (buttonId) {
			INCREASE_MIN_X_BUTTON_ID, DECREASE_MIN_X_BUTTON_ID -> EnderPorcupineBlockEntity.MIN_X_DATA_INDEX
			INCREASE_MIN_Y_BUTTON_ID, DECREASE_MIN_Y_BUTTON_ID -> EnderPorcupineBlockEntity.MIN_Y_DATA_INDEX
			INCREASE_MIN_Z_BUTTON_ID, DECREASE_MIN_Z_BUTTON_ID -> EnderPorcupineBlockEntity.MIN_Z_DATA_INDEX

			INCREASE_MAX_X_BUTTON_ID, DECREASE_MAX_X_BUTTON_ID -> EnderPorcupineBlockEntity.MAX_X_DATA_INDEX
			INCREASE_MAX_Y_BUTTON_ID, DECREASE_MAX_Y_BUTTON_ID -> EnderPorcupineBlockEntity.MAX_Y_DATA_INDEX
			INCREASE_MAX_Z_BUTTON_ID, DECREASE_MAX_Z_BUTTON_ID -> EnderPorcupineBlockEntity.MAX_Z_DATA_INDEX
			else -> return
		}

		val current = containerData.get(dataIndex)
		val next = when (buttonId) {
			INCREASE_MIN_X_BUTTON_ID, INCREASE_MIN_Y_BUTTON_ID, INCREASE_MIN_Z_BUTTON_ID,
			INCREASE_MAX_X_BUTTON_ID, INCREASE_MAX_Y_BUTTON_ID, INCREASE_MAX_Z_BUTTON_ID -> current + 1

			DECREASE_MIN_X_BUTTON_ID, DECREASE_MIN_Y_BUTTON_ID, DECREASE_MIN_Z_BUTTON_ID,
			DECREASE_MAX_X_BUTTON_ID, DECREASE_MAX_Y_BUTTON_ID, DECREASE_MAX_Z_BUTTON_ID -> current - 1

			else -> return
		}.coerceIn(-EnderPorcupineBlockEntity.MAX_OFFSET_RANGE, EnderPorcupineBlockEntity.MAX_OFFSET_RANGE)

		containerData.set(dataIndex, next)
	}

	fun getMinX(): Int = containerData.get(EnderPorcupineBlockEntity.MIN_X_DATA_INDEX)
	fun getMinY(): Int = containerData.get(EnderPorcupineBlockEntity.MIN_Y_DATA_INDEX)
	fun getMinZ(): Int = containerData.get(EnderPorcupineBlockEntity.MIN_Z_DATA_INDEX)

	fun getMaxX(): Int = containerData.get(EnderPorcupineBlockEntity.MAX_X_DATA_INDEX)
	fun getMaxY(): Int = containerData.get(EnderPorcupineBlockEntity.MAX_Y_DATA_INDEX)
	fun getMaxZ(): Int = containerData.get(EnderPorcupineBlockEntity.MAX_Z_DATA_INDEX)

	fun getCurrentOffsetX(): Int = containerData.get(EnderPorcupineBlockEntity.CURRENT_OFFSET_X_DATA_INDEX)
	fun getCurrentOffsetY(): Int = containerData.get(EnderPorcupineBlockEntity.CURRENT_OFFSET_Y_DATA_INDEX)
	fun getCurrentOffsetZ(): Int = containerData.get(EnderPorcupineBlockEntity.CURRENT_OFFSET_Z_DATA_INDEX)

	override fun quickMoveStack(player: Player, index: Int): ItemStack = ItemStack.EMPTY
	override fun stillValid(player: Player): Boolean {
		val porcupine = blockEntity ?: return player.level().isClientSide
		return Container.stillValidBlockEntity(porcupine, player)
	}

	companion object {
		const val INCREASE_MIN_X_BUTTON_ID = 0
		const val INCREASE_MIN_Y_BUTTON_ID = 1
		const val INCREASE_MIN_Z_BUTTON_ID = 2

		const val DECREASE_MIN_X_BUTTON_ID = 3
		const val DECREASE_MIN_Y_BUTTON_ID = 4
		const val DECREASE_MIN_Z_BUTTON_ID = 5

		const val INCREASE_MAX_X_BUTTON_ID = 6
		const val INCREASE_MAX_Y_BUTTON_ID = 7
		const val INCREASE_MAX_Z_BUTTON_ID = 8

		const val DECREASE_MAX_X_BUTTON_ID = 9
		const val DECREASE_MAX_Y_BUTTON_ID = 10
		const val DECREASE_MAX_Z_BUTTON_ID = 11
	}

}