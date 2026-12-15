package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isNotEmpty
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isSameItemSameComponents
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.block.EnchanterBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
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
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.EnchantingTableBlock
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.wrapper.InvWrapper

class EnchanterBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.ENCHANTER.get(), pos, blockState), ContainerContainer, MenuProvider {

	private val energyStorage = EnergyStorage(100_000)
	fun getEnergyCapability(direction: Direction?): IEnergyStorage = energyStorage

	private val container = EnchanterContainer()
	override fun getContainers(): List<Container> = listOf(container)

	override fun clearContent() {
		super.clearContent()
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	private val itemHandler: IItemHandler = EnchanterItemHandler()

	fun getItemHandler(direction: Direction?): IItemHandler = itemHandler

	override fun getGpUsage(): Double {
		val level = level ?: return 0.0
		val recipe = getRecipe()?.value ?: return 0.0
		if (!canOutputFit(level, recipe)) return 0.0
		if (energyStorage.energyStored < recipe.fePerTick) return 0.0
		if (currentEnchantingPower < recipe.enchantingPower) return 0.0

		val amountUpgrades = container.getItem(UPGRADE_SLOT).count
		return SpeedUpgradeItem.getGpCost(amountUpgrades)
	}

	private var progress: Int = 0
	private var maxProgress: Int = 0

	private var currentEnchantingPower: Float = 0f

	override fun onLoad() {
		super.onLoad()

		val level = level
		if (level != null) {
			currentEnchantingPower = getCurrentEnchantingLevel(level)
			if (!level.isClientSide) getRecipe()
		}
	}

	override fun clientTick(level: Level) {
		if (level.gameTime % 20 == 0L) {
			currentEnchantingPower = getCurrentEnchantingLevel(level)
		}
	}

	override fun serverTick(level: ServerLevel) {
		if (level.gameTime % 20 == 0L) {
			currentEnchantingPower = getCurrentEnchantingLevel(level)
		}

		super.serverTick(level)
		if (isOverloaded()) {
			updateBlockState(isCrafting = false)
			return
		}

		val recipe = getRecipe()?.value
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
		val duration = recipe.ticks.coerceAtLeast(1)
		maxProgress = duration

		var success = false
		var dirty = false

		if (currentEnchantingPower >= recipe.enchantingPower) {
			for (processingTick in 0..speedUpgrades) {
				if (!canContinueCrafting(level, recipe)) break
				if (energyStorage.energyStored < fePerTick) break

				progress++
				energyStorage.extractEnergy(fePerTick, false)
				dirty = true
				success = true

				while (progress >= duration) {
					if (!canContinueCrafting(level, recipe)) {
						progress = duration
						break
					}
					craftRecipe(level, recipe)
					progress -= duration
				}
			}
		}

		if (dirty) setChanged()
		updateBlockState(isCrafting = success)
	}

	private fun canContinueCrafting(level: ServerLevel, recipe: EnchanterRecipe): Boolean {
		val leftStack = container.getItem(LEFT_INPUT_SLOT)
		val rightStack = container.getItem(RIGHT_INPUT_SLOT)
		if (!recipe.matches(EnchanterRecipe.Input(leftStack, rightStack), level)) return false
		return canOutputFit(level, recipe)
	}

	private fun canOutputFit(level: Level, recipe: EnchanterRecipe): Boolean {
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		val recipeOutput = recipe.getResultItem(level.registryAccess())
		if (stackInOutput.isEmpty) return recipeOutput.count <= recipeOutput.maxStackSize
		return stackInOutput.isSameItemSameComponents(recipeOutput)
				&& recipeOutput.count <= stackInOutput.maxStackSize - stackInOutput.count
	}

	private fun updateBlockState(isCrafting: Boolean) {
		val wasEnabled = blockState.getValue(EnchanterBlock.ENABLED)
		if (wasEnabled != isCrafting) {
			val newState = blockState.setValue(EnchanterBlock.ENABLED, isCrafting)
			level?.setBlockAndUpdate(blockPos, newState)
		}
	}

	private fun craftRecipe(level: ServerLevel, recipe: EnchanterRecipe) {
		val leftStack = container.getItem(LEFT_INPUT_SLOT)
		val rightStack = container.getItem(RIGHT_INPUT_SLOT)
		if (leftStack.count < recipe.leftIngredient.count() || rightStack.count < recipe.rightIngredient.count()) return

		val outputStack = container.getItem(OUTPUT_SLOT)
		val resultStack = recipe.getResultItem(level.registryAccess()).copy()

		if (outputStack.isNotEmpty()) {
			if (!outputStack.isSameItemSameComponents(resultStack)) return
			if (resultStack.count > outputStack.maxStackSize - outputStack.count) return
			outputStack.grow(resultStack.count)
		} else {
			container.setItem(OUTPUT_SLOT, resultStack)
		}

		leftStack.shrink(recipe.leftIngredient.count())
		rightStack.shrink(recipe.rightIngredient.count())

		setChanged()
	}

	private var recipeCache: RecipeHolder<EnchanterRecipe>? = null
	private fun getRecipe(): RecipeHolder<EnchanterRecipe>? {
		val level = level ?: return null

		val leftStack = container.getItem(LEFT_INPUT_SLOT)
		val rightStack = container.getItem(RIGHT_INPUT_SLOT)
		if (leftStack.isEmpty || rightStack.isEmpty) {
			recipeCache = null
			return null
		}

		val cache = recipeCache
		if (cache != null) {
			if (cache.value.matches(EnchanterRecipe.Input(leftStack, rightStack), level)) {
				maxProgress = cache.value.ticks.coerceAtLeast(1)
				return cache
			}
		}

		val recipe = EnchanterRecipe.getRecipe(level, leftStack, rightStack)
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

	fun getCurrentEnchantingLevel(level: Level): Float {
		var i = 0f

		for (offset in EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			val valid = EnchantingTableBlock.isValidBookShelf(level, blockPos, offset)
			if (!valid) continue

			val offsetPos = blockPos.offset(offset)
			val state = level.getBlockState(offsetPos)
			val power = state.getEnchantPowerBonus(level, offsetPos)

			i += power
		}

		return i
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
					else -> -1
				}
			}

			override fun set(index: Int, value: Int) {
				// Cannot set from container data
			}
		}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return EnchanterMenu(containerId, playerInventory, container, containerData)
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
		const val LEFT_INPUT_SLOT = 0
		const val RIGHT_INPUT_SLOT = 1
		const val OUTPUT_SLOT = 2
		const val UPGRADE_SLOT = 3

		const val CONTAINER_DATA_SIZE = 4
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val MAX_ENERGY_DATA_INDEX = 1
		const val PROGRESS_DATA_INDEX = 2
		const val MAX_PROGRESS_DATA_INDEX = 3
	}

	private inner class EnchanterItemHandler : InvWrapper(container) {

		override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
			if (slot != OUTPUT_SLOT) return ItemStack.EMPTY
			return super.extractItem(slot, amount, simulate)
		}

	}

	private inner class EnchanterContainer : ImprovedSimpleContainer(this, CONTAINER_SIZE) {

		override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this@EnchanterBlockEntity, player)

		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			return when (slot) {
				LEFT_INPUT_SLOT -> true
				RIGHT_INPUT_SLOT -> true
				UPGRADE_SLOT -> stack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
				else -> false
			}
		}

	}

}