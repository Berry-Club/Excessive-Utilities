package dev.aaronhowser.mods.excessive_utilities.item

import net.minecraft.core.component.DataComponents
import net.minecraft.util.Unit as McUnit
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.entity.projectile.Projectile
import net.minecraft.world.item.BowItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.Unbreakable
import net.minecraft.world.level.Level
import net.neoforged.neoforge.event.entity.living.LivingGetProjectileEvent

class CompoundBowItem(properties: Properties) : BowItem(properties) {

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

		fun handleGetProjectile(event: LivingGetProjectileEvent) {
			if (event.projectileWeaponItemStack.item !is CompoundBowItem || event.entity !is Player) return

			val stack = event.projectileItemStack
			if (!stack.isEmpty && !stack.`is`(Items.ARROW)) return

			// Vanilla consumes the returned stack. Keep the inventory stack intact and prevent free pickups.
			val temporary = if (stack.isEmpty) Items.ARROW.defaultInstance else stack.copyWithCount(1)
			temporary.set(DataComponents.INTANGIBLE_PROJECTILE, McUnit.INSTANCE)
			event.projectileItemStack = temporary
		}
	}

}
