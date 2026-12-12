package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isServerSide
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.*
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.LevelEvent
import net.minecraft.world.level.block.state.BlockState

class SickleItem(properties: Properties) : Item(properties) {

	override fun mineBlock(
		stack: ItemStack,
		level: Level,
		state: BlockState,
		pos: BlockPos,
		miningEntity: LivingEntity
	): Boolean {
		if (isSickling.get()) return true
		if (!isCorrectToolForDrops(stack, state)) return false

		if (level.isServerSide) {
			stack.hurtAndBreak(1, miningEntity, EquipmentSlot.MAINHAND)
			if (stack.isEmpty) return true

			val radius = stack.getOrDefault(ModDataComponents.RADIUS.get(), 1)
			val blocks = BlockPos.betweenClosed(
				pos.offset(-radius, -radius, -radius),
				pos.offset(radius, radius, radius)
			)

			isSickling.set(true)
			try {
				for (block in blocks) {
					if (block == pos) continue

					val targetPos = block.immutable()
					val stateThere = level.getBlockState(targetPos)
					if (!isCorrectToolForDrops(stack, stateThere)) continue

					val broken = if (miningEntity is ServerPlayer) {
						if (!level.mayInteract(miningEntity, targetPos)) continue
						miningEntity.gameMode.destroyBlock(targetPos)
					} else {
						if (miningEntity is Player && !level.mayInteract(miningEntity, targetPos)) continue
						Block.dropResources(stateThere, level, targetPos, level.getBlockEntity(targetPos), miningEntity, stack)
						level.removeBlock(targetPos, false)
						true
					}

					if (broken) {
						level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, targetPos, Block.getId(stateThere))
						stack.hurtAndBreak(1, miningEntity, EquipmentSlot.MAINHAND)
						if (stack.isEmpty) {
							return true
						}
					}
				}
			} finally {
				isSickling.set(false)
			}
		}

		return true
	}

	companion object {
		private val isSickling: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

		fun getDefaultProperties(tier: Tier): Properties {
			return Properties()
				.component(
					DataComponents.TOOL,
					tier.createToolProperties(ModBlockTagsProvider.SICKLE_MINEABLE)
				)
				.component(
					ModDataComponents.RADIUS.get(),
					when (tier) {
						Tiers.WOOD -> 1
						Tiers.STONE -> 2
						Tiers.GOLD -> 1
						Tiers.IRON -> 3
						Tiers.DIAMOND -> 4
						Tiers.NETHERITE -> 5
						else -> 1
					}
				)
				.durability(
					when (tier) {
						Tiers.WOOD -> 531
						Tiers.STONE -> 1179
						Tiers.GOLD -> 288
						Tiers.IRON -> 2250
						Tiers.DIAMOND -> 14049
						Tiers.NETHERITE -> 30074
						else -> tier.uses
					}
				)
				.attributes(
					DiggerItem.createAttributes(tier, 0f, -3f)
				)
		}
	}

}