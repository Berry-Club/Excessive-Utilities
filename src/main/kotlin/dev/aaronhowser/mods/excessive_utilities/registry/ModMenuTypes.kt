package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.registry.AaronMenuTypesRegistry
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.bag_of_holding.BagOfHoldingMenu
import dev.aaronhowser.mods.excessive_utilities.menu.bag_of_holding.BagOfHoldingScreen
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherMenu
import dev.aaronhowser.mods.excessive_utilities.menu.crusher.CrusherScreen
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterScreen
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyMenu
import dev.aaronhowser.mods.excessive_utilities.menu.ender_frequency.EnderFrequencyScreen
import dev.aaronhowser.mods.excessive_utilities.menu.ender_porcupine.EnderPorcupineMenu
import dev.aaronhowser.mods.excessive_utilities.menu.ender_porcupine.EnderPorcupineScreen
import dev.aaronhowser.mods.excessive_utilities.menu.energy_transfer_node.EnergyTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.energy_transfer_node.EnergyTransferNodeScreen
import dev.aaronhowser.mods.excessive_utilities.menu.flat_transfer_node.FlatTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.flat_transfer_node.FlatTransferNodeScreen
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_filter_menu.FluidFilterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_filter_menu.FluidFilterScreen
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_transfer_node.FluidTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.fluid_transfer_node.FluidTransferNodeScreen
import dev.aaronhowser.mods.excessive_utilities.menu.item_filter_menu.ItemFilterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.item_filter_menu.ItemFilterScreen
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.item_fluid_generator.ItemFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.item_transfer_node.ItemTransferNodeMenu
import dev.aaronhowser.mods.excessive_utilities.menu.item_transfer_node.ItemTransferNodeScreen
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical_miner.MechanicalMinerMenu
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical_miner.MechanicalMinerScreen
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical_user.MechanicalUserMenu
import dev.aaronhowser.mods.excessive_utilities.menu.mechanical_user.MechanicalUserScreen
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedMenu
import dev.aaronhowser.mods.excessive_utilities.menu.qed.QedScreen
import dev.aaronhowser.mods.excessive_utilities.menu.quantum_quarry.QuantumQuarryMenu
import dev.aaronhowser.mods.excessive_utilities.menu.quantum_quarry.QuantumQuarryScreen
import dev.aaronhowser.mods.excessive_utilities.menu.resonator.ResonatorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.resonator.ResonatorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineMenu
import dev.aaronhowser.mods.excessive_utilities.menu.simple_machine.SimpleMachineScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_fluid_generator.SingleFluidGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator.SingleItemGeneratorScreen
import dev.aaronhowser.mods.excessive_utilities.menu.single_slot.SingleSlotMenu
import dev.aaronhowser.mods.excessive_utilities.menu.single_slot.SingleSlotScreen
import dev.aaronhowser.mods.excessive_utilities.menu.trash_can.FluidTrashCanMenu
import dev.aaronhowser.mods.excessive_utilities.menu.trash_can.FluidTrashCanScreen
import dev.aaronhowser.mods.excessive_utilities.menu.trash_can.TrashCanMenu
import dev.aaronhowser.mods.excessive_utilities.menu.trash_can.TrashCanScreen
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.world.inventory.MenuType
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister

object ModMenuTypes : AaronMenuTypesRegistry() {

	val MENU_TYPE_REGISTRY: DeferredRegister<MenuType<*>> =
		DeferredRegister.create(BuiltInRegistries.MENU, ExcessiveUtilities.MOD_ID)

	override fun getMenuTypeRegistry(): DeferredRegister<MenuType<*>> = MENU_TYPE_REGISTRY

