package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.item.FluidFilterItem
import dev.aaronhowser.mods.excessive_utilities.menu.trash_can.FluidTrashCanMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.Container
import net.minecraft.world.ContainerHelper
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler

class FluidTrashCanBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.FLUID_TRASH_CAN.get(), pos, state), ContainerContainer, MenuProvider {

	private val filterContainer = object : ImprovedSimpleContainer(this, 1) {
		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean = stack.isItem(ModItems.FLUID_FILTER)
		override fun getMaxStackSize(): Int = 1
		override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this@FluidTrashCanBlockEntity, player)
	}
	val filterStack: ItemStack get() = filterContainer.getItem(FILTER_SLOT)

	override fun getContainers(): List<Container> = listOf(filterContainer)

	private val fluidHandler =
		object : IFluidHandler {
			override fun getTanks(): Int = 1
			override fun getFluidInTank(tank: Int): FluidStack = FluidStack.EMPTY
			override fun getTankCapacity(tank: Int): Int = Int.MAX_VALUE
			override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
				if (resource.isEmpty || !passesFilter(resource)) return 0
				return resource.amount
			}

			override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
			override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack = FluidStack.EMPTY
			override fun isFluidValid(tank: Int, stack: FluidStack): Boolean {
				return passesFilter(stack)
			}
		}

	fun getFluidHandler(direction: Direction?): IFluidHandler = fluidHandler

	override fun getDisplayName(): Component {
		return blockState.block.name
	}

	fun passesFilter(stack: FluidStack): Boolean {
		if (filterStack.isEmpty) return true
		return FluidFilterItem.passesFilter(filterStack, stack)
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return FluidTrashCanMenu(containerId, playerInventory, filterContainer)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		ContainerHelper.saveAllItems(tag, filterContainer.items, registries)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		filterContainer.clearContent()
		ContainerHelper.loadAllItems(tag, filterContainer.items, registries)
	}

	companion object {
		const val FILTER_SLOT = 0
	}

}