package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponentMap
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.NbtOps
import net.minecraft.resources.RegistryOps
import net.minecraft.world.item.enchantment.ItemEnchantments
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState

class SpikeBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.SPIKE.get(), pos, blockState) {

	var enchantments: ItemEnchantments = ItemEnchantments.EMPTY
		set(value) {
			if (field == value) return
			field = value
			setChanged()
		}

	override fun applyImplicitComponents(componentInput: DataComponentInput) {
		super.applyImplicitComponents(componentInput)
		val stackEnchantments = componentInput.get(DataComponents.ENCHANTMENTS)
		if (stackEnchantments != null && !stackEnchantments.isEmpty) {
			enchantments = stackEnchantments
		}
	}

	override fun collectImplicitComponents(components: DataComponentMap.Builder) {
		super.collectImplicitComponents(components)
		if (!enchantments.isEmpty) {
			components.set(DataComponents.ENCHANTMENTS, enchantments)
		}
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		if (!enchantments.isEmpty) {
			val ops = RegistryOps.create(NbtOps.INSTANCE, registries)
			ItemEnchantments.CODEC.encodeStart(ops, enchantments).result().ifPresent { encoded ->
				tag.put(ENCHANTMENTS_NBT, encoded)
			}
		}
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		if (tag.contains(ENCHANTMENTS_NBT)) {
			val ops = RegistryOps.create(NbtOps.INSTANCE, registries)
			enchantments = ItemEnchantments.CODEC.parse(ops, tag.get(ENCHANTMENTS_NBT))
				.result()
				.orElse(ItemEnchantments.EMPTY)
		} else {
			enchantments = ItemEnchantments.EMPTY
		}
	}

	companion object {
		const val ENCHANTMENTS_NBT = "Enchantments"
	}

}
