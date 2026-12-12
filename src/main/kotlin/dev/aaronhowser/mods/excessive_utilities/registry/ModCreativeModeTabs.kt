package dev.aaronhowser.mods.excessive_utilities.registry

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isHolder
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.withComponent
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.withoutComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModItemLang
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.AngelRingItem
import dev.aaronhowser.mods.excessive_utilities.item.BiomeMarkerItem
import dev.aaronhowser.mods.excessive_utilities.item.SunCrystalItem
import dev.aaronhowser.mods.excessive_utilities.item.component.OpiniumCoreContentsComponent
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.item.BlockItem
import net.minecraft.world.item.CreativeModeTab
import net.minecraft.world.item.Item
import net.minecraft.world.item.Items
import net.neoforged.neoforge.registries.DeferredHolder
import net.neoforged.neoforge.registries.DeferredRegister
import java.util.function.Supplier

object ModCreativeModeTabs {

	val TABS_REGISTRY: DeferredRegister<CreativeModeTab> =
		DeferredRegister.create(BuiltInRegistries.CREATIVE_MODE_TAB, ExcessiveUtilities.MOD_ID)

	val MOD_TAB: DeferredHolder<CreativeModeTab, CreativeModeTab> = TABS_REGISTRY.register("creative_tab", Supplier {
		CreativeModeTab.builder()
			.title(ModItemLang.CREATIVE_TAB.toComponent())
			.icon { ModBlocks.ANGEL_BLOCK.toStack() }
			.displayItems { displayContext: CreativeModeTab.ItemDisplayParameters, output: CreativeModeTab.Output ->
				val regularItems = mutableListOf<Item>()
				val blockItems = mutableListOf<BlockItem>()

				for (deferred in ModItems.ITEM_REGISTRY.entries) {
					if (deferred.isHolder(ModItemTagsProvider.NOT_YET_IMPLEMENTED)) continue

					val item = deferred.get()
					if (item is BlockItem) {
						blockItems.add(item)
					} else {
						regularItems.add(item)
					}
				}

				for (item in regularItems) {
					if (item == ModItems.OPINIUM_CORE.get()) {
						for (tier in OpiniumCoreContentsComponent.getDefaultTiers()) {
							output.accept(tier.getStack())
						}

						var funnyTier = OpiniumCoreContentsComponent(
							Items.NETHERITE_BLOCK.defaultInstance,
							Items.DIAMOND_BLOCK.defaultInstance,
							Component.literal("Haha")
						)

						for (i in 0 until 2) {
							funnyTier = OpiniumCoreContentsComponent(
								funnyTier.getStack(),
								funnyTier.getStack(),
								Component.literal("Test Opinium Core Please Ignore")
							)
						}

						output.accept(funnyTier.getStack())

						continue
					}

					if (item == ModItems.ANGEL_RING.get()) {
						for (type in AngelRingItem.Type.entries) {
							output.accept(type.getStack())
						}

						continue
					}

					if (item == ModItems.HEATING_COIL.get()) {
						output.accept(item)
						output.accept(
							item.withComponent(
								ModDataComponents.ENERGY.get(),
								ServerConfig.CONFIG.heatingCoilMaxEnergy.get()
							)
						)

						continue
					}

					if (item == ModItems.SUN_CRYSTAL.get()) {
						output.accept(item)
						output.accept(
							item.withComponent(
								ModDataComponents.CHARGE.get(),
								SunCrystalItem.MAX_CHARGE
							)
						)

						continue
					}

					if (item == ModItems.DIVISION_SIGIL.get()) {
						val empty = ModItems.DIVISION_SIGIL
							.withComponent(ModDataComponents.REMAINING_USES.get(), 0)
						val inverted = ModItems.DIVISION_SIGIL
							.withoutComponent(ModDataComponents.REMAINING_USES.get())

						output.accept(item)
						output.accept(empty)
						output.accept(inverted)
						continue
					}

					output.accept(item)
				}

				for (blockItem in blockItems) {
					output.accept(blockItem)
				}

				output.accept(ModItems.BIOME_MARKER.get())
				output.acceptAll(BiomeMarkerItem.getAllCrystals(displayContext.holders))
			}
			.build()
	})

}