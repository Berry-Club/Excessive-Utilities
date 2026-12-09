package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.block_entity.SyncingBlockEntity
import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.ConfigurableFluidTank
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.component.DataComponentMap
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.Clearable
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockAndTintGetter
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.SimpleFluidContent
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import java.util.function.IntSupplier

class DrumBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : SyncingBlockEntity(ModBlockEntityTypes.DRUM.get(), pos, blockState), Clearable {

	override val syncImmediately: Boolean = true

	private val capacityGetter: IntSupplier =
		when (blockState.block) {
			ModBlocks.STONE_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.stoneDrumCapacity.get() }
			ModBlocks.IRON_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.ironDrumCapacity.get() }
			ModBlocks.REINFORCED_LARGE_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.reinforcedLargeDrumCapacity.get() }
			ModBlocks.DEMONICALLY_GARGANTUAN_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.demonicallyGargantuanDrumCapacity.get() }
			ModBlocks.BEDROCKIUM_DRUM.get() -> IntSupplier { ServerConfig.CONFIG.bedrockDrumCapacity.get() }
			ModBlocks.CREATIVE_DRUM.get() -> IntSupplier { Int.MAX_VALUE }

			else -> IntSupplier { 0 }
		}

	private val isCreative: Boolean = blockState.block == ModBlocks.CREATIVE_DRUM.get()

	fun isCreativeDrum(): Boolean = isCreative

	val tank: ConfigurableFluidTank =
		object : ConfigurableFluidTank(capacityGetter) {
			override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
				if (isCreative) {
					if (resource.isEmpty) return 0
					if (fluid.isEmpty) {
						if (action.execute()) {
							setFromFluidContent(SimpleFluidContent.copyOf(resource.copyWithAmount(Int.MAX_VALUE / 2)))
						}
						return resource.amount
					}
					return if (FluidStack.isSameFluidSameComponents(fluid, resource)) resource.amount else 0
				}

				return super.fill(resource, action)
			}

			override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack {
				if (isCreative) {
					if (fluid.isEmpty || maxDrain <= 0) return FluidStack.EMPTY
					return fluid.copyWithAmount(maxDrain)
				}

				return super.drain(maxDrain, action)
			}

			override fun onContentsChanged() {
				setChanged()
			}
		}

	override fun clearContent() {
		if (isCreative) {
			tank.setFromFluidContent(SimpleFluidContent.EMPTY)
		} else {
			tank.drain(Int.MAX_VALUE, IFluidHandler.FluidAction.EXECUTE)
		}
	}

	override fun applyImplicitComponents(componentInput: DataComponentInput) {
		val tankComponent = componentInput.get(ModDataComponents.TANK)
		if (tankComponent != null) {
			tank.setFromFluidContent(tankComponent)
		}
	}

	override fun collectImplicitComponents(components: DataComponentMap.Builder) {
		components.set(ModDataComponents.TANK, SimpleFluidContent.copyOf(tank.copy()))
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		tank.addToTag(registries, tag)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		tank.loadFromTag(registries, tag)
	}

	companion object {
		fun getFluidCapability(blockEntity: DrumBlockEntity, direction: Direction?): IFluidHandler {
			return blockEntity.tank
		}

		fun getBlockColor(
			state: BlockState,
			level: BlockAndTintGetter?,
			pos: BlockPos?,
			tintIndex: Int
		): Int {
			if (tintIndex != 1 || level == null || pos == null) return 0xFFFFFFFF.toInt()

			val blockEntity = level.getBlockEntity(pos)
			if (blockEntity !is DrumBlockEntity) return 0xFFFFFFFF.toInt()

			val fluid = blockEntity.tank.fluid
			if (fluid.isEmpty) return 0xFFFFFFFF.toInt()
			return AaronClientUtil.getFluidColor(fluid.fluid)
		}

		fun getItemStackColor(
			itemStack: ItemStack,
			tintIndex: Int
		): Int {
			if (tintIndex != 1) return 0xFFFFFFFF.toInt()
			val content = itemStack.get(ModDataComponents.TANK) ?: return 0xFFFFFFFF.toInt()
			if (content.isEmpty) return 0xFFFFFFFF.toInt()

			return AaronClientUtil.getFluidColor(content.fluid)
		}
	}

}