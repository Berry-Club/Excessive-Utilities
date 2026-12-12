package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.ClientGridPower
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerContribution
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.GridPowerHandler
import dev.aaronhowser.mods.excessive_utilities.handler.grid_power.HeldRingGridPowerConsumer
import dev.aaronhowser.mods.excessive_utilities.handler.key_handler.KeyHandler
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.Level
import net.minecraft.world.phys.Vec3
import top.theillusivec4.curios.api.SlotContext
import top.theillusivec4.curios.api.type.capability.ICurioItem
import java.util.WeakHashMap

class FlyingSquidRingItem(properties: Properties) : Item(properties), ICurioItem {

	override fun shouldCauseReequipAnimation(
		oldStack: ItemStack,
		newStack: ItemStack,
		slotChanged: Boolean
	): Boolean {
		return slotChanged
	}

	override fun inventoryTick(
		stack: ItemStack,
		level: Level,
		entity: Entity,
		slotId: Int,
		isSelected: Boolean
	) {
		tick(entity, stack)
	}

	override fun curioTick(slotContext: SlotContext, stack: ItemStack) {
		tick(slotContext.entity(), stack)
	}

	companion object {
		val DEFAULT_PROPERTIES: () -> Properties = {
			Properties()
				.stacksTo(1)
				.component(ModDataComponents.CHARGE.get(), 0)
		}

		private val clientLastActivatedTicks = WeakHashMap<Player, Long>()
		private val serverLastActivatedTicks = WeakHashMap<Player, Long>()

		private fun hasActivatedThisTick(player: Player): Boolean {
			val map = if (player.level().isClientSide) clientLastActivatedTicks else serverLastActivatedTicks
			return map[player] == player.level().gameTime
		}

		private fun markActivatedThisTick(player: Player) {
			val map = if (player.level().isClientSide) clientLastActivatedTicks else serverLastActivatedTicks
			map[player] = player.level().gameTime
		}

		private fun tick(entity: Entity, stack: ItemStack) {
			if (entity is ServerPlayer) {
				addGpConsumer(entity, stack)
			}

			if (entity is Player && canPlayerUse(entity) && !isGridOverloaded(entity) && !hasActivatedThisTick(entity)) {
				flyUp(entity, stack)
			} else {
				recharge(entity, stack)
			}
		}

		private fun flyUp(entity: Player, stack: ItemStack) {
			val charge = stack.getOrDefault(ModDataComponents.CHARGE.get(), 0)
			if (charge <= 0) return

			markActivatedThisTick(entity)
			stack.set(ModDataComponents.CHARGE.get(), charge - 1)

			val movement = entity.deltaMovement
			val dy = movement.y
			val gravity = entity.gravity
			var newDy = dy + gravity * ServerConfig.CONFIG.flyingSquidRingThrustMultiplier.get()
			newDy = newDy.coerceAtMost(ServerConfig.CONFIG.flyingSquidRingMaxUpwardSpeed.get())

			entity.deltaMovement = Vec3(movement.x, newDy, movement.z)
			entity.resetFallDistance()
		}

		private fun recharge(entity: Entity, stack: ItemStack) {
			val maxCharge = ServerConfig.CONFIG.flyingSquidRingDurationTicks.get()
			val currentCharge = stack.getOrDefault(ModDataComponents.CHARGE.get(), 0)
			if (currentCharge >= maxCharge) return

			val rechargeTime = ServerConfig.CONFIG.flyingSquidRingRechargeTicks.get()
			if (rechargeTime <= 0) {
				stack.set(ModDataComponents.CHARGE.get(), maxCharge)
				return
			}

			val step = Math.floorMod(entity.level().gameTime, rechargeTime.toLong())
			val gained = (((step + 1L) * maxCharge / rechargeTime) - (step * maxCharge / rechargeTime)).toInt().coerceAtLeast(0)
			if (gained > 0) {
				stack.set(ModDataComponents.CHARGE.get(), minOf(currentCharge + gained, maxCharge))
			}
		}

		private fun canPlayerUse(player: Player): Boolean {
			return KeyHandler.isHoldingSpace(player)
					&& !player.onGround()
					&& !player.isPassenger
					&& !player.abilities.flying
		}

		private fun isGridOverloaded(player: Player): Boolean {
			if (player.level().isClientSide) {
				return ClientGridPower.isOverloaded
			}

			if (player !is ServerPlayer) return false

			return GridPowerHandler
				.get(player.serverLevel())
				.isOverloaded(player.uuid)
		}

		private fun addGpConsumer(player: ServerPlayer, ringStack: ItemStack): GridPowerContribution.HeldItem {
			val handler = GridPowerHandler.get(player.serverLevel()).getPlayerGrid(player)

			val currentConsumers = handler.getConsumers()
			val existing = currentConsumers
				.filterIsInstance<GridPowerContribution.HeldItem>()
				.firstOrNull {
					val consumerStack = (it as? HeldRingGridPowerConsumer)?.getDisplayStack() ?: it.gpStack
					it.player.uuid == player.uuid &&
							!ringStack.isEmpty &&
							!consumerStack.isEmpty &&
							consumerStack.item == ringStack.item
				}

			if (existing != null) {
				return existing
			}

			val new = PowerConsumer(ringStack, player)

			if (!ringStack.isEmpty) {
				handler.addConsumer(new)
			}

			return new
		}

	}

	class PowerConsumer(
		ringStack: ItemStack,
		player: ServerPlayer
	) : HeldRingGridPowerConsumer(ringStack, player) {

		override fun getAmount(): Double {
			if (player.hasInfiniteMaterials()) return 0.0
			if (!KeyHandler.isHoldingSpace(player)) return 0.0
			if (player.onGround() || player.isPassenger || player.abilities.flying) return 0.0

			return ServerConfig.CONFIG.flyingSquidRingGpCost.get()
		}

	}

}