package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.FurnaceFuelGeneratorType
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.item.HeatingCoilItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.RecipeType
import net.minecraft.world.level.block.entity.BlockEntityType
import net.minecraft.world.level.block.state.BlockState

class FurnaceFuelGeneratorBlockEntity(
	type: BlockEntityType<*>,
	val furnaceFuelGeneratorType: FurnaceFuelGeneratorType,
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(type, pos, blockState) {

	override val generatorType: GeneratorType = furnaceFuelGeneratorType.baseGeneratorType

	override fun isValidInput(itemStack: ItemStack): Boolean {
		return itemStack.getBurnTime(RecipeType.SMELTING) > 0
	}

	private var pendingOverclockedFe = 0L

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		if (pendingOverclockedFe > 0L) tag.putLong("PendingOverclockedFE", pendingOverclockedFe)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		pendingOverclockedFe = tag.getLong("PendingOverclockedFE").coerceAtLeast(0L)
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false
		val space = energyStorage.maxEnergyStored - energyStorage.energyStored
		if (space <= 0) return false
		if (furnaceFuelGeneratorType == FurnaceFuelGeneratorType.OVERCLOCKED && pendingOverclockedFe > 0L) {
			fePerTick = minOf(space.toLong(), pendingOverclockedFe).toInt()
			pendingOverclockedFe -= fePerTick.toLong()
			burnTimeRemaining = 1
			return true
		}

		val inputStack = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (inputStack.isEmpty) return false

		val burnTime = inputStack.getBurnTime(RecipeType.SMELTING)
		if (burnTime <= 0) return false

		if (furnaceFuelGeneratorType == FurnaceFuelGeneratorType.OVERCLOCKED) {
			val total = furnaceFuelGeneratorType.fePerTick.toLong() * burnTime.toLong()
			if (total <= 0L) return false
			// Normal fuels deliver one complete burst. Bank only the part of an
			// unusually large modded fuel that cannot fit even in an empty generator.
			if (space.toLong() < minOf(total, energyStorage.maxEnergyStored.toLong())) return false
			fePerTick = minOf(total, space.toLong()).toInt()
			pendingOverclockedFe = total - fePerTick.toLong()
			burnTimeRemaining = 1
		} else {
			fePerTick = furnaceFuelGeneratorType.fePerTick
			burnTimeRemaining = Mth.ceil(burnTime * furnaceFuelGeneratorType.burnTimeMultiplier)
		}

		if (inputStack.isItem(ModItems.HEATING_COIL)) {
			HeatingCoilItem.burnInFuelSlot(inputStack)
		} else {
			inputStack.shrink(1)
		}


		return true
	}

	companion object {
		fun furnace(pos: BlockPos, state: BlockState) = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.FURNACE_GENERATOR.get(),
			FurnaceFuelGeneratorType.FURNACE,
			pos,
			state
		)

		fun survival(pos: BlockPos, state: BlockState) = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.SURVIVALIST_GENERATOR.get(),
			FurnaceFuelGeneratorType.SURVIVAL,
			pos,
			state
		)

		fun overclocked(pos: BlockPos, state: BlockState) = FurnaceFuelGeneratorBlockEntity(
			ModBlockEntityTypes.OVERCLOCKED_GENERATOR.get(),
			FurnaceFuelGeneratorType.OVERCLOCKED,
			pos,
			state
		)
	}

}