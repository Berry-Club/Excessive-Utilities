package dev.aaronhowser.mods.excessive_utilities.block_entity

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.aaron.container.ContainerContainer
import dev.aaronhowser.mods.aaron.container.ExtractOnlyInvWrapper
import dev.aaronhowser.mods.aaron.container.ImprovedSimpleContainer
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isHolder
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isNotEmpty
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadItems
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveItems
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.MachineWithBuffer
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBiomeTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.ItemFilterItem
import dev.aaronhowser.mods.excessive_utilities.menu.quantum_quarry.QuantumQuarryMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import dev.aaronhowser.mods.excessive_utilities.worldgen.quantum_quarry.QuantumQuarryBiomeSource
import dev.aaronhowser.mods.excessive_utilities.worldgen.quantum_quarry.QuantumQuarryDimension
import net.minecraft.core.*
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceKey
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.TicketType
import net.minecraft.util.Mth
import net.minecraft.world.Container
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.Enchantments
import net.minecraft.world.level.ChunkPos
import net.minecraft.world.level.Level
import net.minecraft.world.level.biome.Biome
import net.minecraft.world.level.biome.Biomes
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.LevelChunk
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.neoforged.neoforge.capabilities.BlockCapabilityCache
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.common.util.FakePlayer
import net.neoforged.neoforge.common.util.FakePlayerFactory
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.items.IItemHandler
import java.lang.ref.WeakReference
import java.util.*

