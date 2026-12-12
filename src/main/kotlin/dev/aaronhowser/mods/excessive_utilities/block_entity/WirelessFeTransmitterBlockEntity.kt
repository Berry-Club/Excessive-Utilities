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
import java.util.*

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
		val minX = blockPos.x - radius
		val maxX = blockPos.x + radius
		val minY = blockPos.y - radius
		val maxY = blockPos.y + radius
		val minZ = blockPos.z - radius
		val maxZ = blockPos.z + radius

		val minChunkX = minX shr 4
		val maxChunkX = maxX shr 4
		val minChunkZ = minZ shr 4
		val maxChunkZ = maxZ shr 4

		// Snapshot positions before capability queries. Providers may mutate a chunk.
		val candidates = mutableListOf<BlockPos>()
		for (chunkX in minChunkX..maxChunkX) {
			for (chunkZ in minChunkZ..maxChunkZ) {
				val chunk = level.chunkSource.getChunkNow(chunkX, chunkZ) ?: continue
				for (pos in chunk.blockEntitiesPos) {
					if (pos == blockPos) continue
					if (pos.x !in minX..maxX || pos.y !in minY..maxY || pos.z !in minZ..maxZ) continue
					candidates += pos.immutable()
				}
			}
		}

		// BlockPos.betweenClosed advances X first. Keep the same priority when FE is scarce.
		candidates.sortWith(compareBy<BlockPos>({ it.z }, { it.y }, { it.x }))
		for (pos in candidates) {
			if (!level.isLoaded(pos)) continue
			val stateThere = level.getBlockState(pos)
			if (stateThere.isAir || !stateThere.hasBlockEntity()) continue
			if (stateThere.isBlock(ModBlockTagsProvider.FE_TRANSMITTER_BLACKLIST)) continue

			for (direction in DIRECTIONS) {
				@Suppress("NULLABILITY_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
				val handler = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, direction)
				if (handler != null && handler.canReceive()) {
					destinationCache.add(pos to direction)
					break
				}
			}
		}
	}

	companion object {
		private val DIRECTIONS: Array<Direction?> = arrayOf(null, *Direction.entries.toTypedArray())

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