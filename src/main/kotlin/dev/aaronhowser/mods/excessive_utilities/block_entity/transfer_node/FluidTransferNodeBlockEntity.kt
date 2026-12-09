package dev.aaronhowser.mods.excessive_utilities.block_entity.transfer_node

import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.TransferNodeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.item.FluidFilterItem
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_transfer_node.FluidTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.WorldInteractionFluidRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.fluids.capability.templates.FluidTank

class FluidTransferNodeBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : TransferNodeBlockEntity(ModBlockEntityTypes.FLUID_TRANSFER_NODE.get(), pos, blockState) {

	val bufferTank =
		object : FluidTank(TANK_SIZE) {
			override fun onContentsChanged() {
				this@FluidTransferNodeBlockEntity.setChanged()
				val currentLevel = level ?: return
				if (!currentLevel.isClientSide) {
					currentLevel.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS)
				}
			}
		}

	private val filterContainer = FluidTransferNodeFilterContainer()

	override fun getContainers(): List<Container> {
		return listOf(upgradeContainer, filterContainer)
	}

	override fun clearContent() {
		super.clearContent()
		bufferTank.drain(Int.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE)
	}

	private fun passesFilter(stack: FluidStack): Boolean {
		val filterStack = filterContainer.getItem(0)
		if (!filterStack.isItem(ModItems.FLUID_FILTER)) return true

		return FluidFilterItem.passesFilter(filterStack, stack)
	}

	private fun getParentFluidHandler(level: ServerLevel): IFluidHandler? {
		return level.getCapability(Capabilities.FluidHandler.BLOCK, placedOnPos, placedOnDirection.opposite)
	}

	override fun getBufferAmount(): Int = bufferTank.fluidAmount

	override fun pushIntoPingPos(level: ServerLevel) {
		val fluidInBuffer = bufferTank.fluid
		if (fluidInBuffer.isEmpty) return

		if (hasConfiguredTransmitter()) {
			val remaining = fluidInBuffer.copy()
			visitEnderReceivers(level) { receiver ->
				transferToEnderReceiver(receiver, remaining)
			}

			if (bufferTank.isEmpty) return
		}

		val fluidHandlers = getFluidHandlersAroundPing(level)
		if (fluidHandlers.isEmpty()) return

		for (handler in fluidHandlers) {
			val currentFluid = bufferTank.fluid
			if (currentFluid.isEmpty) break

			val amountInserted = handler.fill(currentFluid.copy(), IFluidHandler.FluidAction.EXECUTE)
			if (amountInserted <= 0) continue

			if (!hasCreativeUpgrade()) {
				bufferTank.drain(amountInserted, IFluidHandler.FluidAction.EXECUTE)
			}

			didWorkThisTick = true
		}
	}

	override fun pullFromPingPos(level: ServerLevel) {
		if (hasConfiguredReceiver()) return

		val fluidHandlers = getFluidHandlersAroundPing(level)
		if (fluidHandlers.isEmpty()) return

		val amountInBuffer = bufferTank.fluidAmount
		val amountThatCanFit = bufferTank.capacity - amountInBuffer
		if (amountThatCanFit <= 0) return

		val maxAmount = if (hasStackUpgrade()) 1_000 else 200
		val amountToExtract = amountThatCanFit.coerceAtMost(maxAmount)
		val fluidInBuffer = bufferTank.fluid

		for (handler in fluidHandlers) {
			val simulated = handler.drain(amountToExtract, IFluidHandler.FluidAction.SIMULATE)
			if (simulated.isEmpty) continue
			if (!passesFilter(simulated)) continue
			if (!fluidInBuffer.isEmpty && !FluidStack.isSameFluidSameComponents(fluidInBuffer, simulated)) continue

			val actualExtracted = handler.drain(simulated.copy(), IFluidHandler.FluidAction.EXECUTE)
			if (actualExtracted.isEmpty) continue

			bufferTank.fill(actualExtracted, IFluidHandler.FluidAction.EXECUTE)
			didWorkThisTick = true
			return
		}
	}

	private fun getFluidHandlersAroundPing(level: ServerLevel): List<IFluidHandler> {
		return getCapabilitiesAroundPing(level) { neighborPos, side ->
			level.getCapability(Capabilities.FluidHandler.BLOCK, neighborPos, side)
		}
	}

	fun receiveEnderTransfer(stack: FluidStack): Int {
		val filterStack = filterContainer.getItem(0)
		if (filterStack.isItem(ModItems.FLUID_FILTER) && !FluidFilterItem.passesFilter(filterStack, stack)) return 0
		return bufferTank.fill(stack, IFluidHandler.FluidAction.EXECUTE)
	}

	private fun transferToEnderReceiver(
		receiver: TransferNodeBlockEntity,
		remaining: FluidStack
	): Boolean {
		if (remaining.isEmpty) return false
		if (receiver !is FluidTransferNodeBlockEntity) return false

		val accepted = receiver.receiveEnderTransfer(remaining)
		if (accepted <= 0) return false

		if (!hasCreativeUpgrade()) {
			bufferTank.drain(accepted, IFluidHandler.FluidAction.EXECUTE)
			remaining.shrink(accepted)
		}

		didWorkThisTick = true
		return true
	}

	override fun pushIntoParent(level: ServerLevel) {
		val parentHandler = getParentFluidHandler(level) ?: return

		val fluidInBuffer = bufferTank.fluid
		if (fluidInBuffer.isEmpty) return

		val amountToInsert = parentHandler.fill(fluidInBuffer, IFluidHandler.FluidAction.SIMULATE)
		if (amountToInsert <= 0) return

		val actualAmountInserted = parentHandler.fill(fluidInBuffer, IFluidHandler.FluidAction.EXECUTE)
		if (actualAmountInserted <= 0) return

		if (!hasCreativeUpgrade()) {
			bufferTank.drain(actualAmountInserted, IFluidHandler.FluidAction.EXECUTE)
		}

		didWorkThisTick = true
	}

	override fun pullFromParent(level: ServerLevel) {
		if (worldInteraction(level)) return

		val parentHandler = getParentFluidHandler(level) ?: return

		val amountThatCanFit = bufferTank.capacity - bufferTank.fluidAmount
		if (amountThatCanFit <= 0) return

		val maxAmount = if (hasStackUpgrade()) 1_000 else 200
		val amountToExtract = amountThatCanFit.coerceAtMost(maxAmount)
		if (amountToExtract <= 0) return

		val fluidInBuffer = bufferTank.fluid

		for (tankIndex in 0 until parentHandler.tanks) {
			val tankFluid = parentHandler.getFluidInTank(tankIndex)
			if (tankFluid.isEmpty || !passesFilter(tankFluid)) continue

			val canExtract = fluidInBuffer.isEmpty || FluidStack.isSameFluidSameComponents(fluidInBuffer, tankFluid)
			if (!canExtract) continue

			val request = tankFluid.copyWithAmount(amountToExtract)
			val simulated = parentHandler.drain(request, IFluidHandler.FluidAction.SIMULATE)
			if (simulated.isEmpty || !passesFilter(simulated)) continue

			val actualExtracted = parentHandler.drain(simulated.copy(), IFluidHandler.FluidAction.EXECUTE)
			if (actualExtracted.isEmpty) continue

			bufferTank.fill(actualExtracted, IFluidHandler.FluidAction.EXECUTE)
			didWorkThisTick = true
			return
		}
	}

	private fun worldInteraction(level: ServerLevel): Boolean {
		val hasUpgrade = upgradeContainer.countItem(ModItems.WORLD_INTERACTION_UPGRADE.get()) > 0
		if (!hasUpgrade) return false

		val craftedRecipe = tryCraftRecipe(level)
		return craftedRecipe
	}

	private fun tryCraftRecipe(level: ServerLevel): Boolean {
		val onBlock = level.getBlockState(placedOnPos)
		val blockBehind = level.getBlockState(placedOnPos.relative(placedOnDirection))
		val adjacentBlocks = buildList {
			for (dir in Direction.entries) {
				if (dir.axis == placedOnDirection.axis) continue
				add(level.getBlockState(placedOnPos.relative(dir)))
			}
		}

		val recipe = WorldInteractionFluidRecipe.getRecipe(level, onBlock, adjacentBlocks, blockBehind) ?: return false

		val amountToExtract = if (hasStackUpgrade()) 1_000 else 25
		val output = recipe.output.copyWithAmount(amountToExtract)
		if (output.isEmpty || !passesFilter(output)) return false

		val fluidInBuffer = bufferTank.fluid
		if (fluidInBuffer.isEmpty) {
			bufferTank.fill(output, IFluidHandler.FluidAction.EXECUTE)
			didWorkThisTick = true
			return true
		}

		if (!FluidStack.isSameFluidSameComponents(fluidInBuffer, output)) return false

		val amountThatFits = bufferTank.capacity - bufferTank.fluidAmount
		val amountToAdd = output.amount.coerceAtMost(amountThatFits)
		if (amountToAdd <= 0) return false

		bufferTank.fill(output.copyWithAmount(amountToAdd), IFluidHandler.FluidAction.EXECUTE)
		didWorkThisTick = true
		return true
	}

	override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return FluidTransferNodeMenu(
			containerId,
			playerInventory,
			upgradeContainer,
			this,
			filterContainer,
			containerData
		)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		val bufferTag = CompoundTag()
		bufferTank.writeToNBT(registries, bufferTag)
		tag.put(BUFFER_NBT, bufferTag)

		if (!filterContainer.isEmpty) {
			val filterTag = CompoundTag()
			filterTag.saveItems(filterContainer, registries)
			tag.put(FILTER_NBT, filterTag)
		}
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		val bufferTag = tag.getCompound(BUFFER_NBT)
		bufferTank.readFromNBT(registries, bufferTag)

		if (tag.contains(FILTER_NBT)) {
			val filterTag = tag.getCompound(FILTER_NBT)
			filterTag.loadItems(filterContainer, registries)
		}
	}

	companion object {
		const val FILTER_NBT = "Filter"
		const val BUFFER_NBT = "BufferTank"

		const val TANK_SIZE = 16_000
		const val FILTER_CONTAINER_SIZE = 1

	}

	private inner class FluidTransferNodeFilterContainer : ImprovedSimpleContainer(this, FILTER_CONTAINER_SIZE) {

		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			return stack.isItem(ModItems.FLUID_FILTER)
		}

	}

}