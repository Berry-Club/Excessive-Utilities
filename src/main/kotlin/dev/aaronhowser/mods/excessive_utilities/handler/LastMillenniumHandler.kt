package dev.aaronhowser.mods.excessive_utilities.handler

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toBlockPos
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toChunkPos
import dev.aaronhowser.mods.aaron.misc.AaronUtil
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.ai.memory.MemoryModuleType
import net.minecraft.world.entity.npc.Villager
import net.minecraft.world.entity.npc.VillagerProfession
import net.minecraft.world.item.Items
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings
import net.minecraft.world.level.saveddata.SavedData
import net.minecraft.world.phys.AABB
import java.util.*

class LastMillenniumHandler : SavedData() {

	private val playerChunks: MutableMap<UUID, ChunkPos> = mutableMapOf()

	fun teleportIntoDimension(entity: Entity, target: UUID) {
		val level = entity.level() as? ServerLevel ?: return
		val chunkPos = getChunk(target)

		val data = entity.persistentData
		val returnInfo = CompoundTag()
		returnInfo.putString(FROM_DIM, level.dimension().location().toString())
		returnInfo.putLong(FROM_POS, entity.blockPosition().asLong())
		data.put(PLAYER_RETURN_INFO, returnInfo)

		val targetLevel = getLastMillenniumLevel(level)

		placeStructureIfNeeded(targetLevel, chunkPos)

		val targetPos = chunkPos.getMiddleBlockPosition(64).bottomCenter

		entity.teleportTo(
			targetLevel,
			targetPos.x,
			targetPos.y,
			targetPos.z,
			emptySet(),
			entity.yRot,
			entity.xRot,
		)
	}

	private fun placeStructureIfNeeded(tlmLevel: ServerLevel, chunkPos: ChunkPos) {
		val minPos = chunkPos.worldPosition.atY(63)
		val portalPos = minPos.offset(8, 0, 8)

		val blockState = tlmLevel.getBlockState(portalPos)
		if (blockState.isBlock(ModBlocks.LAST_MILLENNIUM_PORTAL)) return

		val structure = tlmLevel.structureManager.get(STRUCTURE).get()

		structure.placeInWorld(
			tlmLevel,
			minPos,
			BlockPos.ZERO,
			StructurePlaceSettings(),
			tlmLevel.random,
			Block.UPDATE_ALL_IMMEDIATE
		)

		val searchArea = AABB(minPos.offset(-2, -2, -2).center, minPos.offset(18, 16, 18).center)
		for (villager in tlmLevel.getEntitiesOfClass(Villager::class.java, searchArea)) {
			configureLastVillager(villager)
		}
	}

	fun returnFromDimension(entity: Entity) {
		val level = entity.level() as? ServerLevel ?: return

		val data = entity.persistentData

		if (!data.contains(PLAYER_RETURN_INFO)) {
			val targetLevel = level.server.overworld()
			val spawnPos = targetLevel.sharedSpawnPos

			entity.teleportTo(
				targetLevel,
				spawnPos.x + 0.5,
				spawnPos.y.toDouble(),
				spawnPos.z + 0.5,
				emptySet(),
				entity.yRot,
				entity.xRot,
			)

			return
		}

		val returnInfo = data.getCompound(PLAYER_RETURN_INFO)

		val fromDimString = returnInfo.getString(FROM_DIM)
		val fromPosLong = returnInfo.getLong(FROM_POS)

		val fromDimKey = ResourceKey.create(
			Registries.DIMENSION,
			ResourceLocation.parse(fromDimString)
		)

		val fromPos = fromPosLong.toBlockPos()

		val targetLevel = level.server.getLevel(fromDimKey) ?: return

		data.remove(PLAYER_RETURN_INFO)

		entity.teleportTo(
			targetLevel,
			fromPos.x + 0.5,
			fromPos.y.toDouble(),
			fromPos.z + 0.5,
			emptySet(),
			entity.yRot,
			entity.xRot,
		)
	}

	fun getChunk(entity: Entity): ChunkPos {
		return getChunk(entity.uuid)
	}

	fun getChunk(uuid: UUID): ChunkPos {
		val existing = playerChunks[uuid]
		if (existing != null) {
			return existing
		}

		val chunkPos = getNextAvailableChunk()
		playerChunks[uuid] = chunkPos
		setDirty()
		return chunkPos
	}

	fun getAssignedChunk(uuid: UUID): ChunkPos? {
		return playerChunks[uuid]
	}

	fun getPlayerAtChunk(chunkPos: ChunkPos): UUID? {
		for ((playerUuid, assignedChunk) in playerChunks) {
			if (assignedChunk == chunkPos) return playerUuid
		}

		return null
	}

	fun assignChunk(uuid: UUID, chunkPos: ChunkPos): Boolean {
		val assignedPlayer = getPlayerAtChunk(chunkPos)
		if (assignedPlayer != null && assignedPlayer != uuid) return false

		if (playerChunks[uuid] == chunkPos) return true

		playerChunks[uuid] = chunkPos
		setDirty()
		return true
	}

