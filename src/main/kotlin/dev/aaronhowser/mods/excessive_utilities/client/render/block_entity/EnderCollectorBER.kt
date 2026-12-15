package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.client.render.AaronRenderUtil
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderCollectorBlockEntity
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

class EnderCollectorBER(
	val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<EnderCollectorBlockEntity> {

	override fun render(
		blockEntity: EnderCollectorBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val lookingAt = Minecraft.getInstance().hitResult as? BlockHitResult ?: return

		val pos = blockEntity.blockPos
		if (lookingAt.type != HitResult.Type.BLOCK || lookingAt.blockPos != pos) return

		val radius = blockEntity.radius

		AaronRenderUtil.renderCubeWireframeThroughWalls(
			poseStack,
			-radius, -radius, -radius,
			radius + 1, radius + 1, radius + 1,
			0xFFFFFFFF.toInt()
		)

	}

	override fun getRenderBoundingBox(blockEntity: EnderCollectorBlockEntity): AABB {
		return AABB(blockEntity.blockPos).inflate(blockEntity.radius)
	}

}