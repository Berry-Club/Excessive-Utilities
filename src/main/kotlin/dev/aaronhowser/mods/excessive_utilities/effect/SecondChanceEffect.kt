package dev.aaronhowser.mods.excessive_utilities.effect

import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isDamageSource
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.tell
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMessageLang
import dev.aaronhowser.mods.excessive_utilities.registry.ModAttachmentTypes
import dev.aaronhowser.mods.excessive_utilities.registry.ModMobEffects.SECOND_CHANCE
import net.minecraft.sounds.SoundEvents
import net.minecraft.tags.DamageTypeTags
import net.minecraft.world.effect.MobEffect
import net.minecraft.world.effect.MobEffectCategory
import net.minecraft.world.effect.MobEffectInstance
import net.minecraft.world.effect.MobEffects
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent

class SecondChanceEffect : MobEffect(
	MobEffectCategory.BENEFICIAL,
	0x92FAF0
) {

	companion object {
		fun cancelDeath(event: LivingDeathEvent) {
			if (event.isCanceled) return

			val entity = event.entity
			if (entity.level().isClientSide) return
			if (event.source.isDamageSource(DamageTypeTags.BYPASSES_INVULNERABILITY)) return
			if (!entity.hasEffect(SECOND_CHANCE)) return
			if (entity.getData(ModAttachmentTypes.USED_SECOND_CHANCE)) return

			event.isCanceled = true
			entity.setData(ModAttachmentTypes.USED_SECOND_CHANCE, true)
			entity.removeEffect(SECOND_CHANCE)
			entity.health = entity.maxHealth
			entity.addEffect(
				MobEffectInstance(
					MobEffects.WEAKNESS,
					20 * 10
				)
			)

			entity.level()
				.playSound(
					null,
					entity.x,
					entity.y,
					entity.z,
					SoundEvents.TOTEM_USE,
					entity.soundSource,
					1f,
					1f
				)

			entity.tell(ModMessageLang.SECOND_CHANCE_USED.toComponent())
		}
	}

}