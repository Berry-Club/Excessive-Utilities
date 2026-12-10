package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.misc.AaronDsls.withPose
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BeaconRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3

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
		val target = blockEntity.targetPos ?: return AABB(blockEntity.blockPos)
		val quarryHeight = blockEntity.blockPos.y
		return AABB(
			target.x.toDouble(),
			minOf(quarryHeight, target.y).toDouble(),
			target.z.toDouble(),
			target.x + 1.0,
			maxOf(quarryHeight, target.y) + 1.0,
			target.z + 1.0
		)
	}

	override fun shouldRender(blockEntity: EnderQuarryBlockEntity, cameraPosition: Vec3): Boolean {
		val target = blockEntity.targetPos ?: return false
		val quarryHeight = blockEntity.blockPos.y
		val nearestHeight = cameraPosition.y.coerceIn(
			minOf(quarryHeight, target.y).toDouble(),
			maxOf(quarryHeight, target.y) + 1.0
		)
		val viewDistance = getViewDistance().toDouble()
		return cameraPosition.distanceToSqr(target.x + 0.5, nearestHeight, target.z + 0.5) <= viewDistance * viewDistance
	}

	override fun getViewDistance(): Int = 256

}