package dev.aaronhowser.mods.excessive_utilities.recipe.machine

import com.mojang.serialization.MapCodec
import com.mojang.serialization.codecs.RecordCodecBuilder
import dev.aaronhowser.mods.excessive_utilities.recipe.base.BlockStateIngredient
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeSerializers
import dev.aaronhowser.mods.excessive_utilities.registry.ModRecipeTypes
import net.minecraft.core.HolderLookup
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.server.packs.resources.ResourceManager
import net.minecraft.server.packs.resources.ResourceManagerReloadListener
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.crafting.*
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import java.lang.ref.WeakReference
import java.util.*

class WorldInteractionItemRecipe(
	val optionalRequiredOnBlock: Optional<BlockStateIngredient>,
	val requiredAdjacentBlocks: List<BlockStateIngredient>,
	val optionalRequiredBlockBehind: Optional<BlockStateIngredient>,
	val output: ItemStack
) : Recipe<WorldInteractionItemRecipe.Input> {

	val requiredOnBlock: BlockStateIngredient? = optionalRequiredOnBlock.orElse(null)
	val requiredBlockBehind: BlockStateIngredient? = optionalRequiredBlockBehind.orElse(null)

	override fun matches(input: Input, level: Level): Boolean {
		if (requiredOnBlock != null && !requiredOnBlock.test(input.onBlock)) {
			return false
		}

		val adjacentBlocks = input.adjacentBlocks.toMutableList()

		for (requiredAdjacent in requiredAdjacentBlocks) {
			var foundMatch = false

			val iterator = adjacentBlocks.iterator()

			while (iterator.hasNext()) {
				val next = iterator.next()
				if (requiredAdjacent.test(next)) {
					foundMatch = true
					iterator.remove()
					break
				}
			}

			if (!foundMatch) {
				return false
			}
		}

		if (requiredBlockBehind != null) {
			val blockBehind = input.blockBehind ?: return false
			if (!requiredBlockBehind.test(blockBehind)) {
				return false
			}
		}

		return true
	}

	override fun canCraftInDimensions(width: Int, height: Int): Boolean = true
	override fun assemble(input: Input, registries: HolderLookup.Provider): ItemStack = output.copy()
	override fun getResultItem(registries: HolderLookup.Provider): ItemStack = output

	override fun getSerializer(): RecipeSerializer<*> = ModRecipeSerializers.WORLD_INTERACTION_ITEM.get()
	override fun getType(): RecipeType<*> = ModRecipeTypes.WORLD_INTERACTION_ITEM.get()

	companion object {
		private val cacheLock = Any()
		private val cachedRecipesByManager =
			mutableListOf<Pair<WeakReference<RecipeManager>, List<RecipeHolder<WorldInteractionItemRecipe>>>>()

		fun invalidateCache() {
			synchronized(cacheLock) {
				cachedRecipesByManager.clear()
			}
		}

		fun getRecipe(
			level: Level,
			onBlock: BlockState,
			adjacentBlocks: List<BlockState>,
			blockBehind: BlockState?
		): WorldInteractionItemRecipe? {
			val input = Input(onBlock, adjacentBlocks, blockBehind)

			return getAllRecipes(level.recipeManager)
				.firstOrNull { recipeHolder ->
					recipeHolder.value.matches(input, level)
				}
				?.value
		}

		// Sort recipes so the most specific ones are checked first
		fun getAllRecipes(recipeManager: RecipeManager): List<RecipeHolder<WorldInteractionItemRecipe>> {
			synchronized(cacheLock) {
				val iterator = cachedRecipesByManager.iterator()
				while (iterator.hasNext()) {
					val (managerRef, cachedRecipes) = iterator.next()
					val cachedManager = managerRef.get()
					if (cachedManager == null) {
						iterator.remove()
					} else if (cachedManager === recipeManager) {
						return cachedRecipes
					}
				}

				val sorted = recipeManager.getAllRecipesFor(ModRecipeTypes.WORLD_INTERACTION_ITEM.get())
					.sortedWith(
						compareByDescending<RecipeHolder<WorldInteractionItemRecipe>> {
							it.value.optionalRequiredOnBlock.isPresent
						}.thenByDescending {
							it.value.requiredAdjacentBlocks.size
						}.thenByDescending {
							it.value.optionalRequiredBlockBehind.isPresent
						}
					)
				val immutable = if (sorted.isEmpty()) emptyList() else Collections.unmodifiableList(sorted)
				cachedRecipesByManager.add(WeakReference(recipeManager) to immutable)
				return immutable
			}
		}
	}

	class ReloadListener : ResourceManagerReloadListener {
		override fun onResourceManagerReload(resourceManager: ResourceManager) {
			invalidateCache()
		}
	}

	class Input(
		val onBlock: BlockState,
		val adjacentBlocks: List<BlockState>,
		val blockBehind: BlockState?
	) : RecipeInput {
		override fun getItem(index: Int): ItemStack = ItemStack.EMPTY
		override fun size(): Int = 0
	}

	class Serializer : RecipeSerializer<WorldInteractionItemRecipe> {
		override fun codec(): MapCodec<WorldInteractionItemRecipe> = CODEC
		override fun streamCodec(): StreamCodec<RegistryFriendlyByteBuf, WorldInteractionItemRecipe> = STREAM_CODEC

		companion object {
			val CODEC: MapCodec<WorldInteractionItemRecipe> =
				RecordCodecBuilder.mapCodec { instance ->
					instance.group(
						BlockStateIngredient.CODEC
							.optionalFieldOf("on")
							.forGetter(WorldInteractionItemRecipe::optionalRequiredOnBlock),
						BlockStateIngredient.CODEC.listOf()
							.optionalFieldOf("adjacent", emptyList())
							.forGetter(WorldInteractionItemRecipe::requiredAdjacentBlocks),
						BlockStateIngredient.CODEC
							.optionalFieldOf("behind")
							.forGetter(WorldInteractionItemRecipe::optionalRequiredBlockBehind),
						ItemStack.CODEC
							.fieldOf("output")
							.forGetter(WorldInteractionItemRecipe::output)
					).apply(instance, ::WorldInteractionItemRecipe)
				}

			val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, WorldInteractionItemRecipe> =
				StreamCodec.composite(
					ByteBufCodecs.optional(BlockStateIngredient.STREAM_CODEC), WorldInteractionItemRecipe::optionalRequiredOnBlock,
					BlockStateIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), WorldInteractionItemRecipe::requiredAdjacentBlocks,
					ByteBufCodecs.optional(BlockStateIngredient.STREAM_CODEC), WorldInteractionItemRecipe::optionalRequiredBlockBehind,
					ItemStack.STREAM_CODEC, WorldInteractionItemRecipe::output,
					::WorldInteractionItemRecipe
				)
		}
	}

}