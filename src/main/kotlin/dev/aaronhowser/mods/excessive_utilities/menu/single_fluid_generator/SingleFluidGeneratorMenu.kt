package dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator

import dev.aaronhowser.mods.aaron.menu.MenuWithInventory
import dev.aaronhowser.mods.aaron.menu.components.ContainerSlot
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.MagmaticGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.world.Container
import net.minecraft.world.SimpleContainer
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.inventory.SimpleContainerData
import net.minecraft.world.item.ItemStack

class SingleFluidGeneratorMenu(
	containerId: Int,
	playerInventory: Inventory,
	val generatorContainer: Container,
	val generatorContainerData: ContainerData,
	val blockEntity: MagmaticGeneratorBlockEntity?
) : MenuWithInventory(ModMenuTypes.SINGLE_FLUID_GENERATOR.get(), containerId, playerInventory) {

	init {
		checkContainerSize(generatorContainer, CONTAINER_SIZE)
		checkContainerDataCount(generatorContainerData, GeneratorBlockEntity.DEFAULT_GENERATOR_CONTAINER_DATA_SIZE)

		addSlots(96)
		addDataSlots(generatorContainerData)
	}

	fun getMaxEnergy(): Int = generatorContainerData.get(GeneratorBlockEntity.MAX_ENERGY_DATA_INDEX)
	fun getCurrentEnergy(): Int = generatorContainerData.get(GeneratorBlockEntity.CURRENT_ENERGY_DATA_INDEX)
	fun getBurnTimeRemaining(): Int = generatorContainerData.get(GeneratorBlockEntity.BURN_TIME_REMAINING_DATA_INDEX)

	override fun addContainerSlots() {
		val upgradeSlot = ContainerSlot(generatorContainer, GeneratorContainer.UPGRADE_SLOT, 153, 5)

		this.addSlot(upgradeSlot)
	}

	override fun stillValid(player: Player): Boolean {
		return generatorContainer.stillValid(player)
	}

	companion object {
		const val CONTAINER_SIZE = 2

		fun fromNetwork(
			containerId: Int,
			playerInventory: Inventory,
			data: RegistryFriendlyByteBuf
		): SingleFluidGeneratorMenu {
			val pos = data.readBlockPos()
			val be = playerInventory.player.level().getBlockEntity(pos) as? MagmaticGeneratorBlockEntity

			return SingleFluidGeneratorMenu(
				containerId,
				playerInventory,
				object : SimpleContainer(CONTAINER_SIZE) {
					override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
						return slot == GeneratorContainer.UPGRADE_SLOT
								&& stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
					}
				},
				SimpleContainerData(GeneratorBlockEntity.DEFAULT_GENERATOR_CONTAINER_DATA_SIZE),
				be
			)
		}
	}
}