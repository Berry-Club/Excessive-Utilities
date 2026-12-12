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

	val isCreativeDrum = blockState.block == ModBlocks.CREATIVE_DRUM.get()

	val tank: ConfigurableFluidTank =
		object : ConfigurableFluidTank(capacityGetter) {
			override fun getFluid(): FluidStack {
				val storedFluid = super.getFluid()
				if (!isCreativeDrum || storedFluid.isEmpty || storedFluid.amount == capacity) return storedFluid

				return storedFluid.copyWithAmount(capacity)
			}

			override fun getFluidAmount(): Int {
				val storedAmount = super.getFluidAmount()
				return if (isCreativeDrum && storedAmount > 0) capacity else storedAmount
			}

			override fun getFluidInTank(tank: Int): FluidStack = fluid

			override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
				if (!isCreativeDrum) return super.fill(resource, action)
				if (resource.isEmpty) return 0

				val storedFluid = super.getFluid()
				if (!storedFluid.isEmpty && !FluidStack.isSameFluidSameComponents(storedFluid, resource)) return 0

				if (storedFluid.isEmpty && action.execute()) {
					setFromFluidContent(SimpleFluidContent.copyOf(resource.copyWithAmount(capacity)))
				}

				return resource.amount
			}

			override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack {
				if (!isCreativeDrum) return super.drain(maxDrain, action)
				if (maxDrain <= 0) return FluidStack.EMPTY

				return super.getFluid().copyWithAmount(maxDrain)
			}

			override fun onContentsChanged() {
				setChanged()
			}
		}

	override fun clearContent() {
		if (isCreativeDrum) {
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
		val fluid = tank.fluid
		if (!fluid.isEmpty) {
			components.set(ModDataComponents.TANK, SimpleFluidContent.copyOf(fluid))
		}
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