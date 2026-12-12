package dev.aaronhowser.mods.excessive_utilities.datamap

import com.mojang.serialization.Codec
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.registryHolder
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.core.registries.Registries
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.EntityType
import net.neoforged.neoforge.registries.datamaps.DataMapType

class InversionRitualEnemyWeight(
	val weight: Double
) {

	companion object {
		val CODEC: Codec<InversionRitualEnemyWeight> =
			Codec.DOUBLE.xmap(::InversionRitualEnemyWeight, InversionRitualEnemyWeight::weight)

		val DATA_MAP: DataMapType<EntityType<*>, InversionRitualEnemyWeight> =
			DataMapType
				.builder(
					ExcessiveUtilities.modResource("inversion_ritual_enemy_weight"),
					Registries.ENTITY_TYPE,
					CODEC
				)
				.synced(CODEC, true)
				.build()

		fun getRandomType(random: RandomSource): EntityType<*>? {
			val weights = getWeightedTypes()
			if (weights.isEmpty()) return null

			val totalWeight = weights.values.sum()
			if (totalWeight <= 0.0 || !totalWeight.isFinite()) return null

			var roll = random.nextDouble() * totalWeight

			for ((type, weight) in weights) {
				roll -= weight
				if (roll < 0.0) {
					return type
				}
			}

			return null
		}

		private var cachedWeights: Map<EntityType<*>, Double>? = null

		fun invalidateCache() {
			cachedWeights = null
		}

		fun getWeightedTypes(): Map<EntityType<*>, Double> {
			if (cachedWeights == null) {
				resetCache()
			}

			return cachedWeights ?: emptyMap()
		}

		fun resetCache() {
			val weights = mutableMapOf<EntityType<*>, Double>()

			for (type in BuiltInRegistries.ENTITY_TYPE) {
				val weight = type.registryHolder().getData(DATA_MAP)
				if (weight != null && weight.weight > 0.0 && weight.weight.isFinite()) {
					weights[type] = weight.weight
				}
			}

			cachedWeights = weights
		}
	}

}