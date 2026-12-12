package dev.aaronhowser.mods.excessive_utilities.block_entity.base

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isSameItemSameComponents
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineMenu
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.Recipe
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.SingleRecipeInput
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.properties.Property
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandlerModifiable
import net.neoforged.neoforge.items.wrapper.InvWrapper
import net.neoforged.neoforge.items.wrapper.RangedWrapper

// I thought the Crusher was also single input single output but it isn't
// so all the time I spent making this abstract was pointless
// Keeping it though because it's good.
abstract class SimpleMachineBlockEntity<T : Recipe<SingleRecipeInput>>(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(type, pos, blockState), ContainerContainer, MenuProvider {

	protected val energyStorage = object : EnergyStorage(MAX_ENERGY) {
		override fun receiveEnergy(amount: Int, simulate: Boolean): Int {
			val received = super.receiveEnergy(amount, simulate)
			if (!simulate && received > 0) setChanged()
			return received
		}

		override fun extractEnergy(amount: Int, simulate: Boolean): Int {
			val extracted = super.extractEnergy(amount, simulate)
			if (!simulate && extracted > 0) setChanged()
			return extracted
		}
	}

	protected open val container: ImprovedSimpleContainer = SimpleMachineContainer()

	protected val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE

			override fun get(index: Int): Int {
				return when (index) {
					CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
					MAX_ENERGY_DATA_INDEX -> energyStorage.maxEnergyStored
					PROGRESS_DATA_INDEX -> progress
					MAX_PROGRESS_DATA_INDEX -> maxProgress
					else -> -1
				}
			}

			override fun set(index: Int, value: Int) {
				// Unused
			}
		}
	private val itemHandler: IItemHandlerModifiable = SimpleMachineItemHandler()

	override fun getContainers(): List<Container> = listOf(container)
	fun getItemHandler(direction: Direction?): IItemHandlerModifiable = itemHandler

	override fun clearContent() {
		super.clearContent()
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	private var currentTickRecipe: RecipeHolder<T>? = null
	private var useCurrentTickRecipe: Boolean = false

	protected fun getGpUsage(recipe: RecipeHolder<T>?): Double {
		if (recipe == null) return 0.0

		val level = level ?: return 0.0
		val feRequired = getFePerTick(recipe)
		if (energyStorage.energyStored < feRequired) return 0.0

		val stackInInput = container.getItem(INPUT_SLOT)
		val recipeInput = SingleRecipeInput(stackInInput)
		if (stackInInput.isEmpty || !recipe.value.matches(recipeInput, level)) return 0.0

		val newOutput = recipe.value.assemble(recipeInput, level.registryAccess())
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (!canOutputFit(stackInOutput, newOutput)) return 0.0

		val amountUpgrades = container.getItem(UPGRADE_SLOT).count
		return SpeedUpgradeItem.getGpCost(amountUpgrades)
	}

	override fun getGpUsage(): Double {
		val recipe = if (useCurrentTickRecipe) {
			currentTickRecipe
		} else {
			val level = level ?: return 0.0
			getRecipe(level)
		}

		return getGpUsage(recipe)
	}

	abstract val litProperty: Property<Boolean>
	abstract fun isValidInput(stack: ItemStack): Boolean
	protected abstract fun getRecipe(level: Level): RecipeHolder<T>?
	protected abstract fun getFePerTick(recipe: RecipeHolder<T>): Int
	protected abstract fun getRecipeDuration(recipe: RecipeHolder<T>): Int

	protected var progress = 0
		set(value) {
			if (field != value) {
				field = value
				setChanged()
			}
		}

	protected var maxProgress: Int = 0
		set(value) {
			if (field != value) {
				field = value
				setChanged()
			}
		}

	override fun serverTick(level: ServerLevel) {
		val recipe = getRecipe(level)
		currentTickRecipe = recipe
		useCurrentTickRecipe = true
		try {
			super.serverTick(level)
			if (getGpUsage(recipe) > 0.0 && isOverloaded()) {
				didWorkLastTick = false
				updateBlockState(level)
				return
			}

			val amountSpeedUpgrades = container.getItem(UPGRADE_SLOT).count
			didWorkLastTick = false
			for (processingTick in 0..amountSpeedUpgrades) {
				if (!stepCraft(level, recipe)) break
				didWorkLastTick = true
			}

			updateBlockState(level)
		} finally {
			useCurrentTickRecipe = false
			currentTickRecipe = null
		}
	}

	protected var didWorkLastTick = false

	private fun stepCraft(level: ServerLevel, recipe: RecipeHolder<T>?): Boolean {
		if (recipe == null) {
			progress = 0
			maxProgress = 0
			return false
		}

		val feRequired = getFePerTick(recipe)
		if (energyStorage.energyStored < feRequired) return false

		val stackInInput = container.getItem(INPUT_SLOT)
		if (stackInInput.isEmpty) {
			progress = 0
			maxProgress = 0
			return false
		}

		val recipeInput = SingleRecipeInput(stackInInput)
		if (!recipe.value.matches(recipeInput, level)) return false

		val newOutput = recipe.value.assemble(recipeInput, level.registryAccess())
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (!canOutputFit(stackInOutput, newOutput)) return false

		energyStorage.extractEnergy(feRequired, false)
		val recipeDuration = getRecipeDuration(recipe).coerceAtLeast(1)
		maxProgress = recipeDuration
		progress = progress.coerceIn(0, recipeDuration - 1) + 1
		if (progress < recipeDuration) return true

		if (stackInOutput.isEmpty) {
			container.setItem(OUTPUT_SLOT, newOutput.copy())
		} else {
			stackInOutput.grow(newOutput.count)
		}

		stackInInput.shrink(1)
		progress -= recipeDuration
		return true
	}

	private fun canOutputFit(stackInOutput: ItemStack, newOutput: ItemStack): Boolean {
		if (newOutput.isEmpty) return false
		if (stackInOutput.isEmpty) return newOutput.count <= newOutput.maxStackSize

		return stackInOutput.isSameItemSameComponents(newOutput)
				&& newOutput.count <= stackInOutput.maxStackSize - stackInOutput.count
	}


	protected fun updateBlockState(level: ServerLevel) {
		val wasLit = blockState.getValue(litProperty)
		val shouldBeLit = didWorkLastTick

		if (wasLit != shouldBeLit) {
			val newState = blockState.setValue(litProperty, shouldBeLit)
			level.setBlockAndUpdate(blockPos, newState)
		}
	}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return SimpleMachineMenu(containerId, playerInventory, container, containerData)
	}


	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putInt(PROGRESS_NBT, progress)
		tag.saveItems(container, registries)
		tag.saveEnergy(ENERGY_NBT, energyStorage, registries)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		progress = tag.getInt(PROGRESS_NBT)
		tag.loadItems(container, registries)
		tag.loadEnergy(ENERGY_NBT, energyStorage, registries)
	}

	companion object {
		const val CONTAINER_SIZE = 3
		const val INPUT_SLOT = 0
		const val OUTPUT_SLOT = 1
		const val UPGRADE_SLOT = 2

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3

		const val PROGRESS_NBT = "Progress"
		const val ENERGY_NBT = "Energy"

		const val MAX_ENERGY = 128_000

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: SimpleMachineBlockEntity<*>
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			}
		}

		fun getEnergyCapability(machine: SimpleMachineBlockEntity<*>, direction: Direction?): IEnergyStorage {
			return machine.energyStorage
		}
	}

	private inner class SimpleMachineItemHandler : RangedWrapper(
		InvWrapper(container),
		INPUT_SLOT,
		OUTPUT_SLOT + 1
	) {

		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
			if (slot != OUTPUT_SLOT) return ItemStack.EMPTY

			return super.extractItem(slot, amount, simulate)
		}

	}

	private inner class SimpleMachineContainer : ImprovedSimpleContainer(this, CONTAINER_SIZE) {

		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			val level = level ?: return false

			return when (slot) {
				INPUT_SLOT -> isValidInput(stack)
				UPGRADE_SLOT -> stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
				else -> false
			}
		}

	}

}