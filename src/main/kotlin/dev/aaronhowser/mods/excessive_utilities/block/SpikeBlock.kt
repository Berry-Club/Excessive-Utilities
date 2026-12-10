package dev.aaronhowser.mods.excessive_utilities.block

import com.mojang.authlib.GameProfile
import dev.aaronhowser.mods.excessive_utilities.block_entity.SpikeBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.datapack.ModDamageTypeProvider
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.item.enchantment.EnchantmentHelper
import net.minecraft.world.item.enchantment.ItemEnchantments
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.DirectionProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import net.neoforged.neoforge.common.util.FakePlayerFactory
import java.util.*

class SpikeBlock(
	val damagePerHit: Float,
	val canKill: Boolean = true,
	val dropsExperience: Boolean = false,
	val killsAsPlayer: Boolean = false,
	properties: Properties
) : Block(properties), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
		return SpikeBlockEntity(pos, state)
	}

	init {
		registerDefaultState(
			stateDefinition.any()
				.setValue(FACING, Direction.UP)
		)
	}

	override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
		builder.add(FACING)
	}

	override fun getStateForPlacement(context: BlockPlaceContext): BlockState? {
		return defaultBlockState()
			.setValue(FACING, context.clickedFace)
	}

	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return when (state.getValue(FACING)) {
			Direction.UP -> UP_SHAPE
			Direction.DOWN -> DOWN_SHAPE
			Direction.NORTH -> NORTH_SHAPE
			Direction.SOUTH -> SOUTH_SHAPE
			Direction.WEST -> WEST_SHAPE
			Direction.EAST -> EAST_SHAPE
		}
	}

	override fun getCollisionShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return when (state.getValue(FACING)) {
			Direction.UP -> UP_COLLISION_SHAPE
			Direction.DOWN -> DOWN_COLLISION_SHAPE
			Direction.NORTH -> NORTH_COLLISION_SHAPE
			Direction.SOUTH -> SOUTH_COLLISION_SHAPE
			Direction.WEST -> WEST_COLLISION_SHAPE
			Direction.EAST -> EAST_COLLISION_SHAPE
		}
	}

	override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
		if (entity !is LivingEntity || level !is ServerLevel || !entity.isAlive) return

		val spike = level.getBlockEntity(pos) as? SpikeBlockEntity
		val enchantments = spike?.enchantments ?: ItemEnchantments.EMPTY
		val hasEnchantments = !enchantments.isEmpty

		val weapon = if (hasEnchantments) {
			val sword = ItemStack(Items.NETHERITE_SWORD)
			sword.set(DataComponents.ENCHANTMENTS, enchantments)
			sword
		} else {
			ItemStack.EMPTY
		}

		val fakePlayer = if (killsAsPlayer || (canKill && hasEnchantments)) {
			FakePlayerFactory.get(level, FAKE_PLAYER_PROFILE)
		} else {
			null
		}
		val playerAttack = if (fakePlayer != null) level.damageSources().playerAttack(fakePlayer) else null
		val damageSource = if (killsAsPlayer && playerAttack != null) {
			playerAttack
		} else {
			level.damageSources().source(ModDamageTypeProvider.SPIKE)
		}

		var damage = damagePerHit
		if (hasEnchantments) {
			damage = EnchantmentHelper.modifyDamage(level, weapon, entity, damageSource, damage)
		}
		if (!canKill) {
			damage = damage.coerceAtMost(entity.health - 1f)
		}
		if (damage <= 0f) return

		if (dropsExperience) {
			entity.lastHurtByPlayerTime = 100
		}

		val previousWeapon = fakePlayer?.getItemInHand(InteractionHand.MAIN_HAND) ?: ItemStack.EMPTY
		fakePlayer?.setItemInHand(InteractionHand.MAIN_HAND, weapon)

		try {
			val hurt = entity.hurt(damageSource, damage)
			if (hurt && hasEnchantments && canKill && playerAttack != null) {
				EnchantmentHelper.doPostAttackEffectsWithItemSource(level, entity, playerAttack, weapon)
			}
		} finally {
			fakePlayer?.setItemInHand(InteractionHand.MAIN_HAND, previousWeapon)
		}
	}

	companion object {
		val FACING: DirectionProperty = BlockStateProperties.FACING

		private const val COLLISION_INSET = 0.5
		private val FAKE_PLAYER_PROFILE: GameProfile = GameProfile(
			UUID.fromString("21b80106-00e9-4bf0-b903-3a1caf2da923"),
			"EU_SpikeBlock_Killer"
		)

		val UP_SHAPE: VoxelShape = createShape(Direction.UP)
		val DOWN_SHAPE: VoxelShape = createShape(Direction.DOWN)
		val NORTH_SHAPE: VoxelShape = createShape(Direction.NORTH)
		val SOUTH_SHAPE: VoxelShape = createShape(Direction.SOUTH)
		val WEST_SHAPE: VoxelShape = createShape(Direction.WEST)
		val EAST_SHAPE: VoxelShape = createShape(Direction.EAST)

		val UP_COLLISION_SHAPE: VoxelShape = createShape(Direction.UP, COLLISION_INSET)
		val DOWN_COLLISION_SHAPE: VoxelShape = createShape(Direction.DOWN, COLLISION_INSET)
		val NORTH_COLLISION_SHAPE: VoxelShape = createShape(Direction.NORTH, COLLISION_INSET)
		val SOUTH_COLLISION_SHAPE: VoxelShape = createShape(Direction.SOUTH, COLLISION_INSET)
		val WEST_COLLISION_SHAPE: VoxelShape = createShape(Direction.WEST, COLLISION_INSET)
		val EAST_COLLISION_SHAPE: VoxelShape = createShape(Direction.EAST, COLLISION_INSET)

		private fun createShape(direction: Direction, inset: Double = 0.0): VoxelShape {
			var shape = Shapes.empty()
			val layers = 20
			val totalHeight = 16.0 - inset
			val layerHeight = totalHeight / layers
			val maxHalfWidth = 8.0 - inset
			val insetStep = maxHalfWidth / layers

			fun layerBox(distanceFromBase: Double, layerMaxDistance: Double, min: Double, max: Double): VoxelShape {
				return when (direction) {
					Direction.UP -> box(min, distanceFromBase, min, max, layerMaxDistance, max)
					Direction.DOWN -> box(min, 16.0 - layerMaxDistance, min, max, 16.0 - distanceFromBase, max)
					Direction.NORTH -> box(min, min, 16.0 - layerMaxDistance, max, max, 16.0 - distanceFromBase)
					Direction.SOUTH -> box(min, min, distanceFromBase, max, max, layerMaxDistance)
					Direction.WEST -> box(16.0 - layerMaxDistance, min, min, 16.0 - distanceFromBase, max, max)
					Direction.EAST -> box(distanceFromBase, min, min, layerMaxDistance, max, max)
				}
			}

			for (i in 0 until layers) {
				val distanceFromBase = i * layerHeight
				val layerMaxDistance = distanceFromBase + layerHeight
				val layerInset = inset + i * insetStep
				val min = layerInset
				val max = 16.0 - layerInset

				shape = Shapes.or(
					shape,
					layerBox(distanceFromBase, layerMaxDistance, min, max)
				)
			}

			return shape
		}
	}

}