package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.chance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isEntity
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.item.tier.UnstableTier
import net.minecraft.core.component.DataComponents
import net.minecraft.tags.EntityTypeTags
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.EquipmentSlotGroup
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.ai.attributes.AttributeModifier
import net.minecraft.world.entity.ai.attributes.Attributes
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.Unbreakable
import net.minecraft.world.level.Level

class HealingAxeItem(properties: Properties) : AxeItem(UnstableTier, properties) {

	override fun inventoryTick(stack: ItemStack, level: Level, entity: Entity, slotId: Int, isSelected: Boolean) {
		if (level.isClientSide || entity !is Player) return
		if (!isSelected && slotId != Inventory.SLOT_OFFHAND) return

		val chance = ServerConfig.CONFIG.healingAxeChancePerTick.get()
		if (!level.random.chance(chance)) return

		entity.foodData.eat(
			ServerConfig.CONFIG.healingAxeFoodAmount.get(),
			ServerConfig.CONFIG.healingAxeSaturationAmount.get().toFloat()
		)
	}

	override fun onLeftClickEntity(
		stack: ItemStack,
		player: Player,
		entity: Entity
	): Boolean {
		if (entity.level().isClientSide || entity !is LivingEntity) return false
		if (!entity.isAlive || entity.isDeadOrDying) return false

		val isUndead = entity.isEntity(EntityTypeTags.UNDEAD)
		val selfHurtDamage = ServerConfig.CONFIG.healingAxeHealthTransferAmount.get().toFloat()

		if (isUndead) {
			val attackScale = player.getAttackStrengthScale(0.5f)
			player.resetAttackStrengthTicker()

			val hurtSucceeded = entity.hurt(
				player.damageSources().playerAttack(player),
				selfHurtDamage * 4f * attackScale
			)

			if (hurtSucceeded && !player.hasInfiniteMaterials()) {
				player.hurt(player.damageSources().magic(), selfHurtDamage)
			}
		} else {
			val healthBefore = entity.health
			entity.heal(selfHurtDamage)
			val healedAmount = entity.health - healthBefore
			player.resetAttackStrengthTicker()

			if (healedAmount > 0f && !player.hasInfiniteMaterials()) {
				player.hurt(player.damageSources().magic(), selfHurtDamage)
			}
		}

		return true
	}

	companion object {
		val DEFAULT_PROPERTIES: Properties = Properties()
			.stacksTo(1)
			.setNoRepair()
			.component(DataComponents.UNBREAKABLE, Unbreakable(false))
			.attributes(
				createAttributes(UnstableTier, 5f, -3f)
					.withModifierAdded(
						Attributes.ENTITY_INTERACTION_RANGE,
						AttributeModifier(
							ExcessiveUtilities.modResource("healing_axe_range"),
							4.0,
							AttributeModifier.Operation.ADD_VALUE
						),
						EquipmentSlotGroup.MAINHAND
					)
					.withModifierAdded(
						Attributes.BLOCK_INTERACTION_RANGE,
						AttributeModifier(
							ExcessiveUtilities.modResource("healing_axe_range"),
							4.0,
							AttributeModifier.Operation.ADD_VALUE
						),
						EquipmentSlotGroup.MAINHAND
					)
			)
	}

}