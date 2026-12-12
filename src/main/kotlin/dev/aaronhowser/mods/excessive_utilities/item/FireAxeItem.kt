package dev.aaronhowser.mods.excessive_utilities.item

import dev.aaronhowser.mods.aaron.block_walker.BlockWalker
import dev.aaronhowser.mods.aaron.block_walker.WalkType
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isBlock
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModBlockTagsProvider
import dev.aaronhowser.mods.excessive_utilities.item.tier.OpiniumTier
import net.minecraft.core.BlockPos
import net.minecraft.core.component.DataComponents
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.AxeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.Unbreakable
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.LevelEvent
import net.minecraft.world.level.block.state.BlockState

class FireAxeItem(properties: Properties) : AxeItem(OpiniumTier, properties) {

	override fun mineBlock(
		stack: ItemStack,
		level: Level,
		state: BlockState,
		pos: BlockPos,
		miningEntity: LivingEntity
	): Boolean {
		if (isFelling.get()) return true

		if (level is ServerLevel && state.isBlock(ModBlockTagsProvider.FIRE_AXE_MINEABLE)) {
			val blockWalker = BlockWalker.Builder(level)
				.walkType(WalkType.ALL_SURROUNDING)
				.startPos(pos)
				.filter { l, p, s -> s.isBlock(ModBlockTagsProvider.FIRE_AXE_MINEABLE) }
				.maxTotalBlocks(10000)
				.maxDistance(100)
				.build()

			val found = blockWalker.locateAllImmediately()

			isFelling.set(true)
			try {
				for (log in found) {
					val logPos = log.block.pos.immutable()
					if (logPos == pos) continue

					val logState = level.getBlockState(logPos)
					if (!logState.isBlock(ModBlockTagsProvider.FIRE_AXE_MINEABLE)) continue

					if (miningEntity is ServerPlayer) {
						if (!level.mayInteract(miningEntity, logPos)) continue
						if (miningEntity.gameMode.destroyBlock(logPos)) {
							level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, logPos, Block.getId(logState))
						}
					} else {
						if (miningEntity is Player && !level.mayInteract(miningEntity, logPos)) continue
						Block.dropResources(logState, level, logPos, level.getBlockEntity(logPos), miningEntity, stack)
						level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, logPos, Block.getId(logState))
						level.removeBlock(logPos, false)
					}
				}
			} finally {
				isFelling.set(false)
			}
		}

		return true
	}

	companion object {
		private val isFelling: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }

		val DEFAULT_PROPERTIES: Properties = Properties()
			.stacksTo(1)
			.component(DataComponents.UNBREAKABLE, Unbreakable(false))
			.attributes(createAttributes(OpiniumTier, 6f, -3.5f))
	}

}