	val FLAT_TRANSFER_NODE: DeferredHolder<MenuType<*>, MenuType<FlatTransferNodeMenu>> =
		register("flat_transfer_node") { IMenuTypeExtension.create(FlatTransferNodeMenu::fromNetwork) }
	val ITEM_TRANSFER_NODE: DeferredHolder<MenuType<*>, MenuType<ItemTransferNodeMenu>> =
		register("item_transfer_node", ::ItemTransferNodeMenu)
	val FLUID_TRANSFER_NODE: DeferredHolder<MenuType<*>, MenuType<FluidTransferNodeMenu>> =
		register("fluid_transfer_node") { IMenuTypeExtension.create(FluidTransferNodeMenu::fromNetwork) }
	val ENERGY_TRANSFER_NODE: DeferredHolder<MenuType<*>, MenuType<EnergyTransferNodeMenu>> =
		register("energy_transfer_node", ::EnergyTransferNodeMenu)
	val SINGLE_SLOT: DeferredHolder<MenuType<*>, MenuType<SingleSlotMenu>> =
		register("single_slot", ::SingleSlotMenu)
	val RESONATOR: DeferredHolder<MenuType<*>, MenuType<ResonatorMenu>> =
		register("resonator", ::ResonatorMenu)
	val SINGLE_ITEM_GENERATOR: DeferredHolder<MenuType<*>, MenuType<SingleItemGeneratorMenu>> =
		register("single_item_generator", ::SingleItemGeneratorMenu)
	val SINGLE_FLUID_GENERATOR: DeferredHolder<MenuType<*>, MenuType<SingleFluidGeneratorMenu>> =
		register("single_fluid_generator") { IMenuTypeExtension.create(SingleFluidGeneratorMenu::fromNetwork) }
	val ITEM_FLUID_GENERATOR: DeferredHolder<MenuType<*>, MenuType<ItemFluidGeneratorMenu>> =
		register("item_fluid_generator") { IMenuTypeExtension.create(ItemFluidGeneratorMenu::fromNetwork) }
	val QED: DeferredHolder<MenuType<*>, MenuType<QedMenu>> =
		register("qed", ::QedMenu)
	val SIMPLE_MACHINE: DeferredHolder<MenuType<*>, MenuType<SimpleMachineMenu>> =
		register("simple_machine", ::SimpleMachineMenu)
	val ITEM_FILTER: DeferredHolder<MenuType<*>, MenuType<ItemFilterMenu>> =
		register("item_filter") { IMenuTypeExtension.create(::ItemFilterMenu) }
	val FLUID_FILTER: DeferredHolder<MenuType<*>, MenuType<FluidFilterMenu>> =
		register("fluid_filter") { IMenuTypeExtension.create(::FluidFilterMenu) }
	val ENDER_PORCUPINE: DeferredHolder<MenuType<*>, MenuType<EnderPorcupineMenu>> =
		register("ender_porcupine", ::EnderPorcupineMenu)
	val ENCHANTER: DeferredHolder<MenuType<*>, MenuType<EnchanterMenu>> =
		register("enchanter", ::EnchanterMenu)
	val QUANTUM_QUARRY: DeferredHolder<MenuType<*>, MenuType<QuantumQuarryMenu>> =
		register("quantum_quarry", ::QuantumQuarryMenu)
	val CRUSHER: DeferredHolder<MenuType<*>, MenuType<CrusherMenu>> =
		register("crusher", ::CrusherMenu)
	val ENDER_FREQUENCY: DeferredHolder<MenuType<*>, MenuType<EnderFrequencyMenu>> =
		register("ender_frequency") { IMenuTypeExtension.create(EnderFrequencyMenu::fromNetwork) }
	val MECHANICAL_MINER: DeferredHolder<MenuType<*>, MenuType<MechanicalMinerMenu>> =
		register("mechanical_miner", ::MechanicalMinerMenu)
	val MECHANICAL_USER: DeferredHolder<MenuType<*>, MenuType<MechanicalUserMenu>> =
		register("mechanical_user", ::MechanicalUserMenu)
	val TRASH_CAN: DeferredHolder<MenuType<*>, MenuType<TrashCanMenu>> =
		register("trash_can", TrashCanMenu::trashCan)
	val TRASH_CHEST: DeferredHolder<MenuType<*>, MenuType<TrashCanMenu>> =
		register("trash_chest", TrashCanMenu::trashChest)
	val FLUID_TRASH_CAN: DeferredHolder<MenuType<*>, MenuType<FluidTrashCanMenu>> =
		register("fluid_trash_can", ::FluidTrashCanMenu)
	val BAG_OF_HOLDING: DeferredHolder<MenuType<*>, MenuType<BagOfHoldingMenu>> =
		register("bag_of_holding") { IMenuTypeExtension.create(BagOfHoldingMenu::fromNetwork) }

	override fun registerScreens(event: RegisterMenuScreensEvent) {
		event.register(BAG_OF_HOLDING.get(), ::BagOfHoldingScreen)
		event.register(FLAT_TRANSFER_NODE.get(), ::FlatTransferNodeScreen)
		event.register(ITEM_TRANSFER_NODE.get(), ::ItemTransferNodeScreen)
		event.register(FLUID_TRANSFER_NODE.get(), ::FluidTransferNodeScreen)
		event.register(ENERGY_TRANSFER_NODE.get(), ::EnergyTransferNodeScreen)
		event.register(SINGLE_SLOT.get(), ::SingleSlotScreen)
		event.register(RESONATOR.get(), ::ResonatorScreen)
		event.register(SINGLE_ITEM_GENERATOR.get(), ::SingleItemGeneratorScreen)
		event.register(SINGLE_FLUID_GENERATOR.get(), ::SingleFluidGeneratorScreen)
		event.register(ITEM_FLUID_GENERATOR.get(), ::ItemFluidGeneratorScreen)
		event.register(QED.get(), ::QedScreen)
		event.register(SIMPLE_MACHINE.get(), ::SimpleMachineScreen)
		event.register(ITEM_FILTER.get(), ::ItemFilterScreen)
		event.register(FLUID_FILTER.get(), ::FluidFilterScreen)
		event.register(ENDER_PORCUPINE.get(), ::EnderPorcupineScreen)
		event.register(ENCHANTER.get(), ::EnchanterScreen)
		event.register(QUANTUM_QUARRY.get(), ::QuantumQuarryScreen)
		event.register(CRUSHER.get(), ::CrusherScreen)
		event.register(ENDER_FREQUENCY.get(), ::EnderFrequencyScreen)
		event.register(MECHANICAL_MINER.get(), ::MechanicalMinerScreen)
		event.register(MECHANICAL_USER.get(), ::MechanicalUserScreen)
		event.register(TRASH_CAN.get(), ::TrashCanScreen)
		event.register(TRASH_CHEST.get(), ::TrashCanScreen)
		event.register(FLUID_TRASH_CAN.get(), ::FluidTrashCanScreen)
	}

}