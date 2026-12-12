package dev.aaronhowser.mods.excessive_utilities.block

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.block_entity.DrumBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import net.minecraft.ChatFormatting
import net.minecraft.core.BlockPos
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.TooltipFlag
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.EntityBlock
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import net.neoforged.neoforge.fluids.FluidStack
import net.neoforged.neoforge.fluids.FluidUtil

class DrumBlock : Block(Properties.ofFullCopy(Blocks.IRON_BLOCK)), EntityBlock {

	override fun newBlockEntity(pos: BlockPos, state: BlockState): BlockEntity {
		return DrumBlockEntity(pos, state)
	}

	override fun useItemOn(
		stack: ItemStack,
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hand: InteractionHand,
		hitResult: BlockHitResult
	): ItemInteractionResult {
		val fluidTransferred = FluidUtil.interactWithFluidHandler(player, hand, level, pos, hitResult.direction)
		return if (fluidTransferred) ItemInteractionResult.sidedSuccess(level.isClientSide) else ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
	}

	override fun useWithoutItem(
		state: BlockState,
		level: Level,
		pos: BlockPos,
		player: Player,
		hitResult: BlockHitResult
	): InteractionResult {
		if (!player.mainHandItem.isEmpty || !player.offhandItem.isEmpty) return InteractionResult.PASS
		sendDrumStatus(level, pos, player)
		return InteractionResult.sidedSuccess(level.isClientSide)
	}

	private fun sendDrumStatus(level: Level, pos: BlockPos, player: Player) {
		if (level.isClientSide) return
		val be = level.getBlockEntity(pos) as? DrumBlockEntity ?: return
		val fluid = be.tank.fluid

		val message = if (fluid.isEmpty) {
			if (be.isCreativeDrum) {
				ModMenuLang.DRUM_STATUS_EMPTY_INFINITE.toComponent()
			} else {
				ModMenuLang.DRUM_STATUS_EMPTY.toComponent("%,d".format(java.util.Locale.ROOT, be.tank.capacity))
			}
		} else {
			if (be.isCreativeDrum) {
				ModMenuLang.DRUM_STATUS_INFINITE.toComponent(fluid.hoverName)
			} else {
				ModMenuLang.DRUM_STATUS_STORED.toComponent(
					fluid.hoverName,
					"%,d".format(java.util.Locale.ROOT, fluid.amount),
					"%,d".format(java.util.Locale.ROOT, be.tank.capacity)
				)
			}
		}

		player.displayClientMessage(message, true)
	}

	override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, context: CollisionContext): VoxelShape {
		return SHAPE
	}

	private fun getCapacity(): Int {
		return when (this) {
			ModBlocks.STONE_DRUM.get() -> ServerConfig.CONFIG.stoneDrumCapacity.let { if (ServerConfig.CONFIG_SPEC.isLoaded) it.get() else it.default }
			ModBlocks.IRON_DRUM.get() -> ServerConfig.CONFIG.ironDrumCapacity.let { if (ServerConfig.CONFIG_SPEC.isLoaded) it.get() else it.default }
			ModBlocks.REINFORCED_LARGE_DRUM.get() -> ServerConfig.CONFIG.reinforcedLargeDrumCapacity.let { if (ServerConfig.CONFIG_SPEC.isLoaded) it.get() else it.default }
			ModBlocks.DEMONICALLY_GARGANTUAN_DRUM.get() -> ServerConfig.CONFIG.demonicallyGargantuanDrumCapacity.let { if (ServerConfig.CONFIG_SPEC.isLoaded) it.get() else it.default }
			ModBlocks.BEDROCKIUM_DRUM.get() -> ServerConfig.CONFIG.bedrockDrumCapacity.let { if (ServerConfig.CONFIG_SPEC.isLoaded) it.get() else it.default }
			ModBlocks.CREATIVE_DRUM.get() -> Int.MAX_VALUE
			else -> 0
		}
	}

	override fun appendHoverText(
		stack: ItemStack,
		context: Item.TooltipContext,
		tooltipComponents: MutableList<Component>,
		tooltipFlag: TooltipFlag
	) {
		val tankContent = stack.get(ModDataComponents.TANK)
		val storedFluid = tankContent?.copy() ?: FluidStack.EMPTY
		val isCreative = this == ModBlocks.CREATIVE_DRUM.get()

		if (!storedFluid.isEmpty) {
			if (isCreative) {
				tooltipComponents += ModMenuLang.DRUM_STORED_INFINITE
					.toComponent(storedFluid.hoverName)
					.withStyle(ChatFormatting.LIGHT_PURPLE)
			} else {
				val amountStr = "%,d".format(storedFluid.amount)
				val capacityStr = "%,d".format(getCapacity())
				tooltipComponents += ModMenuLang.DRUM_STORED
					.toComponent(storedFluid.hoverName, amountStr, capacityStr)
					.withStyle(ChatFormatting.GRAY)
			}
		} else {
			if (isCreative) {
				tooltipComponents += ModMenuLang.DRUM_EMPTY_INFINITE
					.toComponent()
					.withStyle(ChatFormatting.GRAY)
			} else {
				val capacityStr = "%,d".format(getCapacity())
				tooltipComponents += ModMenuLang.DRUM_EMPTY
					.toComponent(capacityStr)
					.withStyle(ChatFormatting.GRAY)
			}
		}
	}

	companion object {
		val SHAPE: VoxelShape = box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0)
	}

}