package dev.aaronhowser.mods.excessive_utilities.compatibility.jei.category

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.ResonatorRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder
import mezz.jei.api.helpers.IGuiHelper
import mezz.jei.api.recipe.IFocusGroup
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.category.AbstractRecipeCategory
import net.minecraft.network.chat.Component
import net.minecraft.world.item.crafting.RecipeHolder

class ResonatorJeiCategory(
	recipeType: RecipeType<RecipeHolder<ResonatorRecipe>>,
	guiHelper: IGuiHelper
) : AbstractRecipeCategory<RecipeHolder<ResonatorRecipe>>(
	recipeType,
	ModBlocks.RESONATOR.get().name,
	guiHelper.createDrawableItemLike(ModBlocks.RESONATOR),
	116,
	44
) {

	override fun setRecipe(builder: IRecipeLayoutBuilder, recipe: RecipeHolder<ResonatorRecipe>, focuses: IFocusGroup) {
		val recipe = recipe.value()

		val inputSlot = builder.addInputSlot(20, 9)
		val outputSlot = builder.addOutputSlot(76, 9)

		inputSlot
			.addItemStacks(recipe.ingredient.items.toList())
			.setStandardSlotBackground()

		outputSlot
			.addItemStack(recipe.result)
			.setOutputSlotBackground()
	}

	override fun createRecipeExtras(builder: IRecipeExtrasBuilder, recipe: RecipeHolder<ResonatorRecipe>, focuses: IFocusGroup) {
		val recipe = recipe.value()

		builder.addRecipeArrow().setPosition(43, 9)

		val formattedGpCost = ClientGridPower.format(recipe.gpCost)

		builder.addText(
			ModMenuLang.GP.toComponent(formattedGpCost),
			50, 12
		).setPosition(43, 0).setColor(0xFF808080.toInt())

		if (recipe.requiresRainbowGenerator) {
			builder.addText(
				Component.translatable("gui.excessive_utilities.requires_rainbow_generator"),
				112, 12
			).setPosition(2, 31).setColor(0xFFAA00AA.toInt())
		}
	}

}