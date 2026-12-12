package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.getMinimalTag
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isClientSide
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isEntity
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.registryHolder
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.status
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toGrayComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModEntityTypeTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.core.registries.Registries
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerLevel
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.damagesource.DamageSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.Mob
import net.minecraft.world.entity.OwnableEntity
import net.minecraft.world.entity.item.ItemEntity
import net.minecraft.world.entity.monster.Enemy
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.Level
import net.neoforged.neoforge.common.Tags

class EntityLassoItem(
	val canHoldHostileMobs: Boolean,
	properties: Properties
) : Item(properties) {

	override fun interactLivingEntity(
		stack: ItemStack,
		player: Player,
		interactionTarget: LivingEntity,
		usedHand: InteractionHand
	): InteractionResult {
		if (player.isClientSide
			|| stack.has(ModDataComponents.ENTITY_DATA)
			|| interactionTarget !is Mob
		) {
			return InteractionResult.PASS
		}

		if (!interactionTarget.isAlive || interactionTarget.isDeadOrDying) {
			return InteractionResult.FAIL
		}

		if (interactionTarget.isEntity(ModEntityTypeTagsProvider.LASSO_BLACKLIST)
			|| interactionTarget.isEntity(Tags.EntityTypes.CAPTURING_NOT_SUPPORTED)
			|| interactionTarget.isEntity(Tags.EntityTypes.BOSSES)
		) {
			player.status(ModMessageLang.LASSO_FAIL_BLACKLIST.toComponent())
			return InteractionResult.FAIL
		}

		if (canHoldHostileMobs) {
			if (interactionTarget !is Enemy) {
				player.status(ModMessageLang.LASSO_FAIL_HOSTILE_ONLY.toComponent())
				return InteractionResult.FAIL
			}
		} else {
			if (interactionTarget is Enemy) {
				player.status(ModMessageLang.LASSO_FAIL_PASSIVE_ONLY.toComponent())
				return InteractionResult.FAIL
			}
		}

		if (interactionTarget is OwnableEntity) {
			val owner = interactionTarget.owner
			if (owner != null && owner != player) {
				player.status(ModMessageLang.LASSO_FAIL_OWNERSHIP.toComponent())
				return InteractionResult.FAIL
			}
		}

		if (canHoldHostileMobs) {
			val canPickUp = interactionTarget.health <= (interactionTarget.maxHealth / 2f)
			if (!canPickUp) {
				player.status(ModMessageLang.LASSO_FAIL_HEALTH.toComponent())
				return InteractionResult.FAIL
			}
		}

		interactionTarget.dropLeash(true, true)
		interactionTarget.ejectPassengers()
		interactionTarget.stopRiding()

		val entityNbt = interactionTarget.getMinimalTag(stripUniqueness = false)
		val customNbt = CustomData.of(entityNbt)

		stack.set(ModDataComponents.ENTITY_DATA, customNbt)
		stack.set(ModDataComponents.ENTITY_TYPE, interactionTarget.type.registryHolder())

		interactionTarget.remove(Entity.RemovalReason.DISCARDED)

		return InteractionResult.SUCCESS
	}

	override fun useOn(context: UseOnContext): InteractionResult {
		val stack = context.itemInHand
		if (!stack.has(ModDataComponents.ENTITY_DATA)) return InteractionResult.PASS

		val level = context.level
		if (level !is ServerLevel) return InteractionResult.SUCCESS

		val clickedPos = context.clickedPos
		val clickedFace = context.clickedFace
		val clickedState = level.getBlockState(clickedPos)

		val posToSpawn = if (!clickedState.getCollisionShape(level, clickedPos).isEmpty) {
			val relative = clickedPos.relative(clickedFace)
			val relativeState = level.getBlockState(relative)
			if (relativeState.isSuffocating(level, relative) || relativeState.isCollisionShapeFullBlock(level, relative)) {
				return InteractionResult.FAIL
			}

			relative
		} else if (clickedState.isSuffocating(level, clickedPos)) {
			return InteractionResult.FAIL
		} else {
			clickedPos
		}

		val success = spawnEntityFromStack(stack, level, posToSpawn) != null
		if (!success) return InteractionResult.FAIL

		stack.remove(ModDataComponents.ENTITY_DATA)
		stack.remove(ModDataComponents.ENTITY_TYPE)

		return InteractionResult.SUCCESS
	}

	override fun appendHoverText(
		stack: ItemStack,
		context: TooltipContext,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val entityType = stack.get(ModDataComponents.ENTITY_TYPE) ?: return
		val typeName = entityType.value().description

		val entityData = stack.get(ModDataComponents.ENTITY_DATA)

		if (entityData == null) {
			tooltipComponents += typeName.copy().withStyle(ChatFormatting.GRAY)
			return
		}

		val registries = context.registries() ?: return

		val customNameString = entityData.copyTag().getString("CustomName")
		if (!customNameString.isNullOrEmpty()) {
			val customName = Component.Serializer.fromJson(
				customNameString,
				registries
			)

			if (customName != null) {
				tooltipComponents += ModMenuLang.LASSO_ENTITY_WITH_NAME
					.toGrayComponent(customName, typeName)

				return
			}
		}

		tooltipComponents += typeName

	}

	override fun onDestroyed(
		itemEntity: ItemEntity,
		damageSource: DamageSource
	) {
		spawnEntityFromStack(
			itemEntity.item,
			itemEntity.level(),
			itemEntity.blockPosition()
		)
	}

	companion object {
		val HAS_ENTITY: ResourceLocation = ExcessiveUtilities.modResource("has_entity")
		fun hasEntityPredicate(
			stack: ItemStack,
			localLevel: Level?,
			holdingEntity: LivingEntity?,
			int: Int
		): Float {
			return if (stack.has(ModDataComponents.ENTITY_DATA) || stack.has(ModDataComponents.ENTITY_TYPE)) 1f else 0f
		}

		private fun spawnEntityFromStack(
			stack: ItemStack,
			level: Level,
			pos: BlockPos
		): Entity? {
			if (level !is ServerLevel || !level.isLoaded(pos)) return null

			val entityData = stack.get(ModDataComponents.ENTITY_DATA) ?: return null
			val entityTag = entityData.copyTag()
			val entityTypeString = entityTag.getString("id")

			val entityTypeId = ResourceLocation.tryParse(entityTypeString) ?: return null
			val entityType = level.registryAccess()
				.registryOrThrow(Registries.ENTITY_TYPE)
				.get(entityTypeId)
				?: return null

			val entity = entityType.create(level) ?: return null
			entity.load(entityTag)
			if (level.server.allLevels.any { it.getEntity(entity.uuid) != null }) return null
			entity.setPos(pos.bottomCenter)
			if (!level.noCollision(entity)) return null
			return if (level.addFreshEntity(entity)) entity else null
		}
	}

}