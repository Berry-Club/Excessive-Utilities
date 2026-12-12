package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.client.render.AaronRenderUtil
import dev.aaronhowser.mods.excessive_utilities.block_entity.MagnumTorchBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModBlocks
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB
import net.minecraft.world.phys.Vec3
import kotlin.math.cos
import kotlin.math.sin

class MagnumTorchBER(
	val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<MagnumTorchBlockEntity> {

	override fun render(
		blockEntity: MagnumTorchBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val player = AaronClientUtil.localPlayer ?: return
		if (!player.isHolding(ModBlocks.MAGNUM_TORCH.asItem())) return

		val radius = ServerConfig.CONFIG.magnumTorchRadius.get().toDouble()

		renderSphereWireframeThroughWalls(
			poseStack,
			bufferSource,
			radius,
			color = 0x66FFFFFF
		)

		AaronRenderUtil.renderCubeWireframeThroughWalls(
			poseStack,
			0.0, 0.0, 0.0,
			1.0, 1.0, 1.0,
			color = 0xFFC18D58.toInt()
		)
	}

	override fun getRenderBoundingBox(blockEntity: MagnumTorchBlockEntity): AABB {
		return AABB.INFINITE
	}

	override fun shouldRenderOffScreen(blockEntity: MagnumTorchBlockEntity): Boolean {
		return true
	}

	override fun getViewDistance(): Int {
		return Int.MAX_VALUE
	}

	companion object {
		private const val SPHERE_SEGMENTS = 64

		fun renderSphereWireframeThroughWalls(
			poseStack: PoseStack,
			bufferSource: MultiBufferSource,
			radius: Double,
			color: Int
		) {
			val step = (Math.PI * 2.0) / SPHERE_SEGMENTS

			for (i in 0 until SPHERE_SEGMENTS) {
				val a1 = i * step
				val a2 = (i + 1) * step

				val c1 = radius * cos(a1)
				val s1 = radius * sin(a1)
				val c2 = radius * cos(a2)
				val s2 = radius * sin(a2)

				// XZ plane
				AaronRenderUtil.renderLineThroughWalls(
					poseStack,
					bufferSource,
					Vec3(0.5 + c1, 0.5, 0.5 + s1),
					Vec3(0.5 + c2, 0.5, 0.5 + s2),
					color
				)

				// XY plane
				AaronRenderUtil.renderLineThroughWalls(
					poseStack,
					bufferSource,
					Vec3(0.5 + c1, 0.5 + s1, 0.5),
					Vec3(0.5 + c2, 0.5 + s2, 0.5),
					color
				)

				// YZ plane
				AaronRenderUtil.renderLineThroughWalls(
					poseStack,
					bufferSource,
					Vec3(0.5, 0.5 + c1, 0.5 + s1),
					Vec3(0.5, 0.5 + c2, 0.5 + s2),
					color
				)
			}
		}
	}

}
