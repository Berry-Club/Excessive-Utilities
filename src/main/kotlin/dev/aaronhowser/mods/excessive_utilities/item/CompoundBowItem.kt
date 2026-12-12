package dev.aaronhowser.mods.excessive_utilities.item

import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.stats.Stats
import net.minecraft.util.Unit as McUnit
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.Unbreakable
import net.minecraft.world.level.Level
import net.neoforged.neoforge.event.EventHooks

class CompoundBowItem(properties: Properties) : BowItem(properties) {

	override fun use(level: Level, player: Player, hand: InteractionHand): InteractionResultHolder<ItemStack> {
		val itemStack = player.getItemInHand(hand)
		val ret = EventHooks.onArrowNock(itemStack, level, player, hand, true)
		if (ret != null) return ret

		player.startUsingItem(hand)
		return InteractionResultHolder.consume(itemStack)
	}

	override fun releaseUsing(stack: ItemStack, level: Level, entityLiving: LivingEntity, timeLeft: Int) {
		if (entityLiving !is Player) return

		val foundAmmo = entityLiving.getProjectile(stack)
		val ammoStack = if (foundAmmo.isEmpty || foundAmmo.`is`(Items.ARROW)) {
			val baseArrow = if (foundAmmo.isEmpty) ItemStack(Items.ARROW) else foundAmmo.copyWithCount(1)
			baseArrow.apply {
				set(DataComponents.INTANGIBLE_PROJECTILE, McUnit.INSTANCE)
			}
		} else {
			foundAmmo
		}

		var charge = getUseDuration(stack, entityLiving) - timeLeft
		charge = EventHooks.onArrowLoose(stack, level, entityLiving, charge, !ammoStack.isEmpty)
		if (charge < 0) return

		val power = getPowerForTime(charge)
		if (power.toDouble() < 0.1) return

		val projectiles = draw(stack, ammoStack, entityLiving)
		if (level is ServerLevel && projectiles.isNotEmpty()) {
			shoot(
				level,
				entityLiving,
				entityLiving.usedItemHand,
				stack,
				projectiles,
				power * 3.0f,
				1.0f,
				power == 1.0f,
				null
			)
		}

		level.playSound(
			null,
			entityLiving.x,
			entityLiving.y,
			entityLiving.z,
			SoundEvents.ARROW_SHOOT,
			SoundSource.PLAYERS,
			1.0f,
			1.0f / (level.getRandom().nextFloat() * 0.4f + 1.2f) + power * 0.5f
		)
		entityLiving.awardStat(Stats.ITEM_USED.get(this))
	}

	override fun createProjectile(level: Level, shooter: LivingEntity, weapon: ItemStack, ammo: ItemStack, isCrit: Boolean): Projectile {
		val projectile = super.createProjectile(level, shooter, weapon, ammo, isCrit)
		projectile.isNoGravity = true
		return projectile
	}

	companion object {
		val DEFAULT_PROPERTIES: Properties = Properties()
			.stacksTo(1)
			.setNoRepair()
			.component(DataComponents.UNBREAKABLE, Unbreakable(false))
	}

}