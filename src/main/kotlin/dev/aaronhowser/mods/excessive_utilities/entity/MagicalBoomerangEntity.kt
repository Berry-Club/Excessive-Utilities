package dev.aaronhowser.mods.excessive_utilities.entity

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isEntity
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.datapack.ModEnchantmentProvider
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModEntityTypeTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import dev.aaronhowser.mods.excessive_utilities.registry.ModEntityTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.Registries
import net.minecraft.nbt.CompoundTag
import net.minecraft.nbt.ListTag
import net.minecraft.nbt.NbtUtils
import net.minecraft.nbt.Tag
import net.minecraft.network.syncher.EntityDataAccessor
import net.minecraft.network.syncher.EntityDataSerializers
import net.minecraft.network.syncher.SynchedEntityData
import net.minecraft.resources.ResourceKey
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.Mth
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EntityType
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.ThrowableProjectile
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.enchantment.Enchantment
import net.minecraft.world.item.enchantment.ItemEnchantments
import net.minecraft.world.level.Level
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.phys.Vec3
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MagicalBoomerangEntity(
	entityType: EntityType<MagicalBoomerangEntity>,
	level: Level
) : ThrowableProjectile(entityType, level) {

	constructor(
		level: Level,
		entity: LivingEntity,
		boomerangStack: ItemStack
	) : this(ModEntityTypes.MAGICAL_BOOMERANG.get(), level) {
		owner = entity
		entityData.set(DATA_BOOMERANG_STACK, boomerangStack.copyWithCount(1))
		setPos(entity.x, entity.eyeY - 0.1, entity.z)
	}

	private var ownerUuid: UUID? = null
	private val hitEntityUuids: MutableSet<UUID> = HashSet()

	private var isReturning: Boolean
		get() = entityData.get(DATA_IS_RETURNING)
		set(value) {
			entityData.set(DATA_IS_RETURNING, value)
			noPhysics = value
		}

	private fun getBoomerangStack(): ItemStack = entityData.get(DATA_BOOMERANG_STACK)
	private var lastPlantScanPos: BlockPos? = null

	private fun getEnchantmentLevel(enchantment: ResourceKey<Enchantment>): Int {
		val enchantmentHolder = level()
			.registryAccess()
			.registryOrThrow(Registries.ENCHANTMENT)
			.getHolder(enchantment)
			.orElse(null)
			?: return 0

		val enchantments = getBoomerangStack().getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
		return enchantments.getLevel(enchantmentHolder)
	}

	fun getSpeed(): Double {
		val zoomerangLevel = getEnchantmentLevel(ModEnchantmentProvider.ZOOMERANG)

		val baseSpeed = 1.5
		val speedMultiplier = 1.0 + (zoomerangLevel * 0.3)
		return baseSpeed * speedMultiplier
	}

	private fun getDamage(): Float {
		val bladerangLevel = getEnchantmentLevel(ModEnchantmentProvider.BLADERANG)

		return 4f + (bladerangLevel * 4f)
	}

	override fun setOwner(owner: Entity?) {
		super.setOwner(owner)
		ownerUuid = owner?.uuid
	}

	override fun canHitEntity(target: Entity): Boolean {
		if (target == owner && !isReturning) return false
		if (target != owner && target.uuid in hitEntityUuids) return false
		return super.canHitEntity(target)
	}

	override fun onHitBlock(result: BlockHitResult) {
		if (level().isClientSide || isReturning) return
		super.onHitBlock(result)

		explode()
		isReturning = true
	}

	private fun explode() {
		if (level().isClientSide) return
		val kaboomerangLevel = getEnchantmentLevel(ModEnchantmentProvider.KABOOMERANG)
		if (kaboomerangLevel <= 0) return

		level().explode(
			owner,
			x, y, z,
			kaboomerangLevel.toFloat(),
			Level.ExplosionInteraction.NONE
		)
	}

	override fun onHitEntity(result: EntityHitResult) {
		if (level().isClientSide) return
		super.onHitEntity(result)

		val hitEntity = result.entity
		val wasReturning = isReturning

		if (hitEntity == owner && hitEntity is Player) {
			enterInventory(hitEntity)
			return
		}

		if (!hitEntityUuids.add(hitEntity.uuid)) return

		isReturning = true

		if (hitEntity is LivingEntity) {
			hurtEntity(hitEntity)
		}

		if (!wasReturning) {
			explode()
		}
	}

	private fun enterInventory(owner: Player) {
		val inventory = owner.inventory
		val boomerangStack = inventory.items.firstOrNull {
			it.isItem(ModItems.MAGICAL_BOOMERANG) && it.get(ModDataComponents.THROWN_BOOMERANG) == uuid
		} ?: inventory.offhand.firstOrNull {
			it.isItem(ModItems.MAGICAL_BOOMERANG) && it.get(ModDataComponents.THROWN_BOOMERANG) == uuid
		}

		boomerangStack?.remove(ModDataComponents.THROWN_BOOMERANG)
		discard()
	}

	private fun hurtEntity(target: LivingEntity) {
		target.hurt(
			damageSources().thrown(this, owner),
			getDamage()
		)

		val burnerangLevel = getEnchantmentLevel(ModEnchantmentProvider.BURNERANG)
		if (burnerangLevel > 0) {
			target.remainingFireTicks = maxOf(
				target.remainingFireTicks,
				20 * 5 * burnerangLevel
			)
		}
	}

	override fun tick() {
		super.tick()
		if (level().isClientSide) return

		val maxOutboundTicks = ServerConfig.CONFIG.boomerangFlightDurationSeconds.get() * 20
		if (!isReturning && tickCount >= maxOutboundTicks) {
			isReturning = true
		}

		returnToOwner()
		if (isRemoved) return
		breakPlants()
		carryItems()
	}

	private fun breakPlants() {
		val level = level()
		if (level.isClientSide) return

		val boomereaperangLevel = getEnchantmentLevel(ModEnchantmentProvider.BOOMEREAPERANG)
		if (boomereaperangLevel <= 0) return

		val currentPos = blockPosition()
		if (currentPos == lastPlantScanPos) return
		lastPlantScanPos = currentPos

		val boomereaperangRadius = ServerConfig.CONFIG.boomereaperangRadius.get()
		val aabb = boundingBox.inflate(boomereaperangRadius)
		val minX = Mth.floor(aabb.minX)
		val minY = Mth.floor(aabb.minY)
		val minZ = Mth.floor(aabb.minZ)
		val maxX = Mth.floor(aabb.maxX)
		val maxY = Mth.floor(aabb.maxY)
		val maxZ = Mth.floor(aabb.maxZ)

		val owner = owner
		val mutablePos = BlockPos.MutableBlockPos()

		for (x in minX..maxX) {
			for (y in minY..maxY) {
				for (z in minZ..maxZ) {
					mutablePos.set(x, y, z)
					val state = level.getBlockState(mutablePos)
					if (!state.isBlock(ModBlockTagsProvider.COLLECTABLE_BY_BOOMEREAPERANG)) continue

					val targetPos = mutablePos.immutable()
					if (owner is Player && !level.mayInteract(owner, targetPos)) continue
					level.destroyBlock(targetPos, true, owner)
				}
			}
		}
	}

	private fun returnToOwner() {
		if (level().isClientSide || !isReturning) return

		val currentOwner = owner
		if (currentOwner == null || !currentOwner.isAlive) {
			val serverOwner = ownerUuid?.let { (level() as? ServerLevel)?.server?.playerList?.getPlayer(it) }
			if (serverOwner != null && serverOwner.isAlive) {
				enterInventory(serverOwner)
			} else {
				discard()
			}
			return
		}

		val maxReturnTicks = ServerConfig.CONFIG.boomerangFlightDurationSeconds.get() * 20 + MAX_RETURN_TICKS
		if (tickCount >= maxReturnTicks) {
			if (currentOwner is Player) {
				enterInventory(currentOwner)
			} else {
				discard()
			}
			return
		}

		val targetPos = Vec3(currentOwner.x, currentOwner.eyeY - 0.4, currentOwner.z)
		val vecTo = position().vectorTo(targetPos)

		if (vecTo.lengthSqr() < 0.25) {
			if (currentOwner is Player) {
				enterInventory(currentOwner)
			} else {
				discard()
			}
			return
		}

		val distanceToTravel = getSpeed().coerceAtMost(vecTo.length())
		deltaMovement = vecTo.normalize().scale(distanceToTravel)
	}

	private fun carryItems() {
		val level = level()
		if (level.isClientSide) return

		val itemPickupRadius = ServerConfig.CONFIG.boomerangItemPickupRadius.get()
		val aabb = boundingBox.inflate(itemPickupRadius)
		val pickupEntities = level.getEntities(this, aabb) {
			it.isAlive && it.isEntity(ModEntityTypeTagsProvider.BOOMERANG_PICKUP)
		}

		for (itemEntity in pickupEntities) {
			if (itemEntity.isAlive) {
				itemEntity.setPos(position())
				itemEntity.deltaMovement = Vec3.ZERO
				itemEntity.resetFallDistance()
			}
		}
	}

	override fun defineSynchedData(builder: SynchedEntityData.Builder) {
		builder.define(DATA_IS_RETURNING, false)
		builder.define(DATA_BOOMERANG_STACK, ItemStack.EMPTY)
	}

	override fun onSyncedDataUpdated(key: EntityDataAccessor<*>) {
		super.onSyncedDataUpdated(key)
		if (key == DATA_IS_RETURNING) {
			noPhysics = isReturning
		}
	}

	override fun addAdditionalSaveData(compound: CompoundTag) {
		super.addAdditionalSaveData(compound)

		val stack = getBoomerangStack()
		if (!stack.isEmpty) {
			compound.put(NBT_BOOMERANG_STACK, stack.save(registryAccess()))
		}
		compound.putBoolean(NBT_IS_RETURNING, isReturning)
		compound.putInt(NBT_FLIGHT_TICKS, tickCount)

		if (hitEntityUuids.isNotEmpty()) {
			val hitList = ListTag()
			for (hitUuid in hitEntityUuids) {
				hitList.add(NbtUtils.createUUID(hitUuid))
			}
			compound.put(NBT_HIT_ENTITIES, hitList)
		}
	}

	override fun readAdditionalSaveData(compound: CompoundTag) {
		super.readAdditionalSaveData(compound)

		if (compound.hasUUID("Owner")) {
			ownerUuid = compound.getUUID("Owner")
		}

		if (compound.contains(NBT_BOOMERANG_STACK, Tag.TAG_COMPOUND.toInt())) {
			val loadedStack = ItemStack.parseOptional(registryAccess(), compound.getCompound(NBT_BOOMERANG_STACK))
			entityData.set(DATA_BOOMERANG_STACK, loadedStack)
		}

		isReturning = compound.getBoolean(NBT_IS_RETURNING)

		if (compound.contains(NBT_FLIGHT_TICKS, Tag.TAG_INT.toInt())) {
			tickCount = compound.getInt(NBT_FLIGHT_TICKS)
		}

		hitEntityUuids.clear()
		if (compound.contains(NBT_HIT_ENTITIES, Tag.TAG_LIST.toInt())) {
			val hitList = compound.getList(NBT_HIT_ENTITIES, Tag.TAG_INT_ARRAY.toInt())
			for (tag in hitList) {
				hitEntityUuids.add(NbtUtils.loadUUID(tag))
			}
		}
	}

	override fun onAddedToLevel() {
		super.onAddedToLevel()
		if (!level().isClientSide) {
			unloadedBoomerangs.remove(uuid)
		}
	}

	override fun onRemovedFromLevel() {
		super.onRemovedFromLevel()
		val level = level()
		if (!level.isClientSide) {
			val reason = removalReason
			if (reason != null && !reason.shouldDestroy()) {
				unloadedBoomerangs[uuid] = level.gameTime
			} else {
				unloadedBoomerangs.remove(uuid)
			}
		}
	}

	override fun canUsePortal(allowPassengers: Boolean): Boolean = false
	override fun isInvulnerable(): Boolean = true
	override fun isInvulnerableTo(source: DamageSource): Boolean = true

	override fun isNoGravity(): Boolean = true
	override fun getDefaultGravity(): Double = 0.0

	companion object {
		private const val NBT_BOOMERANG_STACK = "BoomerangStack"
		private const val NBT_IS_RETURNING = "IsReturning"
		private const val NBT_FLIGHT_TICKS = "FlightTicks"
		private const val NBT_HIT_ENTITIES = "HitEntities"
		private const val MAX_RETURN_TICKS = 20 * 60

		private val DATA_IS_RETURNING: EntityDataAccessor<Boolean> =
			SynchedEntityData.defineId(MagicalBoomerangEntity::class.java, EntityDataSerializers.BOOLEAN)
		private val DATA_BOOMERANG_STACK: EntityDataAccessor<ItemStack> =
			SynchedEntityData.defineId(MagicalBoomerangEntity::class.java, EntityDataSerializers.ITEM_STACK)

		private val unloadedBoomerangs: MutableMap<UUID, Long> = ConcurrentHashMap()

		fun getUnloadedTime(uuid: UUID): Long? = unloadedBoomerangs[uuid]
		fun clearUnloadedTime(uuid: UUID) {
			unloadedBoomerangs.remove(uuid)
		}
	}
}