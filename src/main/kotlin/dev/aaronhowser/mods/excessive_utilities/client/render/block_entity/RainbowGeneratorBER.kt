package dev.aaronhowser.mods.excessive_utilities.client.render.block_entity

import com.mojang.blaze3d.vertex.PoseStack
import dev.aaronhowser.mods.aaron.client.render.AaronRenderUtil
import dev.aaronhowser.mods.aaron.misc.AaronDsls.withPose
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.generator.RainbowGeneratorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider
import net.minecraft.world.phys.AABB
import java.awt.Color

class RainbowGeneratorBER(
	val context: BlockEntityRendererProvider.Context
) : BlockEntityRenderer<RainbowGeneratorBlockEntity> {

	override fun render(
		blockEntity: RainbowGeneratorBlockEntity,
		partialTick: Float,
		poseStack: PoseStack,
		bufferSource: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		if (!blockEntity.blockState.getValue(GeneratorBlock.LIT)) return

		val width = ClientConfig.CONFIG.rainbowGeneratorRayWidth.get().toFloat()
		val length = ClientConfig.CONFIG.rainbowGeneratorRayLength.get().toFloat()

		if (width <= 0 || length <= 0) return

		val tick = blockEntity.level?.gameTime ?: 0L
		val timeFactor = ClientConfig.CONFIG.rainbowGeneratorTimeFactor.get()
		val time = (((tick.toDouble() + partialTick.toDouble()) * timeFactor) % 4.0).toFloat()

		val centerColor = getColorFromTime(time)
		val outerColor = centerColor and 0x00FFFFFF

		poseStack.withPose {
			poseStack.translate(0.5f, 0.5f, 0.5f)

			AaronRenderUtil.renderDragonRays(
				poseStack = poseStack,
				time = time,
				bufferSource = bufferSource,
				centerColor = centerColor,
				outerColor = outerColor,
				rayLength = length,
				rayWidth = width
			)
		}
	}

	private fun getColorFromTime(time: Float): Int {
		val hue = (time % 1) * 360f

		val saturation = 1f
		val brightness = 1f

		return Color.HSBtoRGB(hue / 360f, saturation, brightness)
	}

	override fun getRenderBoundingBox(blockEntity: RainbowGeneratorBlockEntity): AABB {
		val padding = (ClientConfig.CONFIG.rainbowGeneratorRayLength.get() + ClientConfig.CONFIG.rainbowGeneratorRayWidth.get())
			.coerceAtLeast(0.5)
		return AABB(blockEntity.blockPos).inflate(padding)
	}

}