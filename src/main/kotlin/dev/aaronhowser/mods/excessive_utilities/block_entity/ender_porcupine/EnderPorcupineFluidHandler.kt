package dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine

import net.minecraft.core.Direction
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.capability.IFluidHandler

class EnderPorcupineFluidHandler(
	private val porcupine: EnderPorcupineBlockEntity,
	private val direction: Direction?
) : IFluidHandler {

	override fun getTanks(): Int {
		return porcupine.withTargetFluidHandler(direction, 0) { it.tanks }
	}

	override fun getFluidInTank(tank: Int): FluidStack {
		return porcupine.withTargetFluidHandler(direction, FluidStack.EMPTY) { it.getFluidInTank(tank) }
	}

	override fun getTankCapacity(tank: Int): Int {
		return porcupine.withTargetFluidHandler(direction, 0) { it.getTankCapacity(tank) }
	}

	override fun isFluidValid(tank: Int, stack: FluidStack): Boolean {
		return porcupine.withTargetFluidHandler(direction, false) { it.isFluidValid(tank, stack) }
	}

	override fun fill(resource: FluidStack, action: IFluidHandler.FluidAction): Int {
		return porcupine.withTargetFluidHandler(direction, 0) { it.fill(resource, action) }
	}

	override fun drain(resource: FluidStack, action: IFluidHandler.FluidAction): FluidStack {
		return porcupine.withTargetFluidHandler(direction, FluidStack.EMPTY) { it.drain(resource, action) }
	}

	override fun drain(maxDrain: Int, action: IFluidHandler.FluidAction): FluidStack {
		return porcupine.withTargetFluidHandler(direction, FluidStack.EMPTY) { it.drain(maxDrain, action) }
	}

}