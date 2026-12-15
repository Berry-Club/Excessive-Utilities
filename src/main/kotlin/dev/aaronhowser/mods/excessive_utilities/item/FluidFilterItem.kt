package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isServerSide
import dev.aaronhowser.mods.excessive_utilities.item.component.FluidFilterComponent
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_filter_menu.FluidFilterMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.ChatFormatting
import net.minecraft.core.NonNullList
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.SimpleMenuProvider
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.MenuConstructor
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.Level
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidUtil

class FluidFilterItem(properties: Properties) : Item(properties) {

	override fun use(
		level: Level,
		player: Player,
		usedHand: InteractionHand
	): InteractionResultHolder<ItemStack?> {
		val usedStack = player.getItemInHand(usedHand)

		if (level.isServerSide) {
			val menuConstructor = MenuConstructor { containerId, playerInventory, player ->
				FluidFilterMenu(containerId, playerInventory, usedHand)
			}

			val provider = SimpleMenuProvider(menuConstructor, usedStack.hoverName)
			player.openMenu(provider) { data -> data.writeEnum(usedHand) }
		}

		return InteractionResultHolder.sidedSuccess(usedStack, level.isClientSide)
	}

	override fun appendHoverText(
		stack: ItemStack,
		context: TooltipContext,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val filterComponent = getFilterComponent(stack)
		for (flag in filterComponent.flags) {
			val component = flag.getMessage(true).withStyle(ChatFormatting.BLUE)
			tooltipComponents.add(component)
		}

		val filterStacks = filterComponent.getItems()

		for (y in 0 until 4) {
			val names = mutableListOf<Component>()

			for (x in 0 until 4) {
				val slot = y * 4 + x
				val ghostStack = filterStacks.getOrNull(slot) ?: continue
				if (ghostStack.isEmpty) continue

				if (ghostStack.isItem(ModItems.FLUID_FILTER)) {
					names.add(ghostStack.hoverName)
				} else {
					val fluidStack = FluidUtil.getFluidContained(ghostStack).orElse(FluidStack.EMPTY)
					if (!fluidStack.isEmpty) {
						names.add(fluidStack.hoverName)
					}
				}
			}

			if (names.isEmpty()) continue

			val component = Component.empty()
			for ((i, name) in names.withIndex()) {
				component.append(name)

				if (i < names.size - 1) {
					component.append(Component.literal(", "))
				}
			}

			tooltipComponents.add(component)
		}
	}

	companion object {
		fun getFilterComponent(filterStack: ItemStack): FluidFilterComponent {
			return filterStack.get(ModDataComponents.FLUID_FILTER) ?: FluidFilterComponent()
		}

		fun setFlags(filterStack: ItemStack, flags: List<FluidFilterComponent.Flag>) {
			val currentComponent = getFilterComponent(filterStack)
			val newComponent = currentComponent.withFlags(flags)
			filterStack.set(ModDataComponents.FLUID_FILTER, newComponent)
		}

		fun setStack(filterStack: ItemStack, slot: Int, stackToPlace: ItemStack): Boolean {
			if (slot !in 0 until FluidFilterComponent.CONTAINER_SIZE) return false

			val currentComponent = getFilterComponent(filterStack)
			val newComponent = currentComponent.withSetItem(slot, stackToPlace)

			filterStack.set(ModDataComponents.FLUID_FILTER, newComponent)
			return true
		}

		fun getFilterItems(filterStack: ItemStack): NonNullList<ItemStack> {
			val component = getFilterComponent(filterStack)
			return component.getItems()
		}

		@JvmOverloads
		fun passesFilter(filterStack: ItemStack, checkedStack: FluidStack, depth: Int = 0): Boolean {
			if (depth >= FluidFilterComponent.MAX_NESTING_DEPTH) return false
			val component = getFilterComponent(filterStack)
			return component.passesFilter(checkedStack, depth)
		}
	}

}