	fun restoreChunk(uuid: UUID, chunkPos: ChunkPos): Boolean {
		val existingChunk = playerChunks[uuid]
		if (existingChunk != null) return existingChunk == chunkPos

		return assignChunk(uuid, chunkPos)
	}

	private fun getNextAvailableChunk(): ChunkPos {
		val chunksBetween = ServerConfig.CONFIG.tlmChunkDistance.get()
		val occupiedChunks = playerChunks.values.toSet()
		var nextIndex = 0

		while (true) {
			val (x, y) = AaronUtil.getGridSpiralPos(nextIndex)
			val chunkPos = ChunkPos(x * chunksBetween, y * chunksBetween)

			if (!occupiedChunks.contains(chunkPos)) return chunkPos

			nextIndex++
		}
	}

	override fun save(tag: CompoundTag, registries: HolderLookup.Provider): CompoundTag {
		val listTag = tag.getList(CHUNK_LIST_NBT, Tag.TAG_COMPOUND.toInt())

		for ((uuid, chunkPos) in playerChunks) {
			val chunkTag = CompoundTag()
			chunkTag.putUUID(PLAYER_NBT, uuid)
			chunkTag.putLong(CHUNK_NBT, chunkPos.toLong())
			listTag.add(chunkTag)
		}

		tag.put(CHUNK_LIST_NBT, listTag)
		return tag
	}

	companion object {
		const val SAVED_DATA_NAME = "eu_last_millennium"

		const val CHUNK_LIST_NBT = "Chunks"
		const val PLAYER_NBT = "Player"
		const val CHUNK_NBT = "Chunk"

		const val PLAYER_RETURN_INFO = "eu_tlm_return_info"
		const val FROM_DIM = "from_dimension"
		const val FROM_POS = "from_pos"
		const val LAST_VILLAGER_TAG = "eu_last_villager"
		const val LAST_VILLAGER_EMERALD_INTERVAL_TICKS = 20 * 60 * 5

		fun configureLastVillager(villager: Villager) {
			villager.setPersistenceRequired()
			villager.persistentData.putBoolean(LAST_VILLAGER_TAG, true)
			if (villager.villagerData.profession != VillagerProfession.NITWIT) {
				villager.villagerData = villager.villagerData.setProfession(VillagerProfession.NITWIT)
			}
			villager.brain.eraseMemory(MemoryModuleType.JOB_SITE)
			villager.brain.eraseMemory(MemoryModuleType.POTENTIAL_JOB_SITE)
		}

		fun tickLastVillager(entity: Entity) {
			if (entity !is Villager) return
			val level = entity.level() as? ServerLevel ?: return
			if (level.dimension() != LEVEL_KEY) return

			val isLastVillager = entity.persistentData.getBoolean(LAST_VILLAGER_TAG)
					|| entity.customName?.string == "The Last Villager"
			if (!isLastVillager) return

			if (!entity.persistentData.getBoolean(LAST_VILLAGER_TAG)
				|| entity.villagerData.profession != VillagerProfession.NITWIT
				|| entity.brain.hasMemoryValue(MemoryModuleType.JOB_SITE)
			) {
				configureLastVillager(entity)
			}

			if (entity.tickCount > 0 && entity.tickCount % LAST_VILLAGER_EMERALD_INTERVAL_TICKS == 0) {
				entity.spawnAtLocation(Items.EMERALD)
				entity.playSound(SoundEvents.VILLAGER_CELEBRATE, 0.7f, 1.0f)
			}
		}

		val STRUCTURE = ExcessiveUtilities.modResource("the_last_millennium")

		val LEVEL_KEY: ResourceKey<Level> =
			ResourceKey.create(Registries.DIMENSION, ExcessiveUtilities.modResource("the_last_millennium"))

		private fun load(tag: CompoundTag, provider: HolderLookup.Provider): LastMillenniumHandler {
			val data = LastMillenniumHandler()

			val listTag = tag.getList(CHUNK_LIST_NBT, Tag.TAG_COMPOUND.toInt())
			for (i in listTag.indices) {
				val coordinateTag = listTag.getCompound(i)

				val uuid = coordinateTag.getUUID(PLAYER_NBT)
				val chunkLong = coordinateTag.getLong(CHUNK_NBT)
				val chunkPos = chunkLong.toChunkPos()

				data.playerChunks[uuid] = chunkPos
			}

			return data
		}

		fun get(level: ServerLevel): LastMillenniumHandler {
			if (level != level.server.overworld()) {
				return get(level.server.overworld())
			}

			val storage = level.dataStorage
			val factory = Factory(::LastMillenniumHandler, ::load)

			return storage.computeIfAbsent(factory, SAVED_DATA_NAME)
		}

		fun getLastMillenniumLevel(level: ServerLevel): ServerLevel {
			return level.server.getLevel(LEVEL_KEY)!!
		}
	}
}