class QuantumQuarryBlockEntity(
	pos: BlockPos,
	state: BlockState
) : BlockEntity(ModBlockEntityTypes.QUANTUM_QUARRY.get(), pos, state), ContainerContainer, MachineWithBuffer, MenuProvider {

	private val energyStorage = EnergyStorage(1_000_000)
	fun getEnergyCapability(direction: Direction?): IEnergyStorage = energyStorage

	private val bufferContainer: ImprovedSimpleContainer = ImprovedSimpleContainer(this, 27)
	private val bufferItemHandler: ExtractOnlyInvWrapper = ExtractOnlyInvWrapper(bufferContainer)
	private val upgradesContainer: ImprovedSimpleContainer = QuantumQuarryUpgradeContainer()

	override fun getContainers(): List<Container> = listOf(bufferContainer, upgradesContainer)

	override fun clearContent() {
		super.clearContent()
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	private var fakePlayer: WeakReference<FakePlayer>? = null
	private var fakePlayerUuid = UUID.randomUUID()

	private var targetChunk: ChunkPos? = null
	private var targetBlockPos: BlockPos? = null
	private var targetDimension: QuantumQuarryDimension? = null
	private var targetBiomeKey: ResourceKey<Biome>? = null

	private var activeTicketChunk: ChunkPos? = null
	private var activeTicketDimension: QuantumQuarryDimension? = null

	private var biomeFilterChanged = false
	private var loadingAdditionalData = false
	private var hasLegacyForcedTarget = false

	private var cachedToolsNeedRefresh = true
	private var cachedEfficiencyLevel = 0
	private var cachedPickaxe: ItemStack = ItemStack.EMPTY
	private var cachedShovel: ItemStack = ItemStack.EMPTY
	private var cachedAxe: ItemStack = ItemStack.EMPTY

	private var adjacentItemHandlerCaches: List<BlockCapabilityCache<IItemHandler, Direction?>>? = null

	private var amountBlocksBroken: Int = 0

	fun hasAllActuators(): Boolean = hasActuators()
	fun isOutputStalled(): Boolean = !bufferContainer.isEmpty
	fun isRedstonePaused(): Boolean {
		val currentLevel = level ?: return false
		for (position in actuatorPositions) {
			if (currentLevel.isLoaded(position) && currentLevel.hasNeighborSignal(position)) return true
		}

		return false
	}

	fun getBlocksBroken(): Int = amountBlocksBroken
	fun getTargetBiomeKey(): ResourceKey<Biome>? = targetBiomeKey
	fun getStoredEnergy(): Int = energyStorage.energyStored
	fun hasMiningTarget(): Boolean = targetBlockPos != null

	private fun getItemFilter(): ItemStack = upgradesContainer.getItem(ITEM_FILTER_SLOT_INDEX)
	private fun getEnchantedBook(): ItemStack = upgradesContainer.getItem(ENCHANTED_BOOK_SLOT_INDEX)
	private fun getBiomeFilter(): ItemStack = upgradesContainer.getItem(BIOME_FILTER_SLOT_INDEX)

	private val actuatorPositions: List<BlockPos> = Direction.entries.map { direction -> this.blockPos.relative(direction) }

	private fun serverTick(quarryLevel: ServerLevel) {
		if (hasLegacyForcedTarget) {
			removeLegacyForcedTarget(quarryLevel)
		}

		if (biomeFilterChanged) {
			biomeFilterChanged = false
			discardTarget(quarryLevel)
		}

		if (!hasActuators()) return

		if (fakePlayer?.get() == null) {
			initFakePlayer()
		}

		pushOutItems(quarryLevel, bufferContainer, bufferItemHandler)
		if (!bufferContainer.isEmpty) return

		if (isRedstonePaused()) return

		if (targetChunk == null || targetBlockPos == null || targetDimension == null || targetBiomeKey == null) {
			targetNewChunk(quarryLevel)
		}

		val miningDimensionLevel = activateTarget(quarryLevel) ?: return
		val targetChunkPos = targetChunk ?: return
		val chunkHolder = miningDimensionLevel.chunkSource.chunkMap
			.getVisibleChunkIfPresent(targetChunkPos.toLong()) ?: return
		// Block-ticking readiness also waits for the surrounding chunks to reach FULL.
		val miningChunk = chunkHolder.tickingChunk ?: return
		val target = targetBlockPos ?: return
		val targetChunkX = SectionPos.blockToSectionCoord(target.x)
		val targetChunkZ = SectionPos.blockToSectionCoord(target.z)
		if (targetChunkX != targetChunkPos.x || targetChunkZ != targetChunkPos.z || miningChunk.isOutsideBuildHeight(target)) {
			discardTarget(quarryLevel)
			return
		}

		progressMine(miningDimensionLevel, miningChunk)
	}

	private fun hasActuators(): Boolean {
		val level = level ?: return false
		for (pos in actuatorPositions) {
			if (!level.isLoaded(pos)) return false

			val stateThere = level.getBlockState(pos)
			if (!stateThere.isBlock(ModBlocks.QUANTUM_QUARRY_ACTUATOR)) return false
		}

		return true
	}

	private fun getAdjacentItemHandlerCaches(level: ServerLevel): List<BlockCapabilityCache<IItemHandler, Direction?>> {
		val existing = adjacentItemHandlerCaches
		if (existing != null) return existing

		val caches = mutableListOf<BlockCapabilityCache<IItemHandler, Direction?>>()
		for (actuatorPos in actuatorPositions) {
			for (direction in Direction.entries) {
				val adjacentPos = actuatorPos.relative(direction)
				if (adjacentPos == blockPos) continue

				caches.add(
					BlockCapabilityCache.create(
						Capabilities.ItemHandler.BLOCK,
						level,
						adjacentPos,
						direction.opposite
					)
				)
			}
		}

		adjacentItemHandlerCaches = caches
		return caches
	}

	override fun collectReceivingItemHandlers(level: ServerLevel): Collection<IItemHandler> {
		val adjacentItemHandlers = mutableSetOf<IItemHandler>()

		for (cache in getAdjacentItemHandlerCaches(level)) {
			val itemHandler = cache.capability
			if (itemHandler != null) adjacentItemHandlers.add(itemHandler)
		}

		return adjacentItemHandlers
	}

	private var progressThroughBlock = 0.0
	private var feProgress = 0.0
	private var targetScansRemainingThisTick = 0

	private fun updateCachedToolsIfNeeded(miningDimensionLevel: ServerLevel) {
		if (!cachedToolsNeedRefresh) return

		val enchantedBook = getEnchantedBook()
		val storedEnchants = if (enchantedBook.isNotEmpty()) {
			EnchantmentHelper.getEnchantmentsForCrafting(enchantedBook)
		} else {
			null
		}

		cachedEfficiencyLevel = if (storedEnchants != null) {
			val enchantmentLookup = miningDimensionLevel.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
			storedEnchants.getLevel(enchantmentLookup.getHolderOrThrow(Enchantments.EFFICIENCY))
		} else {
			0
		}

		cachedPickaxe = Items.NETHERITE_PICKAXE.defaultInstance
		cachedShovel = Items.NETHERITE_SHOVEL.defaultInstance
		cachedAxe = Items.NETHERITE_AXE.defaultInstance

		if (storedEnchants != null) {
			EnchantmentHelper.setEnchantments(cachedPickaxe, storedEnchants)
			EnchantmentHelper.setEnchantments(cachedShovel, storedEnchants)
			EnchantmentHelper.setEnchantments(cachedAxe, storedEnchants)
		}

		cachedToolsNeedRefresh = false
	}

	private fun progressMine(miningDimensionLevel: ServerLevel, miningChunk: LevelChunk) {
		val fePerBlock = ServerConfig.CONFIG.quantumQuarryFePerBlock.get()
		if (energyStorage.energyStored < fePerBlock) return

		updateCachedToolsIfNeeded(miningDimensionLevel)

		val blocksPerTick = ServerConfig.CONFIG.quantumQuarryBlocksPerTick.get()
		progressThroughBlock += blocksPerTick

		if (cachedEfficiencyLevel > 0) {
			progressThroughBlock *= 1.0 + (cachedEfficiencyLevel * 0.25)
		}

		targetScansRemainingThisTick = 4096

		while (progressThroughBlock >= 1.0) {
			val target = getMineableTarget(miningDimensionLevel, miningChunk) ?: return

			val drops = gatherDrops(miningDimensionLevel, miningChunk, target)
			for (drop in drops) {
				bufferContainer.addItem(drop)
			}

			progressThroughBlock -= 1.0
			amountBlocksBroken++

			feProgress += fePerBlock
			val feToExtract = Mth.floor(feProgress)
			if (feToExtract > 0) {
				energyStorage.extractEnergy(feToExtract, false)
				feProgress -= feToExtract
			}

			if (!advanceTarget(miningDimensionLevel, miningChunk)) return
		}
	}

	private fun gatherDrops(
		miningDimensionLevel: ServerLevel,
		miningChunk: LevelChunk,
		target: BlockPos
	): List<ItemStack> {
		val targetState = miningChunk.getBlockState(target)

		val tool = if (!targetState.requiresCorrectToolForDrops()) {
			cachedPickaxe
		} else if (cachedShovel.isCorrectToolForDrops(targetState)) {
			cachedShovel
		} else if (cachedAxe.isCorrectToolForDrops(targetState)) {
			cachedAxe
		} else {
			cachedPickaxe
		}

		val blockEntity = if (targetState.hasBlockEntity()) {
			miningChunk.getBlockEntity(target, LevelChunk.EntityCreationType.IMMEDIATE)
		} else {
			null
		}

		// Loot hooks can mutate the tool stack.
		val lootParams = LootParams.Builder(miningDimensionLevel)
			.withParameter(LootContextParams.ORIGIN, target.center)
			.withParameter(LootContextParams.TOOL, tool.copy())
			.withParameter(LootContextParams.BLOCK_STATE, targetState)
			.withOptionalParameter(LootContextParams.THIS_ENTITY, fakePlayer?.get())
			.withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockEntity)

		val unfilteredDrops = targetState.getDrops(lootParams)

		val itemFilter = getItemFilter()
		if (itemFilter.isEmpty) return unfilteredDrops

		return ItemFilterItem.filterItems(itemFilter, unfilteredDrops)
	}

	private fun canQuarryMineBlock(
		miningDimensionLevel: ServerLevel,
		miningChunk: LevelChunk,
		blockPos: BlockPos
	): Boolean {
		val state = miningChunk.getBlockState(blockPos)
		if (state.isAir) return false
		val unbreakable = state.getDestroySpeed(miningDimensionLevel, blockPos) < 0
		return !unbreakable
	}

	private fun getMineableTarget(miningDimensionLevel: ServerLevel, miningChunk: LevelChunk): BlockPos? {
		val target = targetBlockPos ?: return null
		if (canQuarryMineBlock(miningDimensionLevel, miningChunk, target)) return target

		if (!advanceTarget(miningDimensionLevel, miningChunk, includeCurrent = true)) return null
		return targetBlockPos
	}

	// Start at the top of the chunk's minimum corner,
	// and then mine downwards until it hits bedrock.
	// Then do +1 to the X, and repeat until at max X.
	// Go back to minX, then do +1 to Z, and repeat until at max Z.
	// Then pick a new chunk and repeat.
	private fun advanceTarget(
		miningDimensionLevel: ServerLevel,
		miningChunk: LevelChunk,
		includeCurrent: Boolean = false
	): Boolean {
		val currentChunk = targetChunk ?: return false
		val currentTarget = targetBlockPos ?: return false

		val xBounds = currentChunk.minBlockX..currentChunk.maxBlockX
		val zBounds = currentChunk.minBlockZ..currentChunk.maxBlockZ
		val minBuildHeight = miningDimensionLevel.minBuildHeight
		val topY = miningDimensionLevel.maxBuildHeight - 1
		val sections = miningChunk.sections

		fun moveNextPos(currentPos: BlockPos.MutableBlockPos): Boolean {
			when {
				currentPos.y > minBuildHeight -> {
					currentPos.move(Direction.DOWN)
				}

				currentPos.x < currentChunk.maxBlockX -> {
					currentPos.set(currentPos.x + 1, topY, currentPos.z)
				}

				currentPos.z < currentChunk.maxBlockZ -> {
					currentPos.set(currentChunk.minBlockX, topY, currentPos.z + 1)
				}

				else -> {
					return false
				}
			}

			return true
		}

		val nextPos = currentTarget.mutable()
		if (!includeCurrent && !moveNextPos(nextPos)) {
			targetBlockPos = null
			return false
		}

		while (targetScansRemainingThisTick > 0) {
			targetScansRemainingThisTick--

			if (nextPos.x !in xBounds || nextPos.z !in zBounds) {
				break
			}

			val sectionIndex = miningChunk.getSectionIndex(nextPos.y)
			if (sectionIndex in sections.indices && sections[sectionIndex].hasOnlyAir()) {
				val sectionMinY = SectionPos.sectionToBlockCoord(miningChunk.getSectionYFromSectionIndex(sectionIndex))
				nextPos.y = maxOf(sectionMinY, minBuildHeight)
				if (!moveNextPos(nextPos)) {
					targetBlockPos = null
					return false
				}
				continue
			}

			if (canQuarryMineBlock(miningDimensionLevel, miningChunk, nextPos)) {
				targetBlockPos = nextPos.immutable()
				return true
			}

			if (!moveNextPos(nextPos)) {
				targetBlockPos = null
				return false
			}
		}

		targetBlockPos = nextPos.immutable()
		return false
	}

	private fun targetNewChunk(quarryLevel: ServerLevel) {
		discardTarget(quarryLevel)

		val filteredBiome = getBiomeFilter().get(ModDataComponents.BIOME)
		val miningDimension = if (filteredBiome == null) {
			getDimensionForLevel(quarryLevel)
		} else {
			getDimensionForBiome(filteredBiome)
		}

		val targetBiome = filteredBiome ?: chooseRandomTargetBiome(quarryLevel, miningDimension) ?: return
		val biomeKey = targetBiome.key ?: return
		val miningDimensionLevel = quarryLevel.server.getLevel(miningDimension.levelKey) ?: return

		var attempts = 0
		while (attempts < 100) {
			val nextChunkPos = ChunkPos(
				miningDimensionLevel.random.nextInt(-MAX_TARGET_COORDINATE, MAX_TARGET_COORDINATE),
				miningDimensionLevel.random.nextInt(-MAX_TARGET_COORDINATE, MAX_TARGET_COORDINATE)
			)

			if (QuantumQuarryBiomeSource.claim(miningDimension, nextChunkPos, fakePlayerUuid, targetBiome)) {
				targetChunk = nextChunkPos
				targetBlockPos = BlockPos(
					nextChunkPos.minBlockX,
					miningDimensionLevel.maxBuildHeight - 1,
					nextChunkPos.minBlockZ
				)
				targetDimension = miningDimension
				targetBiomeKey = biomeKey
				addTargetTicket(miningDimensionLevel, miningDimension, nextChunkPos)
				setChanged()
				return
			}

			attempts++
		}
	}

	private fun chooseRandomTargetBiome(
		quarryLevel: ServerLevel,
		dimension: QuantumQuarryDimension
	): Holder<Biome>? {
		val biomeRegistry = quarryLevel.registryAccess().registryOrThrow(Registries.BIOME)
		val choices = mutableListOf<Holder<Biome>>()
		val biomeTag = biomeRegistry.getTag(dimension.biomeTag)
		if (biomeTag.isEmpty) return null

		for (biome in biomeTag.get()) {
			if (biome.isHolder(ModBiomeTagsProvider.BIOME_MARKER_BLACKLIST)) continue
			if (biome.isHolder(ModBiomeTagsProvider.QUANTUM_QUARRY_RANDOM_BLACKLIST)) continue

			choices.add(biome)
		}

		if (choices.isEmpty()) return null
		return choices[quarryLevel.random.nextInt(choices.size)]
	}

	private fun getDimensionForLevel(level: ServerLevel): QuantumQuarryDimension {
		return when (level.dimension()) {
			Level.NETHER -> QuantumQuarryDimension.NETHER
			Level.END -> QuantumQuarryDimension.END
			else -> QuantumQuarryDimension.OVERWORLD
		}
	}

	private fun getDimensionForBiome(biome: Holder<Biome>): QuantumQuarryDimension {
		return when {
			biome.isHolder(QuantumQuarryDimension.NETHER.biomeTag) -> QuantumQuarryDimension.NETHER
			biome.isHolder(QuantumQuarryDimension.END.biomeTag)
					|| biome.isHolder(Biomes.THE_VOID) -> QuantumQuarryDimension.END

			else -> QuantumQuarryDimension.OVERWORLD
		}
	}

	private fun activateTarget(quarryLevel: ServerLevel): ServerLevel? {
		val chunkPos = targetChunk ?: return null
		val dimension = targetDimension ?: return null
		val biomeKey = targetBiomeKey ?: return null
		val miningDimensionLevel = quarryLevel.server.getLevel(dimension.levelKey) ?: return null

		if (activeTicketChunk == chunkPos && activeTicketDimension == dimension) {
			return miningDimensionLevel
		}

		releaseTargetTicket(quarryLevel)

		val biomeRegistry = quarryLevel.registryAccess().registryOrThrow(Registries.BIOME)
		val biome = biomeRegistry.getHolder(biomeKey).orElse(null)
		if (biome == null) {
			discardTarget(quarryLevel)
			return null
		}
		if (!QuantumQuarryBiomeSource.claim(dimension, chunkPos, fakePlayerUuid, biome)) {
			discardTarget(quarryLevel)
			return null
		}

		addTargetTicket(miningDimensionLevel, dimension, chunkPos)
		return miningDimensionLevel
	}

	private fun addTargetTicket(
		miningDimensionLevel: ServerLevel,
		dimension: QuantumQuarryDimension,
		chunkPos: ChunkPos
	) {
		miningDimensionLevel.chunkSource.addRegionTicket(
			QUARRY_TICKET_TYPE,
			chunkPos,
			QUARRY_TICKET_RADIUS,
			fakePlayerUuid
		)

		activeTicketChunk = chunkPos
		activeTicketDimension = dimension
	}

	private fun releaseTargetTicket(quarryLevel: ServerLevel) {
		val chunkPos = activeTicketChunk ?: return
		val dimension = activeTicketDimension ?: return
		val miningDimensionLevel = quarryLevel.server.getLevel(dimension.levelKey)

		miningDimensionLevel?.chunkSource?.removeRegionTicket(
			QUARRY_TICKET_TYPE,
			chunkPos,
			QUARRY_TICKET_RADIUS,
			fakePlayerUuid
		)

		QuantumQuarryBiomeSource.release(dimension, chunkPos, fakePlayerUuid)
		activeTicketChunk = null
		activeTicketDimension = null
	}

	private fun discardTarget(quarryLevel: ServerLevel) {
		releaseTargetTicket(quarryLevel)

		targetChunk = null
		targetBlockPos = null
		targetDimension = null
		targetBiomeKey = null
		setChanged()
	}

	private fun removeLegacyForcedTarget(quarryLevel: ServerLevel) {
		hasLegacyForcedTarget = false

		val chunkPos = targetChunk
		val miningDimensionLevel = quarryLevel.server.getLevel(QuantumQuarryDimension.OVERWORLD.levelKey)
		if (chunkPos != null && miningDimensionLevel != null) {
			miningDimensionLevel.setChunkForced(chunkPos.x, chunkPos.z, false)
		}

		discardTarget(quarryLevel)
	}

	private fun initFakePlayer() {
		val level = level as? ServerLevel ?: return

		val gameProfile = GameProfile(fakePlayerUuid, "EU_QuantumQuarry")
		val fakePlayer = FakePlayerFactory.get(level, gameProfile)

		fakePlayer.isSilent = true
		fakePlayer.setPos(blockPos.bottomCenter)
		fakePlayer.setOnGround(true)

		this.fakePlayer = WeakReference(fakePlayer)
		setChanged()
	}

	override fun setRemoved() {
		val quarryLevel = level as? ServerLevel
		if (quarryLevel != null) {
			releaseTargetTicket(quarryLevel)
		}

		adjacentItemHandlerCaches = null
		super.setRemoved()
	}

	private val containerData: ContainerData = QuantumQuarryContainerData()

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage, registries)

		val bufferTag = CompoundTag()
		bufferTag.saveItems(bufferContainer, registries)
		tag.put(BUFFER_CONTAINER_NBT, bufferTag)

		val upgradesTag = CompoundTag()
		upgradesTag.saveItems(upgradesContainer, registries)
		tag.put(UPGRADE_CONTAINER_NBT, upgradesTag)

		val chunkPos = targetChunk
		if (chunkPos != null) {
			tag.putLong(TARGET_CHUNK_POS_NBT, chunkPos.toLong())
		}

		val blockPos = targetBlockPos
		if (blockPos != null) {
			tag.putLong(TARGET_BLOCK_POS_NBT, blockPos.asLong())
		}

		val dimension = targetDimension
		if (dimension != null) {
			tag.putString(TARGET_DIMENSION_NBT, dimension.serializedName)
		}

		val biomeKey = targetBiomeKey
		if (biomeKey != null) {
			tag.putString(TARGET_BIOME_NBT, biomeKey.location().toString())
		}

		tag.putInt(AMOUNT_BLOCKS_BROKEN_NBT, amountBlocksBroken)
		tag.putUUID(FAKE_PLAYER_UUID_NBT, fakePlayerUuid)
		tag.putBoolean(TARGET_USES_REGION_TICKET_NBT, !hasLegacyForcedTarget)
		if (biomeFilterChanged) tag.putBoolean("BiomeFilterChanged", true)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		loadingAdditionalData = true

		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage, registries)

		val bufferTag = tag.getCompound(BUFFER_CONTAINER_NBT)
		bufferTag.loadItems(bufferContainer, registries)

		val upgradesTag = tag.getCompound(UPGRADE_CONTAINER_NBT)
		upgradesTag.loadItems(upgradesContainer, registries)

		targetChunk = null
		targetBlockPos = null
		targetDimension = null
		targetBiomeKey = null
		if (tag.contains(TARGET_CHUNK_POS_NBT)) {
			val chunkPosLong = tag.getLong(TARGET_CHUNK_POS_NBT)
			targetChunk = ChunkPos(chunkPosLong)
		}

		if (tag.contains(TARGET_BLOCK_POS_NBT)) {
			val blockPosLong = tag.getLong(TARGET_BLOCK_POS_NBT)
			targetBlockPos = BlockPos.of(blockPosLong)
		}

		if (tag.contains(TARGET_DIMENSION_NBT)) {
			targetDimension = QuantumQuarryDimension.fromSerializedName(tag.getString(TARGET_DIMENSION_NBT))
		}

		if (tag.contains(TARGET_BIOME_NBT)) {
			val biomeId = ResourceLocation.tryParse(tag.getString(TARGET_BIOME_NBT))
			if (biomeId != null) {
				targetBiomeKey = ResourceKey.create(Registries.BIOME, biomeId)
			}
		}

		amountBlocksBroken = tag.getInt(AMOUNT_BLOCKS_BROKEN_NBT)

		if (tag.hasUUID(FAKE_PLAYER_UUID_NBT)) {
			fakePlayerUuid = tag.getUUID(FAKE_PLAYER_UUID_NBT)
		}

		hasLegacyForcedTarget = targetChunk != null && !tag.getBoolean(TARGET_USES_REGION_TICKET_NBT)
		activeTicketChunk = null
		activeTicketDimension = null
		// Older saves may already contain a new marker and the previous target.
		val marker = getBiomeFilter().get(ModDataComponents.BIOME)?.key
		biomeFilterChanged = tag.getBoolean("BiomeFilterChanged") || (marker != null && marker != targetBiomeKey)
		cachedToolsNeedRefresh = true
		loadingAdditionalData = false
	}

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		return QuantumQuarryMenu(containerId, playerInventory, upgradesContainer, containerData)
	}

	companion object {
		const val TARGET_CHUNK_POS_NBT = "TargetChunkPos"
		const val TARGET_BLOCK_POS_NBT = "TargetBlockPos"
		const val TARGET_DIMENSION_NBT = "TargetDimension"
		const val TARGET_BIOME_NBT = "TargetBiome"
		const val STORED_ENERGY_NBT = "StoredEnergy"
		const val BUFFER_CONTAINER_NBT = "Buffer"
		const val UPGRADE_CONTAINER_NBT = "Upgrades"
		const val AMOUNT_BLOCKS_BROKEN_NBT = "AmountBlocksBroken"
		const val FAKE_PLAYER_UUID_NBT = "FakePlayerUuid"
		const val TARGET_USES_REGION_TICKET_NBT = "TargetUsesRegionTicket"

		const val UPGRADE_CONTAINER_SIZE = 3
		const val ITEM_FILTER_SLOT_INDEX = 0
		const val ENCHANTED_BOOK_SLOT_INDEX = 1
		const val BIOME_FILTER_SLOT_INDEX = 2

		const val CONTAINER_DATA_SIZE = 7
		const val CURRENT_ENERGY_DATA_INDEX = 0
		const val TARGET_X_DATA_INDEX = 1
		const val TARGET_Y_DATA_INDEX = 2
		const val TARGET_Z_DATA_INDEX = 3
		const val PROGRESS_PERCENT_DATA_INDEX = 4
		const val AMOUNT_BLOCKS_BROKEN_DATA_INDEX = 5
		const val BIOME_ID_DATA_INDEX = 6

		const val MAX_TARGET_COORDINATE = 100_000
		const val QUARRY_TICKET_RADIUS = 1

		val QUARRY_TICKET_TYPE: TicketType<UUID> = TicketType.create(
			"excessive_utilities:quantum_quarry",
			Comparator.naturalOrder()
		)

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: QuantumQuarryBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.serverTick(level)
			}
		}
	}

	private inner class QuantumQuarryContainerData : ContainerData {

		override fun get(index: Int): Int {
			return when (index) {
				CURRENT_ENERGY_DATA_INDEX -> energyStorage.energyStored
				TARGET_X_DATA_INDEX -> targetBlockPos?.x ?: 0
				TARGET_Y_DATA_INDEX -> targetBlockPos?.y ?: 0
				TARGET_Z_DATA_INDEX -> targetBlockPos?.z ?: 0
				PROGRESS_PERCENT_DATA_INDEX -> Mth.floor(progressThroughBlock * 100)
				AMOUNT_BLOCKS_BROKEN_DATA_INDEX -> amountBlocksBroken
				BIOME_ID_DATA_INDEX -> getTargetBiomeId()
				else -> 0
			}
		}

		override fun set(index: Int, value: Int) {
			// No need to implement since the client doesn't write to these
		}

		override fun getCount(): Int = CONTAINER_DATA_SIZE

		private fun getTargetBiomeId(): Int {
			val level = level
			val biomeKey = targetBiomeKey
			if (biomeKey == null || level !is ServerLevel) return -1

			val registry = level.registryAccess().registryOrThrow(Registries.BIOME)
			val biome = registry.get(biomeKey) ?: return -1
			return registry.getId(biome)
		}

	}

	private inner class QuantumQuarryUpgradeContainer : ImprovedSimpleContainer(this, UPGRADE_CONTAINER_SIZE) {
		override fun stillValid(player: Player): Boolean = Container.stillValidBlockEntity(this@QuantumQuarryBlockEntity, player)

		private fun markBiomeFilterChangedIfNeeded(
			previousBiome: Holder<Biome>?,
			notifyBlockEntity: Boolean = true
		) {
			if (loadingAdditionalData) return

			val currentBiome = getItem(BIOME_FILTER_SLOT_INDEX).get(ModDataComponents.BIOME)
			if (previousBiome != currentBiome) {
				biomeFilterChanged = true
				if (notifyBlockEntity) {
					setChanged()
				}
			}
		}


		override fun canPlaceItem(slot: Int, stack: ItemStack): Boolean {
			return when (slot) {
				ITEM_FILTER_SLOT_INDEX -> stack.isItem(ModItems.ITEM_FILTER)
				ENCHANTED_BOOK_SLOT_INDEX -> stack.isItem(Items.ENCHANTED_BOOK)
				BIOME_FILTER_SLOT_INDEX -> stack.isItem(ModItems.BIOME_MARKER)
				else -> false
			}
		}

		override fun setChanged() {
			cachedToolsNeedRefresh = true
			super.setChanged()
		}

		override fun setItem(index: Int, stack: ItemStack) {
			val previousBiome = if (index == BIOME_FILTER_SLOT_INDEX) {
				getItem(index).get(ModDataComponents.BIOME)
			} else {
				null
			}

			super.setItem(index, stack)

			if (index == BIOME_FILTER_SLOT_INDEX) {
				markBiomeFilterChangedIfNeeded(previousBiome)
			}
		}

		override fun removeItem(index: Int, count: Int): ItemStack {
			val previousBiome = if (index == BIOME_FILTER_SLOT_INDEX) {
				getItem(index).get(ModDataComponents.BIOME)
			} else {
				null
			}

			val removed = super.removeItem(index, count)

			if (index == BIOME_FILTER_SLOT_INDEX) {
				markBiomeFilterChangedIfNeeded(previousBiome)
			}

			return removed
		}

		override fun removeItemNoUpdate(index: Int): ItemStack {
			val previousBiome = if (index == BIOME_FILTER_SLOT_INDEX) {
				getItem(index).get(ModDataComponents.BIOME)
			} else {
				null
			}

			val removed = super.removeItemNoUpdate(index)

			if (index == BIOME_FILTER_SLOT_INDEX) {
				markBiomeFilterChangedIfNeeded(previousBiome, notifyBlockEntity = false)
			}

			return removed
		}

		override fun clearContent() {
			val previousBiome = getItem(BIOME_FILTER_SLOT_INDEX).get(ModDataComponents.BIOME)
			super.clearContent()
			markBiomeFilterChangedIfNeeded(previousBiome)
		}

	}

}