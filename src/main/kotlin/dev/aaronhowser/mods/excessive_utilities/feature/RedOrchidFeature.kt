package dev.aaronhowser.mods.excessive_utilities.feature

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.shuffle
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.SectionPos
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.CropBlock
import net.minecraft.world.level.levelgen.feature.Feature
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration
import net.neoforged.neoforge.common.Tags

class RedOrchidFeature : Feature<NoneFeatureConfiguration>(NoneFeatureConfiguration.CODEC) {

	// I hate this lmao
	// But I'm pretty sure the alternative is mixing in to the ore placement thing
	// and THAT sounds like a horrible idea
	override fun place(context: FeaturePlaceContext<NoneFeatureConfiguration>): Boolean {
		val origin = context.origin()
		val chunkPos = ChunkPos(origin)

		val level = context.level()

		val random = context.random()
		val candidates = mutableListOf<BlockPos>()

		val minY = maxOf(level.minBuildHeight, MIN_REDSTONE_ORE_Y)
		val maxY = minOf(level.maxBuildHeight - 2, MAX_REDSTONE_ORE_Y)
		if (minY > maxY) return false

		val chunk = level.getChunk(chunkPos.x, chunkPos.z)
		val minSection = chunk.getSectionIndex(minY)
		val maxSection = chunk.getSectionIndex(maxY)
		val baseX = chunkPos.minBlockX
		val baseZ = chunkPos.minBlockZ
		val abovePos = BlockPos.MutableBlockPos()

		for (sectionIndex in minSection..maxSection) {
			val section = chunk.getSection(sectionIndex)
			if (section.hasOnlyAir()) continue
			if (!section.maybeHas { it.`is`(Tags.Blocks.ORES_REDSTONE) }) continue

			val sectionMinY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(sectionIndex))
			val startY = maxOf(minY, sectionMinY)
			val endY = minOf(maxY, sectionMinY + 15)

			for (y in startY..endY) {
				val localY = y - sectionMinY
				for (localZ in 0 until 16) {
					val worldZ = baseZ + localZ
					for (localX in 0 until 16) {
						if (!section.getBlockState(localX, localY, localZ).`is`(Tags.Blocks.ORES_REDSTONE)) continue

						val worldX = baseX + localX
						val isEmptyAbove = if (localY < 15) {
							section.getBlockState(localX, localY + 1, localZ).isAir
						} else {
							abovePos.set(worldX, y + 1, worldZ)
							level.isEmptyBlock(abovePos)
						}
						if (!isEmptyAbove) continue

						abovePos.set(worldX, y + 1, worldZ)
						candidates += abovePos.immutable()
					}
				}
			}
		}

		if (candidates.isEmpty()) return false
		// Match BlockPos.betweenClosed ordering before the seeded shuffle.
		candidates.sortWith(compareBy<BlockPos>({ it.z }, { it.y }, { it.x }))
		candidates.shuffle(random)

		var placed = false
		val redOrchid = ModBlocks.RED_ORCHID.get()
		val fullyGrownRedOrchid = redOrchid.defaultBlockState()
			.setValue(CropBlock.AGE, redOrchid.maxAge)

		for (orchidPos in candidates.take(MAX_ORCHIDS_PER_CHUNK)) {
			if (!fullyGrownRedOrchid.canSurvive(level, orchidPos)) continue

			level.setBlock(orchidPos, fullyGrownRedOrchid, Block.UPDATE_CLIENTS)
			placed = true
		}

		return placed
	}

	companion object {
		const val MAX_ORCHIDS_PER_CHUNK = 3
		const val MIN_REDSTONE_ORE_Y = -64
		const val MAX_REDSTONE_ORE_Y = 16
	}

}