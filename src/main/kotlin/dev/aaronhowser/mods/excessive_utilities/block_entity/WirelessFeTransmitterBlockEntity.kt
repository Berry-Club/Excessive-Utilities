package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe.WirelessFeNetworkHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.IEnergyStorage
import java.util.Collections
import java.util.IdentityHashMap

class WirelessFeTransmitterBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.WIRELESS_FE_TRANSMITTER.get(), pos, blockState) {

	private val destinationCache: MutableList<Pair<BlockPos, Direction?>> = mutableListOf()
	private var connectionsDemandingPower: Int = 0

	fun getEnergyStorage(): IEnergyStorage? {
		val level = level as? ServerLevel ?: return null
		val uuid = ownerUuid ?: return null
		return WirelessFeNetworkHandler.get(level).getNetwork(uuid).energyStorage
	}

	override fun getGpUsage(): Double {
		val costPerConnection = ServerConfig.CONFIG.wirelessFeTransmitterGpCostPerConnection.get()
		return costPerConnection * connectionsDemandingPower
	}

	override fun serverTick(level: ServerLevel) {
		val networkEnergy = getEnergyStorage() ?: return
		if (level.gameTime % 20 == 0L) {
			recalculateDestinationCache(level)
		}

		var remainingEnergy = networkEnergy.energyStored
		connectionsDemandingPower = 0

		if (remainingEnergy > 0 && destinationCache.isNotEmpty()) {
			val gridBlocked = ServerConfig.CONFIG.wirelessFeTransmitterGpCostPerConnection.get() > 0.0 && isOverloaded()
			val transferRate = ServerConfig.CONFIG.wirelessFeTransmitterRate.get()
			val visitedDestinations = Collections.newSetFromMap(IdentityHashMap<IEnergyStorage, Boolean>())

			for ((destinationPos, side) in destinationCache) {
				if (remainingEnergy <= 0) break
				if (!level.isLoaded(destinationPos)) continue

				val destinationState = level.getBlockState(destinationPos)
				if (destinationState.isBlock(ModBlockTagsProvider.FE_TRANSMITTER_BLACKLIST)) continue

				@Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
				val destination = level.getCapability(Capabilities.EnergyStorage.BLOCK, destinationPos, side) ?: continue
				if (!destination.canReceive() || !visitedDestinations.add(destination)) continue

				val requested = minOf(transferRate, remainingEnergy)
				val accepted = destination.receiveEnergy(requested, gridBlocked)
				if (accepted <= 0) continue

				if (!gridBlocked) networkEnergy.extractEnergy(accepted, false)
				remainingEnergy -= accepted
				connectionsDemandingPower++
			}
		}

		super.serverTick(level)
	}


	fun recalculateDestinationCache(level: ServerLevel) {
		destinationCache.clear()

		val radius = ServerConfig.CONFIG.wirelessFeTransmitterRange.get()

		val blocks = BlockPos.betweenClosed(
			blockPos.offset(-radius, -radius, -radius),
			blockPos.offset(radius, radius, radius)
		)

		val directions = listOf(null, *Direction.entries.toTypedArray())

		posLoop@
		for (pos in blocks) {
			if (pos == blockPos) continue
			if (!level.isLoaded(pos)) continue

			val stateThere = level.getBlockState(pos)
			if (stateThere.isAir || !stateThere.hasBlockEntity()) continue
			if (stateThere.isBlock(ModBlockTagsProvider.FE_TRANSMITTER_BLACKLIST)) continue

			for (direction in directions) {
				@Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
				val energyHandler = level.getCapability(
					Capabilities.EnergyStorage.BLOCK,
					pos,
					direction
				)

				if (energyHandler != null && energyHandler.canReceive()) {
					destinationCache.add(pos.immutable() to direction)
					continue@posLoop
				}
			}
		}
	}

	companion object {
		fun getEnergyCapability(transmitter: WirelessFeTransmitterBlockEntity, direction: Direction?): IEnergyStorage? {
			return transmitter.getEnergyStorage()
		}

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: WirelessFeTransmitterBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)

			}
		}
	}

}