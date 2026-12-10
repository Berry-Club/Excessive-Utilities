package dev.aaronhowser.mods.excessive_utilities.menu.enchanter

import dev.aaronhowser.mods.excessive_utilities.block_entity.EnchanterBlockEntity
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.common.crafting.SizedIngredient

class EnchanterRecipeTransfer private constructor(
	private val left: ItemStack,
	private val right: ItemStack,
	private val leftNeeded: Int,
	private val rightNeeded: Int
) {

	fun apply(menu: EnchanterMenu, inventory: Inventory) {
		if (leftNeeded == 0 && rightNeeded == 0) return

		takeItems(inventory, left, leftNeeded)
		takeItems(inventory, right, rightNeeded)
		menu.enchanterContainer.setItem(EnchanterBlockEntity.LEFT_INPUT_SLOT, left)
		menu.enchanterContainer.setItem(EnchanterBlockEntity.RIGHT_INPUT_SLOT, right)
		inventory.setChanged()
	}

	private fun takeItems(inventory: Inventory, item: ItemStack, amount: Int) {
		var remaining = amount
		for (slot in inventory.items.indices) {
			if (remaining <= 0) return
			val stack = inventory.getItem(slot)
			if (!ItemStack.isSameItemSameComponents(stack, item)) continue

			remaining -= inventory.removeItem(slot, remaining).count
		}
	}

	companion object {
		fun plan(menu: EnchanterMenu, inventory: Inventory, recipe: EnchanterRecipe, fillMaximum: Boolean): EnchanterRecipeTransfer? {
			val currentLeft = menu.enchanterContainer.getItem(EnchanterBlockEntity.LEFT_INPUT_SLOT)
			val currentRight = menu.enchanterContainer.getItem(EnchanterBlockEntity.RIGHT_INPUT_SLOT)
			val leftCount = recipe.leftIngredient.count()
			val rightCount = recipe.rightIngredient.count()
			var bestTransfer: EnchanterRecipeTransfer? = null
			var bestSets = 0

			val rightCandidates = candidates(currentRight, inventory, recipe.rightIngredient)
			for (left in candidates(currentLeft, inventory, recipe.leftIngredient)) {
				val leftAvailable = countItems(inventory, left)
				for (right in rightCandidates) {
					val rightAvailable = countItems(inventory, right)
					var sets = minOf(
						minOf(left.maxStackSize, currentLeft.count + leftAvailable) / leftCount,
						minOf(right.maxStackSize, currentRight.count + rightAvailable) / rightCount
					)
					if (!fillMaximum) sets = minOf(sets, 1)

					while (sets > bestSets) {
						val leftNeeded = (leftCount * sets - currentLeft.count).coerceAtLeast(0)
						val rightNeeded = (rightCount * sets - currentRight.count).coerceAtLeast(0)
						if (ItemStack.isSameItemSameComponents(left, right) && leftNeeded + rightNeeded > leftAvailable) {
							sets--
							continue
						}

						bestTransfer = EnchanterRecipeTransfer(
							left.copyWithCount(currentLeft.count + leftNeeded),
							right.copyWithCount(currentRight.count + rightNeeded),
							leftNeeded,
							rightNeeded
						)
						bestSets = sets
						if (!fillMaximum) return bestTransfer
						break
					}
				}
			}

			return bestTransfer
		}

		private fun candidates(existing: ItemStack, inventory: Inventory, ingredient: SizedIngredient): List<ItemStack> {
			if (!existing.isEmpty) {
				return if (ingredient.ingredient().test(existing)) listOf(existing) else emptyList()
			}

			val candidates = mutableListOf<ItemStack>()
			for (stack in inventory.items) {
				if (stack.isEmpty || !ingredient.ingredient().test(stack)) continue

				var alreadySelected = false
				for (candidate in candidates) {
					if (ItemStack.isSameItemSameComponents(candidate, stack)) {
						alreadySelected = true
						break
					}
				}
				if (!alreadySelected) candidates.add(stack)
			}

			return candidates
		}

		private fun countItems(inventory: Inventory, item: ItemStack): Int {
			var count = 0
			for (stack in inventory.items) {
				if (ItemStack.isSameItemSameComponents(stack, item)) count += stack.count
			}
			return count
		}
	}

}