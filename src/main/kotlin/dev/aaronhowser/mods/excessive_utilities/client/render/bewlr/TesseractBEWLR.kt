package dev.aaronhowser.mods.excessive_utilities.client.render.bewlr

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.misc.AaronDsls.withPose
import dev.aaronhowser.mods.excessive_utilities.config.ClientConfig
import net.minecraft.client.Minecraft
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.util.Mth
import net.minecraft.world.item.ItemDisplayContext
import net.minecraft.world.item.ItemStack
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

class TesseractBEWLR : BlockEntityWithoutLevelRenderer(
	Minecraft.getInstance().blockEntityRenderDispatcher,
	Minecraft.getInstance().entityModels
) {

	override fun renderByItem(
		stack: ItemStack,
		displayContext: ItemDisplayContext,
		poseStack: PoseStack,
		buffer: MultiBufferSource,
		packedLight: Int,
		packedOverlay: Int
	) {
		val gameTime = AaronClientUtil.localLevel?.gameTime ?: 0L
		val time = gameTime.toDouble() + Minecraft.getInstance().timer.gameTimeDeltaTicks.toDouble()
		val vertexConsumer = buffer.getBuffer(RenderType.lines())

		poseStack.withPose {
			poseStack.translate(0.5, 0.5, 0.5)
			poseStack.scale(0.82f, 0.82f, 0.82f)

			if (displayContext == ItemDisplayContext.GUI) {
				poseStack.translate(-0.125, -0.125, 0.0)
				poseStack.scale(0.75f, 0.75f, 0.75f)

				poseStack.mulPose(Axis.XP.rotationDegrees(28f))
				poseStack.mulPose(Axis.YP.rotationDegrees(-36f))
			}

			renderCyclingSquares(poseStack, vertexConsumer, time)
		}
	}

	companion object {
		private const val AMOUNT_SQUARES = 4
		private val SQUARE_HALF_SIZES = FloatArray(AMOUNT_SQUARES)
		private val SQUARE_ZS = FloatArray(AMOUNT_SQUARES)
		private val SQUARE_COLORS = IntArray(AMOUNT_SQUARES)

		private fun renderCyclingSquares(
			poseStack: PoseStack,
			vertexConsumer: VertexConsumer,
			time: Double
		) {
			val phaseStep = (Math.PI * 2) / AMOUNT_SQUARES

			val speed = ClientConfig.CONFIG.tesseractSpeed.get()
			val innerColor = ClientConfig.CONFIG.tesseractInnerColor.get()
			val outerColor = ClientConfig.CONFIG.tesseractOuterColor.get()
			val baseAngle = (speed * time) % (Math.PI * 2)

			for (i in 0 until AMOUNT_SQUARES) {
				val phaseOffset = phaseStep * i

				val loopAngle = baseAngle + phaseOffset
				val rawLoopProgress = (loopAngle + Math.PI / 2) / (Math.PI * 2)
				val loopProgress = (rawLoopProgress - floor(rawLoopProgress)).toFloat()

				val scale = when (loopProgress) {
					in 0.0f..0.125f -> {
						val shrinkProgress = Mth.inverseLerp(loopProgress, 0f, 0.125f)
						Mth.lerp(shrinkProgress, 0.75f, 0.5f)
					}

					in 0.125f..0.375f -> 0.5f

					in 0.375f..0.5f -> {
						val growProgress = Mth.inverseLerp(loopProgress, 0.375f, 0.5f)
						Mth.lerp(growProgress, 0.5f, 0.75f)
					}

					// 0.5 = it hit the other side

					else -> {
						val arcProgress = Mth.inverseLerp(loopProgress, 0.5f, 1f)
						Mth.lerp(sin(arcProgress * Math.PI).toFloat(), 0.75f, 1f)
					}
				}

				val dz = if (loopProgress <= 0.5) {
					2 * loopProgress
				} else {
					val rawDepth = 2 - 2 * loopProgress
					val outerProgress = Mth.inverseLerp(loopProgress, 0.5f, 1f)
					val cubeDepth = 0.5f + if (outerProgress < 0.5f) scale / 2 else -scale / 2
					val cubeBlend = abs(sin(outerProgress * Math.PI * 2)).toFloat()

					Mth.lerp(cubeBlend, rawDepth, cubeDepth)
				}

				val color = if (i < AMOUNT_SQUARES / 2) {
					innerColor
				} else {
					outerColor
				}

				SQUARE_HALF_SIZES[i] = 0.5f * scale
				SQUARE_ZS[i] = -dz
				SQUARE_COLORS[i] = color
			}

			for (i in 0 until AMOUNT_SQUARES) {
				val nextIndex = (i + 1) % AMOUNT_SQUARES
				val halfSize = SQUARE_HALF_SIZES[i]
				val z = SQUARE_ZS[i]
				val color = SQUARE_COLORS[i]
				val nextHalfSize = SQUARE_HALF_SIZES[nextIndex]
				val nextZ = SQUARE_ZS[nextIndex]
				val nextColor = SQUARE_COLORS[nextIndex]

				renderSquare(poseStack, vertexConsumer, halfSize, z, color)

				val armColor = if (color == nextColor) {
					color
				} else {
					outerColor
				}

				renderCornerArms(poseStack, vertexConsumer, halfSize, z, nextHalfSize, nextZ, armColor)
			}
		}

		private fun renderCornerArms(
			poseStack: PoseStack,
			vertexConsumer: VertexConsumer,
			halfSize: Float,
			z: Float,
			otherHalfSize: Float,
			otherZ: Float,
			color: Int
		) {
			val min = -halfSize
			val max = halfSize
			val otherMin = -otherHalfSize
			val otherMax = otherHalfSize

			line(poseStack, vertexConsumer, min, min, z, otherMin, otherMin, otherZ, color)
			line(poseStack, vertexConsumer, max, min, z, otherMax, otherMin, otherZ, color)
			line(poseStack, vertexConsumer, max, max, z, otherMax, otherMax, otherZ, color)
			line(poseStack, vertexConsumer, min, max, z, otherMin, otherMax, otherZ, color)
		}

		private fun renderSquare(
			poseStack: PoseStack,
			vertexConsumer: VertexConsumer,
			halfSize: Float,
			z: Float,
			color: Int
		) {
			val min = -halfSize
			val max = halfSize

			line(poseStack, vertexConsumer, min, min, z, max, min, z, color)
			line(poseStack, vertexConsumer, max, min, z, max, max, z, color)
			line(poseStack, vertexConsumer, max, max, z, min, max, z, color)
			line(poseStack, vertexConsumer, min, max, z, min, min, z, color)
		}

		private fun line(
			poseStack: PoseStack,
			vertexConsumer: VertexConsumer,
			x1: Float,
			y1: Float,
			z1: Float,
			x2: Float,
			y2: Float,
			z2: Float,
			color: Int
		) {
			val pose = poseStack.last()

			val dx = x2 - x1
			val dy = y2 - y1
			val dz = z2 - z1
			val length = sqrt(dx * dx + dy * dy + dz * dz)
			val normalX = if (length == 0f) 0f else dx / length
			val normalY = if (length == 0f) 0f else dy / length
			val normalZ = if (length == 0f) 1f else dz / length

			vertex(pose, vertexConsumer, x1, y1, z1, color, normalX, normalY, normalZ)
			vertex(pose, vertexConsumer, x2, y2, z2, color, normalX, normalY, normalZ)
		}

		private fun vertex(
			pose: PoseStack.Pose,
			vertexConsumer: VertexConsumer,
			x: Float,
			y: Float,
			z: Float,
			color: Int,
			normalX: Float,
			normalY: Float,
			normalZ: Float
		) {
			vertexConsumer.addVertex(pose, x, y, z)
				.setColor(color)
				.setNormal(pose, normalX, normalY, normalZ)
		}
	}

	object ClientItemExtensions : IClientItemExtensions {
		val BEWLR = TesseractBEWLR()

		override fun getCustomRenderer(): BlockEntityWithoutLevelRenderer {
			return BEWLR
		}
	}

}
