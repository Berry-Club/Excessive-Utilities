package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.client.render.AaronRenderUtil
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.block_entity.ender_porcupine.EnderPorcupineBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import dev.aaronhowser.mods.excessive_utilities.datagen.tag.ModItemTagsProvider
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

class EnderPorcupineBER(
	val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<EnderPorcupineBlockEntity> {

	override fun render(
		blockEntity: EnderPorcupineBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val player = AaronClientUtil.localPlayer ?: return
		val isHoldingRenderItem = player.isHolding { it.isItem(ModItemTagsProvider.RENDER_ENDER_PORCUPINE_WHILE_HOLDING) }
		val hitResult = Minecraft.getInstance().hitResult
		val isLookingAtPorcupine = hitResult is BlockHitResult &&
			hitResult.type == HitResult.Type.BLOCK &&
			hitResult.blockPos == blockEntity.blockPos

		if (!isHoldingRenderItem && !isLookingAtPorcupine) return

		val offset = blockEntity.getCurrentOffset()

		val x = offset.x.toDouble()
		val y = offset.y.toDouble()
		val z = offset.z.toDouble()

		val targetColor = ClientConfig.CONFIG.enderPorcupineCurrentTargetColor.get()

		AaronRenderUtil.renderCubeWireframeThroughWalls(
			poseStack,
			x, y, z,
			x + 1.0, y + 1.0, z + 1.0,
			targetColor
		)

		val minOffset = blockEntity.minimumOffset
		val maxOffset = blockEntity.maximumOffset

		val minX = minOf(minOffset.x, maxOffset.x).toDouble()
		val minY = minOf(minOffset.y, maxOffset.y).toDouble()
		val minZ = minOf(minOffset.z, maxOffset.z).toDouble()
		val maxX = maxOf(minOffset.x, maxOffset.x).toDouble() + 1.0
		val maxY = maxOf(minOffset.y, maxOffset.y).toDouble() + 1.0
		val maxZ = maxOf(minOffset.z, maxOffset.z).toDouble() + 1.0

		val searchVolumeColor = ClientConfig.CONFIG.enderPorcupineSearchVolumeColor.get()

		AaronRenderUtil.renderCubeWireframeThroughWalls(
			poseStack,
			minX, minY, minZ,
			maxX, maxY, maxZ,
			searchVolumeColor
		)

	}

	override fun getRenderBoundingBox(blockEntity: EnderPorcupineBlockEntity): AABB {
		val pos = blockEntity.blockPos
		val min = blockEntity.minimumOffset
		val max = blockEntity.maximumOffset

		val minX = minOf(0, min.x, max.x)
		val minY = minOf(0, min.y, max.y)
		val minZ = minOf(0, min.z, max.z)
		val maxX = maxOf(0, min.x, max.x)
		val maxY = maxOf(0, min.y, max.y)
		val maxZ = maxOf(0, min.z, max.z)

		return AABB(
			(pos.x + minX).toDouble(),
			(pos.y + minY).toDouble(),
			(pos.z + minZ).toDouble(),
			(pos.x + maxX + 1).toDouble(),
			(pos.y + maxY + 1).toDouble(),
			(pos.z + maxZ + 1).toDouble()
		)
	}

}