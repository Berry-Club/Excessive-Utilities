package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ExtractOnlyInvWrapper
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isSameItemSameComponents
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedMenu
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.QedRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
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
import net.minecraft.world.item.crafting.CraftingInput
import net.minecraft.world.item.crafting.RecipeHolder
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

class QedBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.QED.get(), pos, blockState), ContainerContainer, MenuProvider {

	private val container: ImprovedSimpleContainer = QedContainer()
	override fun getContainers(): List<Container> {
		return listOf(container)
	}

	private val itemHandler: ExtractOnlyInvWrapper =
		object : ExtractOnlyInvWrapper(container) {
			override fun extractItem(slot: Int, amount: Int, simulate: Boolean): ItemStack {
				return if (slot == OUTPUT_SLOT) {
					super.extractItem(slot, amount, simulate)
				} else {
					ItemStack.EMPTY
				}
			}
		}

	private var needsCrystalScan = true
	private var amountNearbyCrystals = 0
	private var progress = 0
		set(value) {
			if (field != value) {
				field = value
				setChanged()
			}
		}

	private var maxProgress = 0

	private fun serverTick(level: ServerLevel) {
		if (needsCrystalScan || level.gameTime % 60 == 0L) {
			needsCrystalScan = false
			updateNearbyCrystals(level)
		}

		val recipe = getRecipe(level)?.value

		if (recipe == null) {
			progress = 0
			maxProgress = 0
			return
		}

		maxProgress = recipe.crystalTicks.coerceAtLeast(1)

		if (!canOutputFit(level, recipe)) return

		progress += amountNearbyCrystals

		while (progress >= maxProgress) {
			val input = getRecipeInput()
			if (!recipe.matches(input, level)) {
				progress = 0
				maxProgress = 0
				recipeCache = null
				break
			}

			if (!canOutputFit(level, recipe)) {
				progress = maxProgress
				break
			}

			val newOutput = recipe.assemble(input, level.registryAccess())

			val stackInOutput = container.getItem(OUTPUT_SLOT)
			if (stackInOutput.isEmpty) {
				container.setItem(OUTPUT_SLOT, newOutput)
			} else {
				stackInOutput.grow(newOutput.count)
			}

			for (i in 0 until 9) {
				val inputStack = container.getItem(i)
				if (!inputStack.isEmpty) {
					inputStack.shrink(1)
				}
			}

			container.setChanged()
			progress -= maxProgress
		}
	}

	private var recipeCache: RecipeHolder<QedRecipe>? = null
	private fun getRecipe(level: ServerLevel): RecipeHolder<QedRecipe>? {
		val input = getRecipeInput()

		val cache = recipeCache
		if (cache != null) {
			if (cache.value.matches(input, level)) {
				return cache
			} else {
				recipeCache = null
			}
		}

		val recipe = QedRecipe.getRecipe(level, input) ?: return null

		recipeCache = recipe
		return recipe
	}

	private fun canOutputFit(level: ServerLevel, recipe: QedRecipe): Boolean {
		val stackInOutput = container.getItem(OUTPUT_SLOT)
		if (stackInOutput.isEmpty) return true

		val amountCanBeAdded = stackInOutput.maxStackSize - stackInOutput.count
		if (amountCanBeAdded <= 0) return false

		val newOutput = recipe.getResultItem(level.registryAccess())
		if (!stackInOutput.isSameItemSameComponents(newOutput)) return false

		return newOutput.count <= amountCanBeAdded
	}

	private fun getRecipeInput(): CraftingInput {
		return CraftingInput.of(3, 3, container.items.subList(0, 9))
	}

	fun updateNearbyCrystals(level: ServerLevel) {
		val radius = ServerConfig.CONFIG.qedRadius.get()
		val blocks = BlockPos.betweenClosed(
			blockPos.offset(-radius, -radius, -radius),
			blockPos.offset(radius, radius, radius)
		)

		val count = blocks.count { pos ->
			if (!level.hasChunkAt(pos)) return@count false
			val stateThere = level.getBlockState(pos)
			stateThere.isBlock(ModBlocks.ENDER_FLUX_CRYSTAL)
		}

		this.amountNearbyCrystals = count
	}

	private val containerData =
		object : ContainerData {
			override fun getCount(): Int = CONTAINER_DATA_SIZE

			override fun get(index: Int): Int {
				return when (index) {
					CURRENT_PROGRESS_DATA_INDEX -> progress
					MAX_PROGRESS_DATA_INDEX -> maxProgress
					AMOUNT_NEARBY_CRYSTALS_DATA_INDEX -> amountNearbyCrystals
					else -> 0
				}
			}

			override fun set(index: Int, value: Int) {
				// No-Op
			}
		}

	override fun getDisplayName(): Component {
		return blockState.block.name
	}

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return QedMenu(containerId, playerInventory, container, containerData)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putInt(PROGRESS_NBT, progress)
		tag.saveItems(container, registries)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		progress = tag.getInt(PROGRESS_NBT)
		tag.loadItems(container, registries)
	}

	companion object {
		const val OUTPUT_SLOT = 9
		const val CONTAINER_SIZE = 10

		const val CONTAINER_DATA_SIZE = 3
		const val CURRENT_PROGRESS_DATA_INDEX = 0
		const val MAX_PROGRESS_DATA_INDEX = 1
		const val AMOUNT_NEARBY_CRYSTALS_DATA_INDEX = 2

		const val PROGRESS_NBT = "Progress"

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: QedBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			}
		}
	}

	private inner class QedContainer : ImprovedSimpleContainer(this, CONTAINER_SIZE) {

		override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this@QedBlockEntity, player)

		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			return slot != OUTPUT_SLOT
		}

	}

}