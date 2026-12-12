package dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine

import net.minecraft.core.Direction
import net.neoforged.neoforge.energy.IEnergyStorage

class EnderPorcupineEnergyStorage(
	private val porcupine: EnderPorcupineBlockEntity,
	private val direction: Direction?
) : IEnergyStorage {

	override fun receiveEnergy(maxReceive: Int, simulate: Boolean): Int {
		return porcupine.withTargetEnergyHandler(direction, 0) { it.receiveEnergy(maxReceive, simulate) }
	}

	override fun extractEnergy(maxExtract: Int, simulate: Boolean): Int {
		return porcupine.withTargetEnergyHandler(direction, 0) { it.extractEnergy(maxExtract, simulate) }
	}

	override fun getEnergyStored(): Int {
		return porcupine.withTargetEnergyHandler(direction, 0) { it.energyStored }
	}

	override fun getMaxEnergyStored(): Int {
		return porcupine.withTargetEnergyHandler(direction, 0) { it.maxEnergyStored }
	}

	override fun canExtract(): Boolean {
		return porcupine.withTargetEnergyHandler(direction, false) { it.canExtract() }
	}

	override fun canReceive(): Boolean {
		return porcupine.withTargetEnergyHandler(direction, false) { it.canReceive() }
	}

}