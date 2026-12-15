package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.chance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isNotEmpty
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isSameItemSameComponents
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.block.CrusherBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.CrusherRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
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
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.item.crafting.SingleRecipeInput
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.wrapper.InvWrapper

class CrusherBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.CRUSHER.get(), pos, blockState), ContainerContainer, MenuProvider {

	private val energyStorage = EnergyStorage(100_000)
	fun getEnergyCapability(direction: Direction?): IEnergyStorage = energyStorage

	private val container = CrusherContainer()
	override fun getContainers(): List<Container> = listOf(container)

	override fun clearContent() {
		super.clearContent()
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	private val itemHandler: IItemHandler = CrusherItemHandler()

	fun getItemHandler(direction: Direction?): IItemHandler = itemHandler

	override fun getGpUsage(): Double {
		if (level == null) return 0.0
		val recipe = getRecipe()?.value ?: return 0.0
		if (!canOutputFit(recipe)) return 0.0
		if (energyStorage.energyStored < recipe.fePerTick) return 0.0

		val amountUpgrades = container.getItem(UPGRADE_SLOT).count
		return SpeedUpgradeItem.getGpCost(amountUpgrades)
	}

	private var progress: Int = 0
	private var maxProgress: Int = 0

	override fun onLoad() {
		super.onLoad()
		if (level?.isClientSide == false) {
			getRecipe()
		}
	}

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		if (isOverloaded()) {
			updateBlockState(isCrafting = false)
			return
		}

		val recipeHolder = getRecipe()
		val recipe = recipeHolder?.value
		if (recipe == null) {
			if (progress != 0) {
				progress = 0
				setChanged()
			}
			maxProgress = 0
			updateBlockState(isCrafting = false)
			return
		}

		val fePerTick = recipe.fePerTick
		val speedUpgrades = container.getItem(UPGRADE_SLOT).count

		maxProgress = recipe.ticks.coerceAtLeast(1)

		var success = false
		var dirty = false

		for (processingTick in 0..speedUpgrades) {
			if (!canContinueCrafting(level, recipe)) break
			if (energyStorage.energyStored < fePerTick) break

			progress++
			energyStorage.extractEnergy(fePerTick, false)
			dirty = true
			success = true

			while (progress >= maxProgress) {
				if (!canContinueCrafting(level, recipe)) {
					progress = maxProgress
					break
				}
				craftRecipe(level, recipe)
				progress -= maxProgress
			}
		}

		if (dirty) setChanged()
		updateBlockState(isCrafting = success)
	}

	private fun canContinueCrafting(level: ServerLevel, recipe: CrusherRecipe): Boolean {
		val input = container.getItem(INPUT_SLOT)
		if (input.isEmpty) return false
		if (!recipe.matches(SingleRecipeInput(input), level)) return false
		return canOutputFit(recipe)
	}

	private fun canOutputFit(recipe: CrusherRecipe): Boolean {
		val stackInPrimaryOutput = container.getItem(PRIMARY_OUTPUT_SLOT)
		val recipeOutput = recipe.getPrimaryOutput()
		if (stackInPrimaryOutput.isEmpty) return recipeOutput.count <= recipeOutput.maxStackSize
		return stackInPrimaryOutput.isSameItemSameComponents(recipeOutput)
				&& recipeOutput.count <= stackInPrimaryOutput.maxStackSize - stackInPrimaryOutput.count
	}

	private fun updateBlockState(isCrafting: Boolean) {
		val wasEnabled = blockState.getValue(CrusherBlock.ENABLED)
		if (wasEnabled != isCrafting) {
			val newState = blockState.setValue(CrusherBlock.ENABLED, isCrafting)
			level?.setBlockAndUpdate(blockPos, newState)
		}
	}

