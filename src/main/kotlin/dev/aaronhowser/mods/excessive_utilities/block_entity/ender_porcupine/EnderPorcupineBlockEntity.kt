package dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toBlockPos
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.menu.ender_porcupine.EnderPorcupineMenu
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.core.Vec3i
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.Tag
import net.minecraft.network.chat.Component
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.MenuProvider
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.inventory.AbstractContainerMenu
import net.minecraft.world.inventory.ContainerData
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.energy.IEnergyStorage
import net.neoforged.neoforge.fluids.capability.IFluidHandler
import net.neoforged.neoforge.items.IItemHandler
import kotlin.math.absoluteValue

@Suppress("TYPE_MISMATCH_BASED_ON_JAVA_ANNOTATIONS")
class EnderPorcupineBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpDrainBlockEntity(ModBlockEntityTypes.ENDER_PORCUPINE.get(), pos, blockState), MenuProvider {

	var minimumOffset: BlockPos = BlockPos(-2, -2, -2)
		private set

	var maximumOffset: BlockPos = BlockPos(2, 2, 2)
		private set


	private val itemHandlers: MutableMap<Direction?, IItemHandler> = mutableMapOf()
	private val fluidHandlers: MutableMap<Direction?, IFluidHandler> = mutableMapOf()
	private val energyHandlers: MutableMap<Direction?, IEnergyStorage> = mutableMapOf()

	fun getCurrentOffset(): Vec3i {
		val minimumX = minOf(minimumOffset.x, maximumOffset.x)
		val minimumZ = minOf(minimumOffset.z, maximumOffset.z)
		val maximumY = maxOf(minimumOffset.y, maximumOffset.y)
		val width = (maximumOffset.x - minimumOffset.x).absoluteValue + 1
		val height = (maximumOffset.y - minimumOffset.y).absoluteValue + 1
		val depth = (maximumOffset.z - minimumOffset.z).absoluteValue + 1
		val layerSize = width * depth
		val volume = layerSize * height
		if (volume == 1) return BlockPos(minimumX, maximumY, minimumZ)

		val currentLevel = level ?: return Vec3i.ZERO
		val ticksPerStep = ServerConfig.CONFIG.enderPorcupineMarchTime.get().coerceAtLeast(1)
		val step = currentLevel.gameTime / ticksPerStep
		val index = Math.floorMod(step, volume.toLong()).toInt()

		return BlockPos(
			minimumX + index % width,
			maximumY - index / layerSize,
			minimumZ + (index % layerSize) / width
		)
	}


	fun getLinkedPosition(): BlockPos = blockPos.offset(getCurrentOffset())

	override fun getGpUsage(): Double {
		val offset = getCurrentOffset()
		return offset.x.absoluteValue + offset.y.absoluteValue + offset.z.absoluteValue.toDouble()
	}

	private fun canAccessTarget(linkedPosition: BlockPos): Boolean {
		if (linkedPosition == blockPos) return false
		if (getGpUsage() > 0.0 && isOverloaded()) return false
		val currentLevel = level ?: return false
		if (!currentLevel.isLoaded(linkedPosition)) return false
		val stateThere = currentLevel.getBlockState(linkedPosition)
		if (stateThere.block == blockState.block) return false
		if (stateThere.isBlock(ModBlockTagsProvider.ENDER_PORCUPINE_BLACKLIST)) return false
		return true
	}

	fun getItemHandler(direction: Direction?): IItemHandler {
		val existingHandler = itemHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineItemHandler(this, direction)
		itemHandlers[direction] = newHandler
		return newHandler
	}

	fun findTargetItemHandler(direction: Direction?): IItemHandler? {
		val linkedPosition = getLinkedPosition()
		if (!canAccessTarget(linkedPosition)) return null

		return level?.getCapability(Capabilities.ItemHandler.BLOCK, linkedPosition, direction)
	}

	fun getFluidHandler(direction: Direction?): IFluidHandler {
		val existingHandler = fluidHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineFluidHandler(this, direction)
		fluidHandlers[direction] = newHandler
		return newHandler
	}

	fun findTargetFluidHandler(direction: Direction?): IFluidHandler? {
		val linkedPosition = getLinkedPosition()
		if (!canAccessTarget(linkedPosition)) return null

		return level?.getCapability(Capabilities.FluidHandler.BLOCK, linkedPosition, direction)
	}

	fun getEnergyHandler(direction: Direction?): IEnergyStorage {
		val existingHandler = energyHandlers[direction]
		if (existingHandler != null) return existingHandler

		val newHandler = EnderPorcupineEnergyStorage(this, direction)
		energyHandlers[direction] = newHandler
		return newHandler
	}

