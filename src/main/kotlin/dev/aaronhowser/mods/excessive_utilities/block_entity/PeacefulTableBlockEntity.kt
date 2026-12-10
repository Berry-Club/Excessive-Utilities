package dev.aaronhowser.mods.excessive_utilities.block_entity

import com.mojang.authlib.GameProfile
import com.mojang.datafixers.util.Either
import dev.aaronhowser.mods.aaron.fake_player.BetterFakePlayerFactory
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.chance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getUuidOrNull
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.putUuidIfNotNull
import dev.aaronhowser.mods.aaron.misc.AaronUtil
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlockEntityTypes
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.Holder
import net.minecraft.core.HolderLookup
import net.minecraft.nbt.CompoundTag
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.Difficulty
import net.minecraft.world.DifficultyInstance
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.*
import net.minecraft.world.entity.ai.attributes.Attribute
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.SwordItem
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.storage.loot.LootParams
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets
import net.minecraft.world.level.storage.loot.parameters.LootContextParams
import net.neoforged.neoforge.capabilities.Capabilities
import net.neoforged.neoforge.common.CommonHooks
import net.neoforged.neoforge.common.extensions.IOwnedSpawner
import net.neoforged.neoforge.common.util.FakePlayer
import net.neoforged.neoforge.event.EventHooks
import net.neoforged.neoforge.items.IItemHandler
import net.neoforged.neoforge.items.IItemHandlerModifiable
import net.neoforged.neoforge.items.ItemHandlerHelper
import java.lang.ref.WeakReference
import java.util.*
import kotlin.jvm.optionals.getOrNull
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

