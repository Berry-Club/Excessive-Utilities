package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.misc.AaronDsls.withPose
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BeaconRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB

class EnderQuarryBER(
	val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<EnderQuarryBlockEntity> {

	override fun render(
		blockEntity: EnderQuarryBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val target = blockEntity.targetPos ?: return
		val gameTime = blockEntity.level?.gameTime ?: 0

		val pos = blockEntity.blockPos

		val dx = target.x - pos.x
		val dz = target.z - pos.z
		val minY = minOf(pos.y, target.y)
		val maxY = maxOf(pos.y, target.y)
		val height = (maxY - minY + 1).coerceAtLeast(1)

		poseStack.withPose {
			poseStack.translate(dx.toDouble(), (minY - pos.y).toDouble(), dz.toDouble())

			BeaconRenderer.renderBeaconBeam(
				poseStack,
				bufferSource,
				BeaconRenderer.BEAM_LOCATION,
				partialTick,
				1f,
				gameTime,
				0,
				height,
				0xFFFFFFFF.toInt(),
				0.2f,
				0.25f
			)
		}
	}

	override fun getRenderBoundingBox(blockEntity: EnderQuarryBlockEntity): AABB {
		val pos = blockEntity.blockPos
		val target = blockEntity.targetPos ?: return AABB(pos)
		return AABB(
			minOf(pos.x, target.x).toDouble(),
			minOf(pos.y, target.y).toDouble(),
			minOf(pos.z, target.z).toDouble(),
			(maxOf(pos.x, target.x) + 1).toDouble(),
			(maxOf(pos.y, target.y) + 1).toDouble(),
			(maxOf(pos.z, target.z) + 1).toDouble()
		)
	}

	override fun shouldRenderOffScreen(blockEntity: EnderQuarryBlockEntity): Boolean {
		return false
	}

	override fun getViewDistance(): Int {
		return 256
	}

}