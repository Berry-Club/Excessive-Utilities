package dev.aaronhowser.mods.excessive_utilities.handler.grid_power

import java.util.*

class PlayerGrid @JvmOverloads constructor(
	val playerUuid: UUID,
	private val onChanged: () -> Unit = {}
) {

	private val gpProducers: MutableSet<GridPowerContribution> = mutableSetOf()
	private val gpConsumers: MutableSet<GridPowerContribution> = mutableSetOf()
	private val unmodifiableProducers: Set<GridPowerContribution> = Collections.unmodifiableSet(gpProducers)
	private val unmodifiableConsumers: Set<GridPowerContribution> = Collections.unmodifiableSet(gpConsumers)

	fun getProducers(): Set<GridPowerContribution> = unmodifiableProducers
	fun getConsumers(): Set<GridPowerContribution> = unmodifiableConsumers

	fun getCapacity(): Double = gpProducers.sumOf {
		val amount = it.getAmount()
		if (amount.isNaN()) 0.0 else amount
	}

	fun getUsage(): Double = gpConsumers.sumOf {
		val amount = it.getAmount()
		if (amount.isNaN()) 0.0 else amount
	}

	fun addProducer(producer: GridPowerContribution): Boolean {
		val added = gpProducers.add(producer)
		if (added) {
			onChanged()
		}
		return added
	}

	fun addConsumer(consumer: GridPowerContribution): Boolean {
		val added = gpConsumers.add(consumer)
		if (added) {
			onChanged()
		}
		return added
	}

	fun removeProducer(producer: GridPowerContribution): Boolean {
		val removed = gpProducers.remove(producer)
		if (removed) {
			onChanged()
		}
		return removed
	}

	fun removeConsumer(consumer: GridPowerContribution): Boolean {
		val removed = gpConsumers.remove(consumer)
		if (removed) {
			onChanged()
		}
		return removed
	}

	fun isEmpty() = gpProducers.isEmpty() && gpConsumers.isEmpty()

	fun tick() {
		val removedProducer = gpProducers.removeIf { !it.isStillValid() }
		val removedConsumer = gpConsumers.removeIf { !it.isStillValid() }
		if (removedProducer || removedConsumer) {
			onChanged()
		}
	}
}