class PeacefulTableBlockEntity(
	pos: BlockPos,
	blockState: BlockState
) : BlockEntity(ModBlockEntityTypes.PEACEFUL_TABLE.get(), pos, blockState), IOwnedSpawner {

	private var uuid: UUID? = null
	private var fakePlayer: WeakReference<FakePlayer>? = null

	private var isFirstTick = true

	private fun initFakePlayer() {
		val level = level as? ServerLevel ?: return

		if (this.uuid == null) {
			this.uuid = UUID.randomUUID()
			setChanged()
		}

		val gameProfile = GameProfile(this.uuid, "EU_PeacefulTable")
		val fakePlayer = BetterFakePlayerFactory.get(level, gameProfile) { PeacefulTableFakePlayer(level, gameProfile) }

		fakePlayer.isSilent = true
		fakePlayer.setOnGround(true)

		this.fakePlayer = WeakReference(fakePlayer)
		setChanged()
	}

	private fun tick(level: ServerLevel) {
		if (ServerConfig.CONFIG.peacefulTableOnlyInPeaceful.get()
			&& level.difficulty != Difficulty.PEACEFUL
		) return

		if (isFirstTick) {
			isFirstTick = false
			initFakePlayer()
		}

		val chancePerTick = ServerConfig.CONFIG.peacefulTableChancePerTick.get()
		if (!level.random.chance(chancePerTick)) return

		val fakePlayer = this.fakePlayer?.get() ?: return

		val adjacentInventories = mutableListOf<IItemHandler>()
		var swordInventory: IItemHandler? = null
		var swordSlot = -1
		var sword = ItemStack.EMPTY

		for (direction in Direction.entries) {
			val inventory = level.getCapability(
				Capabilities.ItemHandler.BLOCK,
				blockPos.relative(direction),
				direction.opposite
			) ?: continue
			adjacentInventories.add(inventory)

			if (swordInventory != null) continue
			for (slot in 0 until inventory.slots) {
				val stack = inventory.getStackInSlot(slot)
				if (stack.item !is SwordItem) continue

				if (inventory !is IItemHandlerModifiable) {
					if (!inventory.isItemValid(slot, stack)) continue
					if (inventory.extractItem(slot, 1, true).isEmpty) continue
				}

				swordInventory = inventory
				swordSlot = slot
				sword = stack.copy()
				break
			}
		}

		val inventory = swordInventory ?: return
		val mob = getMobToSpawn(this) ?: return

		fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, sword)
		try {
			val hitsToKill = getHitsToKill(fakePlayer, mob)
			if (hitsToKill <= 0) return

			var dropsInserted = false
			for (drop in getDrops(mob, fakePlayer)) {
				var remainder = drop.copy()

				for (adjacentInventory in adjacentInventories) {
					if (remainder.isEmpty) break
					remainder = ItemHandlerHelper.insertItemStacked(adjacentInventory, remainder, false)
				}

				if (remainder.count < drop.count) dropsInserted = true
			}

			if (!dropsInserted || !ItemStack.matches(inventory.getStackInSlot(swordSlot), sword)) return

			if (inventory is IItemHandlerModifiable) {
				sword.hurtAndBreak(hitsToKill, fakePlayer, EquipmentSlot.MAINHAND)
				inventory.setStackInSlot(swordSlot, sword)
			} else {
				val extractedSword = inventory.extractItem(swordSlot, 1, false)
				if (extractedSword.isEmpty) return

				extractedSword.hurtAndBreak(hitsToKill, fakePlayer, EquipmentSlot.MAINHAND)
				if (!extractedSword.isEmpty) {
					val remainder = inventory.insertItem(swordSlot, extractedSword, false)
					if (!remainder.isEmpty) Block.popResource(level, blockPos, remainder)
				}
			}
		} finally {
			fakePlayer.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY)
		}
	}


	override fun getOwner(): Either<BlockEntity, Entity> {
		return Either.left(this)
	}

	override fun saveAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.saveAdditional(tag, registries)
		tag.putUuidIfNotNull(UUID_NBT, this.uuid)
	}

	override fun loadAdditional(tag: CompoundTag, registries: HolderLookup.Provider) {
		super.loadAdditional(tag, registries)

		this.uuid = tag.getUuidOrNull(UUID_NBT)
	}

	companion object {
		const val UUID_NBT = "UUID"
		private const val MAX_HITS_TO_KILL = 1_000

		fun tick(
			level: Level,
			blockPos: BlockPos,
			blockState: BlockState,
			blockEntity: PeacefulTableBlockEntity
		) {
			if (level is ServerLevel) {
				blockEntity.tick(level)
			}
		}

		private fun getMobToSpawn(table: PeacefulTableBlockEntity): Mob? {
			val level = table.level as? ServerLevel ?: return null
			val pos = table.blockPos

			val possibleMobTypes = level.getBiome(pos).value().mobSettings.getMobs(MobCategory.MONSTER)

			val entityType = possibleMobTypes
				.getRandom(level.random)
				.getOrNull()
				?.type
				?: return null

			val mob = entityType.create(level) as? Mob ?: return null
			mob.moveTo(pos.bottomCenter)

			EventHooks.finalizeMobSpawnSpawner(
				mob,
				level,
				DifficultyInstance(
					Difficulty.HARD,
					level.dayTime,
					level.getChunkAt(pos).inhabitedTime,
					level.moonBrightness
				),
				MobSpawnType.SPAWNER,
				null,
				table,
				true
			)

			val vehicle = mob.vehicle
			if (vehicle != null) {
				mob.stopRiding()
				vehicle.discard()
			}

			return mob
		}

		private fun getHitsToKill(fakePlayer: FakePlayer, mob: Mob): Int {
			val damage = fakePlayer.getAttributeValue(Attributes.ATTACK_DAMAGE)
			val armor = mob.getAttributeValue(Attributes.ARMOR)
			val toughness = mob.getAttributeValue(Attributes.ARMOR_TOUGHNESS)

			val damageReduction = min(
				80.0,
				max(
					(4.0 / 5.0) * armor,
					4.0 * armor - ((16.0 * damage) / (toughness + 8.0))
				)
			).coerceAtLeast(0.0) / 100.0

			val effectiveDamage = damage * (1.0 - damageReduction)
			if (!effectiveDamage.isFinite() || effectiveDamage <= 0.0) return 0

			return ceil(mob.health / effectiveDamage).toInt().coerceIn(1, MAX_HITS_TO_KILL)
		}


		private fun getDrops(mob: Mob, fakePlayer: FakePlayer): List<ItemStack> {
			val level = mob.level() as? ServerLevel ?: return emptyList()
			val damageSource = level.damageSources().playerAttack(fakePlayer)

			mob.captureDrops(mutableListOf())

			val lootTable = level.server.reloadableRegistries().getLootTable(mob.lootTable)
			val lootParamsBuilder = LootParams.Builder(level)
				.withParameter(LootContextParams.THIS_ENTITY, mob)
				.withParameter(LootContextParams.ORIGIN, mob.position())
				.withParameter(LootContextParams.DAMAGE_SOURCE, damageSource)
				.withOptionalParameter(LootContextParams.ATTACKING_ENTITY, damageSource.entity)
				.withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, damageSource.directEntity)
				.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, fakePlayer).withLuck(fakePlayer.luck)

			val lootParams = lootParamsBuilder.create(LootContextParamSets.ENTITY)
			lootTable.getRandomItems(lootParams, mob.lootTableSeed, mob::spawnAtLocation)

			val drops = mob.captureDrops(null) ?: return emptyList()

			val list = mutableListOf<ItemStack>()

			if (!CommonHooks.onLivingDrops(mob, damageSource, drops, true)) {
				for (drop in drops) {
					list.add(drop.item)
				}
			}

			return AaronUtil.flattenStacks(list)
		}
	}

	class PeacefulTableFakePlayer(level: ServerLevel, name: GameProfile) : FakePlayer(level, name) {

		override fun getAttributeValue(attribute: Holder<Attribute>): Double {
			if (attribute == Attributes.ATTACK_DAMAGE) {
				val attributeModifiers = weaponItem.attributeModifiers.modifiers

				var baseAmount = 1.0
				var multiplyBase = 0.0
				var multiplyTotal = 0.0

				for (entry in attributeModifiers) {
					if (entry.attribute == Attributes.ATTACK_DAMAGE && entry.slot == EquipmentSlotGroup.MAINHAND) {
						val modifier = entry.modifier
						when (modifier.operation) {
							AttributeModifier.Operation.ADD_VALUE -> baseAmount += modifier.amount
							AttributeModifier.Operation.ADD_MULTIPLIED_BASE -> multiplyBase += modifier.amount
							AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL -> multiplyTotal += modifier.amount
						}
					}
				}

				baseAmount *= (1.0 + multiplyBase)
				baseAmount *= (1.0 + multiplyTotal)

				return baseAmount
			}

			return super.getAttributeValue(attribute)
		}

	}

}