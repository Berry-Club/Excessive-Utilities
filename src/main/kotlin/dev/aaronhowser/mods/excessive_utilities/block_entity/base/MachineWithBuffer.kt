package dev.aaronhowser.mods.excessive_utilities.block_entity.base

import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Container
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.ItemHandlerHelper

interface MachineWithBuffer {

	fun collectReceivingItemHandlers(level: ServerLevel): Collection<IItemHandler>

	fun pushOutItems(
		level: ServerLevel,
		bufferContainer: Container,
		bufferItemHandler: IItemHandler
	) {
		if (bufferContainer.isEmpty) return

		val targets = collectReceivingItemHandlers(level)
		for (target in targets) {
			if (bufferContainer.isEmpty) break

			for (slot in 0 until bufferItemHandler.slots) {
				val stack = bufferItemHandler.getStackInSlot(slot)
				if (stack.isEmpty) continue

				// These private buffers allow unrestricted extraction. Offer a copy and
				// debit exactly what the destination kept, even if its simulation lies.
				val offered = bufferItemHandler.extractItem(slot, stack.count, true)
				if (offered.isEmpty) continue
				val count = offered.count
				val remainder = ItemHandlerHelper.insertItemStacked(target, offered, false)
				val accepted = (count - remainder.count).coerceIn(0, count)
				if (accepted > 0) bufferItemHandler.extractItem(slot, accepted, false)
			}
		}

	}

}