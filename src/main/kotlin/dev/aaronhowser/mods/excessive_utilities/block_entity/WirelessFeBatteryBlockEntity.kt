package dev.aaronhowser.mods.excessive_utilities.block_entity

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getUuidOrNull
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.loadEnergy
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.putUuidIfNotNull
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.saveEnergy
import dev.aaronhowser.mods.excessive_utilities.handler.wireless_fe.WirelessFeNetworkHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Clearable
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.energy.EnergyStorage
import net.neoforged.neoforge.energy.IEnergyStorage
import java.util.*

class WirelessFeBatteryBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.WIRELESS_FE_BATTERY.get(), pos, blockState), Clearable {

	val energyStorage = object : EnergyStorage(15_000) {
		override fun receiveEnergy(toReceive: Int, simulate: Boolean): Int {
			val received = super.receiveEnergy(toReceive, simulate)
			if (!simulate && received > 0) setChanged()
			return received
		}

		override fun extractEnergy(toExtract: Int, simulate: Boolean): Int {
			val extracted = super.extractEnergy(toExtract, simulate)
			if (!simulate && extracted > 0) setChanged()
			return extracted
		}
	}
	var ownerUuid: UUID? = null
		private set

	fun setOwner(owner: UUID) {
		val previousOwner = ownerUuid
		if (previousOwner == owner) return

		val serverLevel = level as? ServerLevel
		if (serverLevel != null) {
			val networkHandler = WirelessFeNetworkHandler.get(serverLevel)
			if (previousOwner != null) networkHandler.getNetwork(previousOwner).removeBattery(this)
			if (!isRemoved) networkHandler.getNetwork(owner).addBattery(this)
		}

		ownerUuid = owner
		setChanged()
	}

	override fun clearContent() {
		energyStorage.extractEnergy(energyStorage.energyStored, false)
	}

	override fun onLoad() {
		super.onLoad()
		val level = this.level
		val owner = ownerUuid
		if (level is ServerLevel && owner != null) {
			WirelessFeNetworkHandler.get(level).getNetwork(owner).addBattery(this)
		}
	}

	override fun setRemoved() {
		super.setRemoved()
		val level = this.level
		val owner = ownerUuid
		if (level is ServerLevel && owner != null) {
			WirelessFeNetworkHandler.get(level).getNetwork(owner).removeBattery(this)
		}
	}

	override fun clearRemoved() {
		super.clearRemoved()
		val level = this.level
		val owner = ownerUuid
		if (level is ServerLevel && owner != null) {
			WirelessFeNetworkHandler.get(level).getNetwork(owner).addBattery(this)
		}
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		tag.putUuidIfNotNull(OWNER_UUID_NBT, ownerUuid)
		tag.saveEnergy(STORED_ENERGY_NBT, energyStorage, registries)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		ownerUuid = tag.getUuidOrNull(OWNER_UUID_NBT)
		tag.loadEnergy(STORED_ENERGY_NBT, energyStorage, registries)
	}

	fun getEnergyCapability(direction: Direction?): IEnergyStorage = energyStorage

	companion object {
		const val OWNER_UUID_NBT = "OwnerUUID"
		const val STORED_ENERGY_NBT = "StoredEnergy"
	}

}