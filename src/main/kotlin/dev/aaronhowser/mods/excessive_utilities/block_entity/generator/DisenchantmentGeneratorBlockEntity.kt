package dev.aaronhowser.mods.excessive_utilities.block_entity.generator

import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorContainer
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorType
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.level.block.state.BlockState
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.sqrt

class DisenchantmentGeneratorBlockEntity(
	pos: BlockPos,
	blockState: BlockState,
) : GeneratorBlockEntity(ModBlockEntityTypes.DISENCHANTMENT_GENERATOR.get(), pos, blockState) {

	override val generatorType: GeneratorType = GeneratorType.DISENCHANTMENT

	override fun isValidInput(itemStack: ItemStack): Boolean {
		if (itemStack.isEmpty) return false
		return getPowerFromStack(itemStack) > 0
	}

	override fun tryStartBurning(level: ServerLevel): Boolean {
		if (burnTimeRemaining > 0) return false

		val inputStack = container.getItem(GeneratorContainer.INPUT_SLOT)
		if (inputStack.isEmpty) return false

		val totalPower = getPowerFromStack(inputStack)
		if (totalPower <= 0) return false

		fePerTick = 40
		burnTimeRemaining = Mth.ceil(totalPower / fePerTick.toDouble())

		inputStack.shrink(1)

		return true
	}

	companion object {
		fun getPowerFromStack(itemStack: ItemStack): Int {
			val enchantments = EnchantmentHelper.getEnchantmentsForCrafting(itemStack)

			var totalPower = 0L

			for ((enchantment, enchantLevel) in enchantments.entrySet()) {
				totalPower += getPowerFromEnchantment(enchantment.value(), enchantLevel).toLong()
			}

			return totalPower.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
		}

		fun getPowerFromEnchantment(enchantment: Enchantment, level: Int): Int {
			val minLevel = enchantment.minLevel.coerceAtLeast(1)
			val maxLevel = enchantment.maxLevel.coerceAtLeast(1)
			val weight = enchantment.weight.coerceAtLeast(1)

			val levelsUsed = level.toLong() + 1
			if (levelsUsed <= 0) return 0

			val levelFactor = sqrt(min(levelsUsed, maxLevel.toLong()) / maxLevel.toDouble())
			val basePower = maxLevel.toDouble() * maxLevel * levelsUsed
			val rarityFactor = minLevel / sqrt(weight.toDouble())

			return (ceil(levelFactor * basePower * rarityFactor) * 400)
				.coerceAtMost(Int.MAX_VALUE.toDouble())
				.toInt()
		}
	}

}