	fun findTargetEnergyHandler(direction: Direction?): IEnergyStorage? {
		val linkedPosition = getLinkedPosition()
		if (!canAccessTarget(linkedPosition)) return null

		return level?.getCapability(Capabilities.EnergyStorage.BLOCK, linkedPosition, direction)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)

		tag.putLong(MINIMUM_OFFSET_NBT, minimumOffset.asLong())
		tag.putLong(MAXIMUM_OFFSET_NBT, maximumOffset.asLong())
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		minimumOffset = if (tag.contains(MINIMUM_OFFSET_NBT, Tag.TAG_LONG.toInt())) {
			clampOffset(tag.getLong(MINIMUM_OFFSET_NBT).toBlockPos())
		} else {
			BlockPos(-2, -2, -2)
		}

		maximumOffset = if (tag.contains(MAXIMUM_OFFSET_NBT, Tag.TAG_LONG.toInt())) {
			clampOffset(tag.getLong(MAXIMUM_OFFSET_NBT).toBlockPos())
		} else {
			BlockPos(2, 2, 2)
		}
	}

	private val containerData: ContainerData = EnderPorcupineContainerData()

	override fun getDisplayName(): Component = blockState.block.name

	override fun createMenu(containerId: Int, playerInventory: Inventory, player: Player): AbstractContainerMenu {
		if (ownerUuid == null && player is ServerPlayer) {
			ownerUuid = player.uuid
			setChanged()
		}

		return EnderPorcupineMenu(containerId, containerData, this)
	}

	// Syncs with client
	override fun getUpdateTag(registries: HolderLookup.Provider): CompoundTag = saveWithoutMetadata(registries)
	override fun getUpdatePacket(): Packet<ClientGamePacketListener> = ClientboundBlockEntityDataPacket.create(this)

	// Update immediately
	override fun setChanged() {
		super.setChanged()
		level?.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_ALL_IMMEDIATE)
	}

	companion object {
		const val MAX_OFFSET_RANGE = 16

		private fun clampOffset(pos: BlockPos): BlockPos = BlockPos(
			pos.x.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE),
			pos.y.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE),
			pos.z.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE)
		)

		const val MINIMUM_OFFSET_NBT = "MinimumOffset"
		const val MAXIMUM_OFFSET_NBT = "MaximumOffset"

		const val CONTAINER_DATA_SIZE = 9
		const val MIN_X_DATA_INDEX = 0
		const val MIN_Y_DATA_INDEX = 1
		const val MIN_Z_DATA_INDEX = 2
		const val MAX_X_DATA_INDEX = 3
		const val MAX_Y_DATA_INDEX = 4
		const val MAX_Z_DATA_INDEX = 5
		const val CURRENT_OFFSET_X_DATA_INDEX = 6
		const val CURRENT_OFFSET_Y_DATA_INDEX = 7
		const val CURRENT_OFFSET_Z_DATA_INDEX = 8
	}

	private inner class EnderPorcupineContainerData : ContainerData {

		override fun getCount(): Int = CONTAINER_DATA_SIZE

		override fun get(index: Int): Int {
			return when (index) {
				MIN_X_DATA_INDEX -> minimumOffset.x
				MIN_Y_DATA_INDEX -> minimumOffset.y
				MIN_Z_DATA_INDEX -> minimumOffset.z
				MAX_X_DATA_INDEX -> maximumOffset.x
				MAX_Y_DATA_INDEX -> maximumOffset.y
				MAX_Z_DATA_INDEX -> maximumOffset.z
				CURRENT_OFFSET_X_DATA_INDEX -> getCurrentOffset().x
				CURRENT_OFFSET_Y_DATA_INDEX -> getCurrentOffset().y
				CURRENT_OFFSET_Z_DATA_INDEX -> getCurrentOffset().z
				else -> 0
			}
		}

		override fun set(index: Int, value: Int) {
			val boundedOffset = value.coerceIn(-MAX_OFFSET_RANGE, MAX_OFFSET_RANGE)
			if (get(index) == boundedOffset) return

			when (index) {
				MIN_X_DATA_INDEX -> minimumOffset = BlockPos(boundedOffset, minimumOffset.y, minimumOffset.z)
				MIN_Y_DATA_INDEX -> minimumOffset = BlockPos(minimumOffset.x, boundedOffset, minimumOffset.z)
				MIN_Z_DATA_INDEX -> minimumOffset = BlockPos(minimumOffset.x, minimumOffset.y, boundedOffset)
				MAX_X_DATA_INDEX -> maximumOffset = BlockPos(boundedOffset, maximumOffset.y, maximumOffset.z)
				MAX_Y_DATA_INDEX -> maximumOffset = BlockPos(maximumOffset.x, boundedOffset, maximumOffset.z)
				MAX_Z_DATA_INDEX -> maximumOffset = BlockPos(maximumOffset.x, maximumOffset.y, boundedOffset)
				else -> return
			}

			setChanged()
		}

	}

}