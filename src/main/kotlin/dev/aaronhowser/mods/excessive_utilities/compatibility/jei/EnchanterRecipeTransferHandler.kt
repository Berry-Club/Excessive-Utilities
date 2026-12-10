package dev.aaronhowser.mods.excessive_utilities.compatibility.jei

import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterRecipeTransfer
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.TransferEnchanterRecipePacket
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import dev.aaronhowser.mods.excessive_utilities.registry.ModMenuTypes
import mezz.jei.api.gui.ingredient.IRecipeSlotsView
import mezz.jei.api.recipe.RecipeType
import mezz.jei.api.recipe.transfer.IRecipeTransferError
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.MenuType
import net.minecraft.world.item.crafting.RecipeHolder
import java.util.Optional

class EnchanterRecipeTransferHandler(
	private val transferHelper: IRecipeTransferHandlerHelper
) : IRecipeTransferHandler<EnchanterMenu, RecipeHolder<EnchanterRecipe>> {

	override fun getContainerClass(): Class<EnchanterMenu> = EnchanterMenu::class.java
	override fun getMenuType(): Optional<MenuType<EnchanterMenu>> = Optional.of(ModMenuTypes.ENCHANTER.get())
	override fun getRecipeType(): RecipeType<RecipeHolder<EnchanterRecipe>> = ModJeiPlugin.ENCHANTER

	override fun transferRecipe(
		container: EnchanterMenu,
		recipe: RecipeHolder<EnchanterRecipe>,
		recipeSlots: IRecipeSlotsView,
		player: Player,
		maxTransfer: Boolean,
		doTransfer: Boolean
	): IRecipeTransferError? {
		if (EnchanterRecipeTransfer.plan(container, player.inventory, recipe.value, maxTransfer) == null) {
			return transferHelper.createUserErrorWithTooltip(Component.translatable("jei.tooltip.error.recipe.transfer.missing"))
		}

		if (doTransfer) {
			TransferEnchanterRecipePacket(container.containerId, recipe.id, maxTransfer).messageServer()
		}
		return null
	}
}