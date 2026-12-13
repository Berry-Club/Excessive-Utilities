package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isHolder
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Holder
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.PotionItem
import net.minecraft.world.item.alchemy.Potion
import net.minecraft.world.item.alchemy.Potions
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import kotlin.jvm.optionals.getOrNull

class PotionGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(ModBlockEntityTypes.POTION_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.POTION

	override fun isValidInput(itemStack: ItemStack): Boolean {
		return itemStack.item is PotionItem && itemStack.get(DataComponents.POTION_CONTENTS)?.potion?.isPresent == true
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false

		val inputStack = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (inputStack.isEmpty || inputStack.item !is PotionItem) return false

		val potion = inputStack.get(DataComponents.POTION_CONTENTS)
			?.potion
			?.getOrNull()
			?: return false

		if (potion.isHolder(Potions.WATER)) {
			burnTimeRemaining = 10
			fePerTick = 1
		} else {
			val totalPower = getPowerFromPotion(level, inputStack)
			if (totalPower <= 0) return false

			val duration = 200

			fePerTick = Mth.ceil(totalPower / duration.toDouble())
			burnTimeRemaining = duration
		}

		inputStack.shrink(1)

		return true
	}

	companion object {

		fun getPowerFromPotion(level: Level, itemStack: ItemStack): Int {
			if (itemStack.item !is PotionItem) return -1

			val potion = itemStack.get(DataComponents.POTION_CONTENTS)
				?.potion
				?.getOrNull()
				?: return -1

			val steps = calculateBrewingSteps(level, potion)
			return getPowerFromSteps(steps)
		}

		private const val MAX_BREWING_STEPS = 12

		fun getPowerFromSteps(steps: Int): Int {
			val boundedSteps = steps.coerceIn(0, MAX_BREWING_STEPS)
			return 100 * (1 shl (boundedSteps * 2))
		}

		fun getBrewingSteps(level: Level, itemStack: ItemStack): Int {
			if (itemStack.item !is PotionItem) return -1

			val potion = itemStack.get(DataComponents.POTION_CONTENTS)
				?.potion
				?.getOrNull()
				?: return -1

			return calculateBrewingSteps(level, potion)
		}

		fun calculateBrewingSteps(level: Level, potion: Holder<Potion>, runningTotal: Int = 0): Int {
			val potionMixes = level.potionBrewing().potionMixes
			val visitedPotions = mutableSetOf<Holder<Potion>>()
			var currentPotion = potion
			var steps = runningTotal

			brewingChain@ while (steps < MAX_BREWING_STEPS && visitedPotions.add(currentPotion)) {
				for (potionMix in potionMixes) {
					if (!potionMix.to.isHolder(currentPotion)) continue

					currentPotion = potionMix.from
					steps++
					continue@brewingChain
				}

				break
			}

			return steps
		}

	}

}