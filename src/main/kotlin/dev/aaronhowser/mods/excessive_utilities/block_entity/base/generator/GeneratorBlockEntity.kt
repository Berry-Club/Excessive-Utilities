package dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator

import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.handler.rainbow_generator.RainbowGeneratorHandler
import dev.aaronhowser.mods.excessive_utilities.item.SpeedUpgradeItem
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorMenu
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
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandlerModifiable

abstract class GeneratorBlockEntity(
	type: BlockEntityType<*>,
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(type, pos, blockState), ContainerContainer, MenuProvider {

	abstract val generatorType: GeneratorType

	protected open val energyStorage = EnergyStorage(1_000_000)
	protected open val publicEnergyCapability: IEnergyStorage =
		object : IEnergyStorage {
			override fun receiveEnergy(amount: Int, simulate: Boolean): Int = 0
			override fun extractEnergy(amount: Int, simulate: Boolean): Int {
				val extracted = energyStorage.extractEnergy(amount, simulate)
				if (!simulate && extracted > 0) {
					setChanged()
				}
				return extracted
			}

			override fun getEnergyStored(): Int = energyStorage.energyStored
			override fun getMaxEnergyStored(): Int = energyStorage.maxEnergyStored
			override fun canReceive(): Boolean = false
			override fun canExtract(): Boolean = energyStorage.canExtract()
		}

	open fun getEnergyCapability(direction: Direction?): IEnergyStorage = publicEnergyCapability

	protected open val container: GeneratorContainer =
		object : GeneratorContainer(this@GeneratorBlockEntity, amountInputs = 1) {
			override fun canPlaceInput(stack: ItemStack): Boolean = isValidInput(stack)
			override fun canPlaceSecondaryInput(stack: ItemStack): Boolean = isValidSecondaryInput(stack)
			override fun canPlaceUpgrade(stack: ItemStack): Boolean = isValidUpgrade(stack)
		}

	override fun getContainers(): List<Container> = listOfNotNull(container)
	open fun getItemHandler(direction: Direction?): IItemHandlerModifiable? = container.itemHandler

	override fun clearContent() {
		super.clearContent()
		pendingBurnEnergy = 0
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	protected open fun isValidInput(itemStack: ItemStack) = true
	protected open fun isValidSecondaryInput(itemStack: ItemStack) = false
	protected open fun isValidUpgrade(itemStack: ItemStack): Boolean {
		return itemStack.isItem(ModItemTagsProvider.SPEED_UPGRADES)
	}

	override fun getGpUsage(): Double {
		if (burnTimeRemaining <= 0) return 0.0

		val amountUpgrades = container.getItem(GeneratorContainer.UPGRADE_SLOT).count
		return SpeedUpgradeItem.getGpCost(amountUpgrades)
	}

	protected open val containerData: ContainerData =
		object : ContainerData {
			override fun getCount(): Int = DEFAULT_GENERATOR_CONTAINER_DATA_SIZE

			override fun get(index: Int): Int {
				return when (index) {
					MAX_ENERGY_DATA_INDEX -> energyStorage.maxEnergyStored
					CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
					BURN_TIME_REMAINING_DATA_INDEX -> burnTimeRemaining
					else -> -1
				}
			}

			override fun set(index: Int, value: Int) {
				// Cannot set from container data
			}
		}

	protected var lastGeneratedEnergyOnTick: Long = -1L
	open fun isContributingToRainbowGen(): Boolean {
		val currentTick = level?.gameTime ?: return false
		return lastGeneratedEnergyOnTick >= currentTick - 10L
	}

	// The final paid burn tick can produce more than the space left in the buffer.
	private var pendingBurnEnergy = 0
	protected var fePerTick: Int = 0
	protected var burnTimeRemaining: Int = 0

	var generatedEnergyLastTick: Int = 0
		private set

	val remainingBurnTime: Int get() = burnTimeRemaining

	private var addedToNetwork: Boolean = false

	override fun onLoad() {
		super.onLoad()
		val serverLevel = level as? ServerLevel ?: return
		addToNetwork(serverLevel)
		addedToNetwork = true
	}

	override fun setRemoved() {
		addedToNetwork = false
		super.setRemoved()
	}

	override fun serverTick(level: ServerLevel) {
		super.serverTick(level)
		generatedEnergyLastTick = 0

		if (!addedToNetwork || level.gameTime % 20 == 0L) {
			addToNetwork(level)
			addedToNetwork = true
		}

		val energyPushed = pushOutEnergy(level)
		if (pendingBurnEnergy > 0) {
			val restored = energyStorage.receiveEnergy(pendingBurnEnergy, false)
			pendingBurnEnergy -= restored
			if (restored > 0) setChanged()
		}

		val wasLit = blockState.getValue(GeneratorBlock.LIT)

		if (container.getSpeed() > 1 && isOverloaded()) {
			if (energyPushed) setChanged()
			changeLitState(level, wasLit, false)
			return
		}

		var processingTicksRemaining = container.getSpeed().coerceAtLeast(1)
		var success = false
		var changed = energyPushed

		while (processingTicksRemaining > 0 && pendingBurnEnergy == 0) {
			val remainingCapacity = energyStorage.maxEnergyStored - energyStorage.energyStored
			if (remainingCapacity <= 0) break

			if (burnTimeRemaining <= 0) {
				if (fePerTick != 0) {
					fePerTick = 0
					changed = true
				}
				if (!tryStartBurning(level)) break
				changed = true
			}

			if (burnTimeRemaining <= 0) break

			val batchTicks = if (fePerTick <= 0) {
				minOf(processingTicksRemaining, burnTimeRemaining)
			} else {
				val ticksToFillBuffer = (remainingCapacity.toLong() + fePerTick - 1L) / fePerTick
				minOf(processingTicksRemaining.toLong(), burnTimeRemaining.toLong(), ticksToFillBuffer)
					.toInt()
					.coerceAtLeast(1)
			}

			val produced = fePerTick.toLong() * batchTicks
			if (produced > 0L) {
				val offered = minOf(produced, remainingCapacity.toLong()).toInt()
				val accepted = energyStorage.receiveEnergy(offered, false)
				generatedEnergyLastTick += accepted
				// batchTicks stops at the first tick that fills the buffer.
				pendingBurnEnergy = (produced - accepted).toInt()
			}

			burnTimeRemaining -= batchTicks
			processingTicksRemaining -= batchTicks
			success = true
			changed = true
		}

		changeLitState(level, wasLit, success)

		if (changed) {
			setChanged()
		}

		if (success) {
			lastGeneratedEnergyOnTick = level.gameTime
			effectOnSuccess(level)
		}
	}

	private fun pushOutEnergy(level: ServerLevel): Boolean {
		if (energyStorage.energyStored <= 0) return false

		var pushedAny = false
		for (direction in Direction.entries) {
			val energyToPush = energyStorage.energyStored
			if (energyToPush <= 0) break

			val adjacentEnergyStorage = level.getCapability(
				Capabilities.EnergyStorage.BLOCK,
				blockPos.relative(direction),
				direction.opposite
			) ?: continue

			if (!adjacentEnergyStorage.canReceive()) continue

			val pushed = adjacentEnergyStorage.receiveEnergy(energyToPush, false)
			if (pushed > 0) {
				energyStorage.extractEnergy(pushed, false)
				pushedAny = true
				if (pushed >= energyToPush) break
			}
		}

		return pushedAny
	}

	protected open fun addToNetwork(level: ServerLevel) {
		val owner = ownerUuid ?: return
		val network = RainbowGeneratorHandler.get(level).getGeneratorNetwork(owner)
		network.addGenerator(this)
	}

	protected open fun effectOnSuccess(level: ServerLevel) {}

	protected open fun changeLitState(level: ServerLevel, wasLit: Boolean, shouldBeLit: Boolean) {
		if (wasLit != shouldBeLit) {
			val blockState = level.getBlockState(worldPosition)
			level.setBlockAndUpdate(
				worldPosition,
				blockState.setValue(GeneratorBlock.LIT, shouldBeLit)
			)
		}
	}

	protected abstract fun tryStartBurning(level: ServerLevel): Boolean

	override fun clientTick(level: Level) {}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu? {
		return SingleItemGeneratorMenu(containerId, playerInventory, container, containerData)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putInt(BURN_TIME_REMAINING_NBT, burnTimeRemaining)
		tag.putInt(FE_PER_TICK_NBT, fePerTick)
		if (pendingBurnEnergy > 0) tag.putInt("PendingBurnEnergy", pendingBurnEnergy)
		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage, registries)
		tag.saveItems(container, registries)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		burnTimeRemaining = tag.getInt(BURN_TIME_REMAINING_NBT)
		fePerTick = tag.getInt(FE_PER_TICK_NBT)
		pendingBurnEnergy = tag.getInt("PendingBurnEnergy").coerceIn(0, fePerTick.coerceAtLeast(0))
		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage, registries)
		tag.loadItems(container, registries)
	}

	companion object {
		const val BURN_TIME_REMAINING_NBT = "BurnTimeRemaining"
		const val FE_PER_TICK_NBT = "FePerTick"
		const val STORED_ENERGY_NBT = "StoredEnergy"

		const val DEFAULT_GENERATOR_CONTAINER_DATA_SIZE = 3
		const val MAX_ENERGY_DATA_INDEX = 0
		const val CURRENT_ENERGY_DATA_INDEX = 1
		const val BURN_TIME_REMAINING_DATA_INDEX = 2

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: GeneratorBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			} else {
				blockEntity.clientTick(level)
			}
		}

	}

}