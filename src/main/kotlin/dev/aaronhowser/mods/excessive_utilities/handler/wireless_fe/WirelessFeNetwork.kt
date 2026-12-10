package dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe

import dev.aaronhowser.mods.excessive_utilities.block_entity.WirelessFeBatteryBlockEntity
import net.neoforged.neoforge.energy.IEnergyStorage
import java.util.*

class WirelessFeNetwork(
	val ownerUuid: UUID
) {

	private val batteries: MutableSet<WirelessFeBatteryBlockEntity> = mutableSetOf()

	fun addBattery(battery: WirelessFeBatteryBlockEntity) = batteries.add(battery)
	fun removeBattery(battery: WirelessFeBatteryBlockEntity) = batteries.remove(battery)

	val energyStorage: IEnergyStorage = NetworkEnergyStorage()

	private inner class NetworkEnergyStorage : IEnergyStorage {

		override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int = 0
		override fun canReceive(): Boolean = false

		override fun getEnergyStored(): Int {
			batteries.removeIf { it.isRemoved }
			return batteries.sumOf { it.energyStorage.energyStored.toLong() }
				.coerceAtMost(Int.MAX_VALUE.toLong())
				.toInt()
		}

		override fun getMaxEnergyStored(): Int {
			batteries.removeIf { it.isRemoved }
			return batteries.sumOf { it.energyStorage.maxEnergyStored.toLong() }
				.coerceAtMost(Int.MAX_VALUE.toLong())
				.toInt()
		}

		override fun canExtract(): Boolean {
			batteries.removeIf { it.isRemoved }
			for (battery in batteries) {
				if (battery.energyStorage.canExtract()) return true
			}

			return false
		}

		override fun extractEnergy(toExtract: Int, simulate: Boolean): Int {
			batteries.removeIf { it.isRemoved }
			var amountExtracted = 0

			for (battery in batteries) {
				if (amountExtracted >= toExtract) break

				val extracted = battery.energyStorage.extractEnergy(toExtract - amountExtracted, simulate)
				amountExtracted += extracted
			}

			return amountExtracted
		}

	}

}