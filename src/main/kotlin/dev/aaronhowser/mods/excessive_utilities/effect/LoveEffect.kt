package dev.aaronhowser.mods.excessive_utilities.effect

import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.animal.Animal

class LoveEffect : MobEffect(
	MobEffectCategory.BENEFICIAL,
	0xF1AAFF
) {

	override fun shouldApplyEffectTickThisTick(duration: Int, amplifier: Int): Boolean {
		return true
	}

	override fun applyEffectTick(livingEntity: LivingEntity, amplifier: Int): Boolean {
		if (!livingEntity.level().isClientSide && livingEntity is Animal && livingEntity.age == 0) {
			if (!livingEntity.isInLove) livingEntity.level().broadcastEntityEvent(livingEntity, 18.toByte())
			livingEntity.inLoveTime = maxOf(livingEntity.inLoveTime, 10)
		}

		return true
	}

}