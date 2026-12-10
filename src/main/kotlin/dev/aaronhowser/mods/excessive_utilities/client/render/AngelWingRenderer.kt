package dev.aaronhowser.mods.excessive_utilities.client.render

import com.mojang.blaze3d.vertex.PoseStack
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.math.Axis
import dev.aaronhowser.mods.aaron.misc.AaronDsls.withPose
import dev.aaronhowser.mods.excessive_utilities.item.AngelRingItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModAttachmentTypes
import net.minecraft.client.model.EntityModel
import net.minecraft.client.model.HumanoidModel
import net.minecraft.client.renderer.MultiBufferSource
import net.minecraft.client.renderer.RenderType
import net.minecraft.client.renderer.entity.RenderLayerParent
import net.minecraft.client.renderer.texture.OverlayTexture
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.item.ItemStack
import top.theillusivec4.curios.api.SlotContext
import top.theillusivec4.curios.api.client.ICurioRenderer
import java.util.WeakHashMap
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp

class AngelWingRenderer : ICurioRenderer {

	private val flapStates = WeakHashMap<LivingEntity, WingFlapState>()

	override fun <T : LivingEntity, M : EntityModel<T?>> render(
		stack: ItemStack,
		slotContext: SlotContext,
		poseStack: PoseStack,
		renderLayerParent: RenderLayerParent<T, M>,
		renderTypeBuffer: MultiBufferSource,
		light: Int,
		limbSwing: Float,
		limbSwingAmount: Float,
		partialTicks: Float,
		ageInTicks: Float,
		netHeadYaw: Float,
		headPitch: Float
	) {
		val entity = slotContext.entity
		val wingType = entity.getData(ModAttachmentTypes.WINGS)
		if (wingType == AngelRingItem.Type.INVISIBLE) return

		val parentModel = renderLayerParent.model as? HumanoidModel<*> ?: return

		val texture = wingType.textureLocation
		val consumer = renderTypeBuffer.getBuffer(RenderType.entityCutoutNoCull(texture))

		val flying = !entity.onGround()
		val targetSpeed = if (flying) 0.25f else 0.0625f
		val targetAmplitude = if (flying) 20f else 8f
		val previousState = flapStates[entity]
		val state = if (previousState == null) {
			val initialState = WingFlapState(ageInTicks, ageInTicks * targetSpeed, targetAmplitude, targetSpeed)
			flapStates[entity] = initialState
			initialState
		} else {
			previousState
		}

		val elapsedTicks = (ageInTicks - state.lastAge).coerceIn(0f, 5f)
		state.lastAge = ageInTicks

		val blend = 1f - exp(-elapsedTicks * 0.25f)
		state.speed += (targetSpeed - state.speed) * blend
		state.amplitude += (targetAmplitude - state.amplitude) * blend
		state.phase = ((state.phase + elapsedTicks * state.speed) % (2.0 * PI)).toFloat()
		val angle = 25f + (cos(state.phase) + 1f) * state.amplitude


		poseStack.withPose {
			parentModel.body.translateAndRotate(poseStack)
			poseStack.translate(0.0, 0.2, 0.15)
			poseStack.mulPose(Axis.YP.rotationDegrees(90f))

			poseStack.withPose {
				poseStack.mulPose(Axis.YP.rotationDegrees(angle))
				renderQuad(poseStack, consumer, light, isFlipped = false)
			}

			poseStack.withPose {
				poseStack.mulPose(Axis.YP.rotationDegrees(-angle))
				renderQuad(poseStack, consumer, light, isFlipped = true)
			}
		}
	}

	private fun renderQuad(
		poseStack: PoseStack,
		vertexConsumer: VertexConsumer,
		packedLight: Int,
		isFlipped: Boolean
	) {
		val pose = poseStack.last()

		val minX = if (isFlipped) 0f else -1f
		val maxX = if (isFlipped) -1f else 0f

		val minY = -0.5f
		val maxY = 0.5f

		val minU = if (isFlipped) 0f else 1f
		val maxU = if (isFlipped) 1f else 0f

		vertexConsumer.addVertex(pose, minX, minY, 0f)
			.setColor(255, 255, 255, 255)
			.setUv(minU, 0f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(packedLight)
			.setNormal(pose, 0f, 0f, 1f)

		vertexConsumer.addVertex(pose, minX, maxY, 0f)
			.setColor(255, 255, 255, 255)
			.setUv(minU, 1f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(packedLight)
			.setNormal(pose, 0f, 0f, 1f)

		vertexConsumer.addVertex(pose, maxX, maxY, 0f)
			.setColor(255, 255, 255, 255)
			.setUv(maxU, 1f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(packedLight)
			.setNormal(pose, 0f, 0f, 1f)

		vertexConsumer.addVertex(pose, maxX, minY, 0f)
			.setColor(255, 255, 255, 255)
			.setUv(maxU, 0f)
			.setOverlay(OverlayTexture.NO_OVERLAY)
			.setLight(packedLight)
			.setNormal(pose, 0f, 0f, 1f)
	}

	private class WingFlapState(
		var lastAge: Float,
		var phase: Float,
		var amplitude: Float,
		var speed: Float
	)

}