	private fun craftRecipe(level: ServerLevel, recipe: CrusherRecipe) {
		val inputStack = container.getItem(INPUT_SLOT)
		if (inputStack.isEmpty) return

		val primaryOutputStack = recipe.getPrimaryOutput().copy()
		val stackInOutput = container.getItem(PRIMARY_OUTPUT_SLOT)

		if (stackInOutput.isNotEmpty()) {
			if (!stackInOutput.isSameItemSameComponents(primaryOutputStack)) return
			if (primaryOutputStack.count > stackInOutput.maxStackSize - stackInOutput.count) return
			stackInOutput.grow(primaryOutputStack.count)
		} else {
			container.setItem(PRIMARY_OUTPUT_SLOT, primaryOutputStack)
		}

		inputStack.shrink(1)

		val secondaryOutputStack = recipe.getSecondaryOutput().copy()
		if (secondaryOutputStack.isNotEmpty() && level.random.chance(recipe.secondaryChance)) {
			val stackInSecondaryOutput = container.getItem(SECONDARY_OUTPUT_SLOT)

			if (stackInSecondaryOutput.isEmpty) {
				container.setItem(SECONDARY_OUTPUT_SLOT, secondaryOutputStack)
			} else if (stackInSecondaryOutput.isSameItemSameComponents(secondaryOutputStack)) {
				val amountCanFit = stackInSecondaryOutput.maxStackSize - stackInSecondaryOutput.count
				if (amountCanFit > 0) {
					val amountToAdd = secondaryOutputStack.count.coerceAtMost(amountCanFit)
					stackInSecondaryOutput.grow(amountToAdd)
				}
			}
		}

		setChanged()
	}

	private var recipeCache: RecipeHolder<CrusherRecipe>? = null
	private fun getRecipe(): RecipeHolder<CrusherRecipe>? {
		val level = level ?: return null

		val input = container.getItem(INPUT_SLOT)
		if (input.isEmpty) {
			recipeCache = null
			return null
		}

		val cache = recipeCache
		if (cache != null) {
			val recipeInput = SingleRecipeInput(input)
			if (cache.value.matches(recipeInput, level)) {
				maxProgress = cache.value.ticks.coerceAtLeast(1)
				return cache
			}
		}

		val recipe = CrusherRecipe.getRecipe(level, input)
		if (recipe == null) {
			recipeCache = null
			return null
		}

		val previousRecipe = recipeCache
		recipeCache = recipe
		maxProgress = recipe.value.ticks.coerceAtLeast(1)

		if (previousRecipe != null && recipe.id != previousRecipe.id) {
			progress = 0
			setChanged()
		}

		return recipe
	}


	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return CrusherMenu(containerId, playerInventory, container, containerData)
	}

	private val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE

			override fun get(index: Int): Int {
				return when (index) {
					CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
					MAX_ENERGY_DATA_INDEX -> energyStorage.maxEnergyStored
					PROGRESS_DATA_INDEX -> progress
					MAX_PROGRESS_DATA_INDEX -> maxProgress
					else -> 0
				}
			}

			override fun set(index: Int, value: Int) {
				// No set from client
			}

		}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.saveEnergy(ENERGY_NBT, energyStorage, registries)
		tag.saveItems(container, registries)
		tag.putInt(PROGRESS_NBT, progress)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		tag.loadEnergy(ENERGY_NBT, energyStorage, registries)
		tag.loadItems(container, registries)
		progress = tag.getInt(PROGRESS_NBT)
	}

	companion object {
		const val PROGRESS_NBT = "Progress"
		const val ENERGY_NBT = "Energy"

		const val CONTAINER_SIZE = 4
		const val INPUT_SLOT = 0
		const val PRIMARY_OUTPUT_SLOT = 1
		const val SECONDARY_OUTPUT_SLOT = 2
		const val UPGRADE_SLOT = 3

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3
	}

	private inner class CrusherItemHandler : InvWrapper(container) {

		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
			if (slot != PRIMARY_OUTPUT_SLOT && slot != SECONDARY_OUTPUT_SLOT) return ItemStack.EMPTY
			return super.extractItem(slot, amount, simulate)
		}

	}

	private inner class CrusherContainer : ImprovedSimpleContainer(this, CONTAINER_SIZE) {

		override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this@CrusherBlockEntity, player)

		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			return when (slot) {
				INPUT_SLOT -> true
				UPGRADE_SLOT -> stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
				else -> false
			}
		}

	}

}