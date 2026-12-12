package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.excessive_utilities.ChandelierCarrier
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import it.unimi.dsi.fastutil.longs.LongSet
import net.minecraft.core.BlockPos
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.entity.MobCategory
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent

class ChandelierBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.CHANDELIER.get(), pos, blockState) {

	override fun onLoad() {
		super.onLoad()
		val level = this.level
		if (level is ChandelierCarrier) {
			level.getChandelierPositions().add(this.worldPosition.asLong())
		}
	}

	override fun setRemoved() {
		super.setRemoved()
		val level = this.level
		if (level is ChandelierCarrier) {
			level.getChandelierPositions().remove(this.worldPosition.asLong())
		}
	}

	override fun clearRemoved() {
		super.clearRemoved()
		val level = this.level
		if (level is ChandelierCarrier) {
			level.getChandelierPositions().add(this.worldPosition.asLong())
		}
	}


	companion object {
		fun ChandelierCarrier.getChandelierPositions(): LongSet = this.`eu$getChandelierBlockPositions`()

		fun handleSpawnEvent(event: MobSpawnEvent.SpawnPlacementCheck) {
			if (event.result != MobSpawnEvent.SpawnPlacementCheck.Result.DEFAULT) return

			val level = event.level.level

			if (event.entityType.category == MobCategory.MONSTER) {
				val pos = event.pos
				if (shouldPreventSpawn(level, pos)) {
					event.result = MobSpawnEvent.SpawnPlacementCheck.Result.FAIL
				}
			}
		}

		fun shouldPreventSpawn(level: ServerLevel, pos: BlockPos): Boolean {
			if (level !is ChandelierCarrier) return false

			val positions = level.getChandelierPositions()
			if (positions.isEmpty()) return false

			val radius = ServerConfig.CONFIG.chandelierRadius.get().toDouble()
			val radiusSq = radius * radius
			val targetX = pos.x.toDouble()
			val targetY = pos.y.toDouble()
			val targetZ = pos.z.toDouble()

			synchronized(positions) {
				val iterator = positions.longIterator()
				while (iterator.hasNext()) {
					val packedPos = iterator.nextLong()
					val dx = BlockPos.getX(packedPos) - targetX
					val dy = BlockPos.getY(packedPos) - targetY
					val dz = BlockPos.getZ(packedPos) - targetZ
					if (dx * dx + dy * dy + dz * dz < radiusSq) {
						return true
					}
				}
			}

			return false
		}
	}

}