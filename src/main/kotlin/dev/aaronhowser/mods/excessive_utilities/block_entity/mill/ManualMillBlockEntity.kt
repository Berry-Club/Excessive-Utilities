package dev.aaronhowser.mods.excessive_utilities.block_entity.mill

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getPovResult
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.protocol.Packet
import net.minecraft.network.protocol.game.ClientGamePacketListener
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.common.util.FakePlayer

class ManualMillBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : GpSourceBlockEntity(ModBlockEntityTypes.MANUAL_MILL.get(), pos, blockState) {

	private val playersCranking: MutableSet<Player> = mutableSetOf()
	private var isBeingCranked: Boolean = false

	var prevTurnDegrees: Float = 0f
	var turnDegrees: Float = 0f
		set(value) {
			field = value % 360f
		}

	override fun getGpGeneration(): Double {
		return ServerConfig.CONFIG.manualMillGenerationPerPlayer.get() * playersCranking.size
	}

	private fun isValidCrankingPlayer(player: Player, expectedLevel: Level? = level): Boolean {
		if (player.level().isClientSide) return false
		if (expectedLevel != null && player.level() != expectedLevel) return false
		if (player.isRemoved || !player.isAlive || player.isSpectator) return false
		if (player is FakePlayer || player.isFakePlayer) return false
		if ((player as? ServerPlayer)?.hasDisconnected() == true) return false
		return true
	}

	fun startCranking(player: Player) {
		if (!isValidCrankingPlayer(player)) return
		playersCranking.add(player)
	}

	override fun serverTick(level: ServerLevel) {
		playersCranking.removeIf { player ->
			if (!isValidCrankingPlayer(player, level)) return@removeIf true

			val pov = player.getPovResult()
			pov.type != HitResult.Type.BLOCK || pov.blockPos != this.blockPos
		}

		super.serverTick(level)

		val wasBeingCranked = isBeingCranked
		isBeingCranked = playersCranking.isNotEmpty()

		if (wasBeingCranked != isBeingCranked) {
			setChanged()
		}

		for (player in playersCranking) {
			player.swing(InteractionHand.MAIN_HAND, true)
		}
	}

	override fun setRemoved() {
		playersCranking.clear()
		isBeingCranked = false
		super.setRemoved()
	}

	override fun clientTick(level: Level) {
		prevTurnDegrees = turnDegrees
		if (isBeingCranked) {
			turnDegrees += 15f
		}
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		tag.putBoolean(IS_BEING_CRANKED_KEY, isBeingCranked)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)
		isBeingCranked = tag.getBoolean(IS_BEING_CRANKED_KEY)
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
		const val IS_BEING_CRANKED_KEY = "IsBeingCranked"
	}

}