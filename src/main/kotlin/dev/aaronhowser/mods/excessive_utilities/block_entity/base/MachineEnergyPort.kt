package dev.aaronhowser.mods.excessive_utilities.block_entity.base

import net.minecraft.world.level.block.entity.BlockEntity
import net.neoforged.neoforge.energy.IEnergyStorage

/** Internal processing already marks the owner changed. Account for external transfers here. */
internal class MachineEnergyPort(
	private val owner: BlockEntity,
	private val storage: IEnergyStorage
) : IEnergyStorage by storage {

	override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int {
		if (toReceive <= 0) return 0
		val received = storage.receiveEnergy(toReceive, simulate)
		if (!simulate && received > 0) owner.setChanged()
		return received
	}

	override fun extractEnergy(toExtract: Int, simulate: Boolean): Int {
		if (toExtract <= 0) return 0
		val extracted = storage.extractEnergy(toExtract, simulate)
		if (!simulate && extracted > 0) owner.setChanged()
		return extracted
	}
}
