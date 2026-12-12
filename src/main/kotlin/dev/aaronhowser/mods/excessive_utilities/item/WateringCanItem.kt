package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.chance
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isFluid
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.setUnit
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block.EnderLilyBlock
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.FluidTags
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.InteractionResultHolder
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.item.UseAnim
import net.minecraft.world.item.context.UseOnContext
import net.minecraft.world.level.ClipContext
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FarmBlock
import net.minecraft.world.level.material.Fluids
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.SimpleFluidContent

class WateringCanItem(
	val isReinforced: Boolean,
	properties: Properties
) : Item(properties) {

	override fun getUseDuration(stack: ItemStack, entity: LivingEntity): Int = Int.MAX_VALUE
	override fun getUseAnimation(stack: ItemStack): UseAnim = UseAnim.BOW

	override fun shouldCauseReequipAnimation(
		oldStack: ItemStack,
		newStack: ItemStack,
		slotChanged: Boolean
	): Boolean {
		return !oldStack.isItem(newStack.item)
	}

	override fun useOn(context: UseOnContext): InteractionResult {
		val player = context.player ?: return InteractionResult.PASS
		if (!player.isFakePlayer) return InteractionResult.PASS

		val level = context.level
		val stack = context.itemInHand

		if (stack.has(ModDataComponents.IS_BROKEN)) {
			return InteractionResult.FAIL
		}

		if (!isReinforced && ServerConfig.CONFIG.isWateringCanBreakable.get()) {
			if (!level.isClientSide) {
				stack.setUnit(ModDataComponents.IS_BROKEN)
			}
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		if (tryCollectWater(player, stack)) {
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		val clickedPos = context.clickedPos
		if (!isFull(stack) && level.mayInteract(player, clickedPos) && level.getFluidState(clickedPos).isFluid(FluidTags.WATER)) {
			if (!level.isClientSide) {
				refillWater(stack)
			}
			return InteractionResult.sidedSuccess(level.isClientSide)
		}

		if (!player.hasInfiniteMaterials() && needsToBeFilled(stack)) {
			return InteractionResult.FAIL
		}

		if (level is ServerLevel) {
			waterArea(level, player, BlockHitResult(context.clickLocation, context.clickedFace, clickedPos, context.isInside), stack)
		}

		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	override fun use(
		level: Level,
		player: Player,
		usedHand: InteractionHand
	): InteractionResultHolder<ItemStack> {
		val stack = player.getItemInHand(usedHand)

		if (!isReinforced && player.isFakePlayer && ServerConfig.CONFIG.isWateringCanBreakable.get()) {
			stack.setUnit(ModDataComponents.IS_BROKEN)
		}

		if (stack.has(ModDataComponents.IS_BROKEN)) {
			return InteractionResultHolder.fail(stack)
		}

		if (tryCollectWater(player, stack)) {
			return InteractionResultHolder.consume(stack)
		}

		if (!player.hasInfiniteMaterials() && needsToBeFilled(stack)) {
			return InteractionResultHolder.fail(stack)
		}

		if (player.isFakePlayer) {
			if (level !is ServerLevel) return InteractionResultHolder.consume(stack)

			val lookingAt = getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE)
			if (lookingAt.type != HitResult.Type.BLOCK) {
				return InteractionResultHolder.fail(stack)
			}

			waterArea(level, player, lookingAt, stack)
			return InteractionResultHolder.consume(stack)
		}

		player.startUsingItem(usedHand)
		return InteractionResultHolder.consume(stack)
	}

	override fun onUseTick(
		level: Level,
		livingEntity: LivingEntity,
		stack: ItemStack,
		remainingUseDuration: Int
	) {
		if (livingEntity !is Player) return

		if (!isReinforced && livingEntity.isFakePlayer && ServerConfig.CONFIG.isWateringCanBreakable.get()) {
			if (!level.isClientSide) {
				stack.setUnit(ModDataComponents.IS_BROKEN)
			}
			return
		}

		if (stack.has(ModDataComponents.IS_BROKEN)) return

		if (!livingEntity.hasInfiniteMaterials() && needsToBeFilled(stack)) {
			livingEntity.stopUsingItem()
			return
		}

		val lookingAt = getPlayerPOVHitResult(level, livingEntity, ClipContext.Fluid.NONE)
		if (lookingAt.type != HitResult.Type.BLOCK) return

		waterArea(level, livingEntity, lookingAt, stack)
	}

	private fun waterArea(level: Level, player: Player, lookingAt: BlockHitResult, stack: ItemStack) {
		val center = lookingAt.blockPos
		val radius = if (isReinforced) {
			ServerConfig.CONFIG.reinforcedWateringCanRadius.get()
		} else {
			ServerConfig.CONFIG.wateringCanRadius.get()
		}

		if (level.isClientSide) {
			spawnClientParticles(level, lookingAt, radius)
			return
		}

		if (level !is ServerLevel) return

		val blocks = BlockPos.betweenClosed(
			center.offset(-radius, -radius, -radius),
			center.offset(radius, radius, radius)
		)

		val chancePerBlock = if (isReinforced) {
			ServerConfig.CONFIG.reinforcedWateringCanTickChance.get()
		} else {
			ServerConfig.CONFIG.wateringCanTickChance.get()
		}

		for (mutablePos in blocks) {
			if (!level.random.chance(chancePerBlock)) continue
			val pos = mutablePos.immutable()
			if (!level.mayInteract(player, pos)) continue

			val stateThere = level.getBlockState(pos)

			if (stateThere.block is FarmBlock) {
				val moisture = stateThere.getValue(FarmBlock.MOISTURE)
				if (moisture < FarmBlock.MAX_MOISTURE) {
					level.setBlock(
						pos,
						stateThere.setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE),
						Block.UPDATE_CLIENTS
					)
				}
			} else if (stateThere.isRandomlyTicking) {
				stateThere.randomTick(level, pos, level.random)
			}

			if (stateThere.isBlock(Blocks.FIRE)) {
				level.removeBlock(pos, false)
			} else if (
				!isReinforced
				&& stateThere.isBlock(ModBlocks.ENDER_LILY)
				&& ServerConfig.CONFIG.funnyEnderLilyTeleporting.get()
			) {
				EnderLilyBlock.teleportAway(level, pos, stateThere)
			}
		}

		if (player.isFakePlayer) {
			spawnFakePlayerBurstParticles(level, lookingAt.blockPos, radius)
		}

		drainWater(player, stack)
	}

	private fun drainWater(player: Player, stack: ItemStack) {
		if (player.hasInfiniteMaterials()) return
		val heldWater = stack.get(ModDataComponents.TANK) ?: return
		val newAmount = maxOf(heldWater.amount - getWaterPerTick(), 0)
		val newFluidStack = FluidStack(Fluids.WATER, newAmount)
		stack.set(ModDataComponents.TANK, SimpleFluidContent.copyOf(newFluidStack))
	}

	private fun getWaterPerTick(): Int {
		if (!ServerConfig.CONFIG_SPEC.isLoaded) return 10
		return if (isReinforced) {
			ServerConfig.CONFIG.reinforcedWateringCanWaterUsagePerTick.get()
		} else {
			ServerConfig.CONFIG.wateringCanWaterUsagePerTick.get()
		}
	}

	private fun usesWater(): Boolean = getWaterPerTick() > 0

	private fun needsToBeFilled(stack: ItemStack): Boolean {
		if (!usesWater()) return false

		val heldWater = stack.get(ModDataComponents.TANK) ?: return true
		return heldWater.amount < getWaterPerTick()
	}

	private fun isFull(stack: ItemStack): Boolean {
		if (!usesWater()) return true

		val heldWater = stack.get(ModDataComponents.TANK) ?: return false
		return heldWater.amount >= MAX_WATER
	}

	private fun refillWater(stack: ItemStack) {
		val heldAmount = stack.get(ModDataComponents.TANK)?.amount ?: 0
		val newAmount = heldAmount.coerceIn(0, MAX_WATER - 1000) + 1000
		val newFluidStack = FluidStack(Fluids.WATER, newAmount)
		stack.set(ModDataComponents.TANK, SimpleFluidContent.copyOf(newFluidStack))
	}

	private fun tryCollectWater(player: Player, stack: ItemStack): Boolean {
		if (isFull(stack)) return false
		val level = player.level()

		val blockHitResult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.WATER)
		if (blockHitResult.type != HitResult.Type.BLOCK) return false

		val pos = blockHitResult.blockPos
		if (!level.mayInteract(player, pos)) return false

		if (!level.getFluidState(pos).isFluid(FluidTags.WATER)) return false

		if (!level.isClientSide) {
			refillWater(stack)
		}

		return true
	}

	override fun appendHoverText(
		stack: ItemStack,
		context: TooltipContext,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		if (stack.has(ModDataComponents.IS_BROKEN)) {
			tooltipComponents += ModMenuLang.BROKEN.toComponent()
			return
		}

		if (!usesWater()) return

		val heldWater = stack.get(ModDataComponents.TANK)?.amount ?: 0

		val heldFormat = "%,d".format(heldWater)
		val maxFormat = "%,d".format(MAX_WATER)

		tooltipComponents += ModMenuLang.HELD_WATER.toComponent(heldFormat, maxFormat)
	}

	companion object {
		const val MAX_WATER = 10_000

		val DEFAULT_PROPERTIES: () -> Properties = {
			Properties()
				.stacksTo(1)
				.component(ModDataComponents.TANK, SimpleFluidContent.EMPTY)
		}

		val DEFAULT_REINFORCED_PROPERTIES: () -> Properties = {
			Properties()
				.stacksTo(1)
				.component(ModDataComponents.TANK, SimpleFluidContent.EMPTY)
		}

		val IS_BROKEN_PREDICATE = ExcessiveUtilities.modResource("is_broken")
		fun isBroken(
			stack: ItemStack,
			localLevel: Level?,
			holdingEntity: LivingEntity?,
			int: Int
		): Float {
			return if (stack.has(ModDataComponents.IS_BROKEN)) 1f else 0f
		}

		private fun spawnClientParticles(level: Level, hitResult: BlockHitResult, radius: Int) {
			val normal = hitResult.direction.normal
			val baseX = hitResult.location.x + normal.x * 0.1
			val baseY = hitResult.location.y + normal.y * 0.1
			val baseZ = hitResult.location.z + normal.z * 0.1
			val particleCount = 4 * radius

			for (i in 0 until particleCount) {
				val x = baseX + level.random.nextGaussian() * 0.6 * radius
				val z = baseZ + level.random.nextGaussian() * 0.6 * radius
				level.addParticle(ParticleTypes.SPLASH, x, baseY, z, 0.0, 0.0, 0.0)
			}
		}

		private fun spawnFakePlayerBurstParticles(level: ServerLevel, center: BlockPos, radius: Int) {
			val particleCount = (4 * radius).coerceAtMost(32)
			level.sendParticles(
				ParticleTypes.SPLASH,
				center.x + 0.5,
				center.y + 1.1,
				center.z + 0.5,
				particleCount,
				0.4 * radius,
				0.1,
				0.4 * radius,
				0.0
			)
		}
	}

}