package dev.aaronhowser.mods.excessive_utilities.item.component

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isSameItemSameComponents
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toGrayComponent
import dev.aaronhowser.mods.aaron.serialization.AaronExtraStreamCodecs
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import dev.aaronhowser.mods.excessive_utilities.item.ItemFilterItem
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import io.netty.buffer.ByteBuf
import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap
import net.minecraft.core.NonNullList
import net.minecraft.core.component.DataComponentPatch
import net.minecraft.core.component.DataComponentType
import net.minecraft.core.component.DataComponents
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.util.StringRepresentable
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.ItemContainerContents
import java.util.*
import java.util.concurrent.atomic.AtomicLong

data class ItemFilterComponent(
	val itemContents: ItemContainerContents,
	val flags: List<Flag>
) {

	val isInverted: Boolean = Flag.INVERTED in flags
	val useTags: Boolean = Flag.USE_TAGS in flags
	val ignoreDamage: Boolean = Flag.IGNORE_DAMAGE in flags
	val ignoreAllComponents: Boolean = Flag.IGNORE_ALL_COMPONENTS in flags
	private val hasNestedFilter: Boolean = (0 until itemContents.slots).any {
		itemContents.getStackInSlot(it).item is ItemFilterItem
	}

	constructor() : this(ItemContainerContents.EMPTY, emptyList())

	fun withFlags(newFlags: List<Flag>): ItemFilterComponent = copy(flags = newFlags)
	fun withItems(newItems: ItemContainerContents): ItemFilterComponent = copy(itemContents = newItems)

	fun getItems(): NonNullList<ItemStack> {
		val list = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY)
		itemContents.copyInto(list)
		return list
	}

	fun getItem(index: Int): ItemStack {
		if (index !in 0 until CONTAINER_SIZE) return ItemStack.EMPTY
		return itemContents.getStackInSlot(index)
	}

	fun withSetItem(index: Int, itemStack: ItemStack): ItemFilterComponent {
		if (index !in 0 until CONTAINER_SIZE) return this

		val newList = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY)
		itemContents.copyInto(newList)
		newList[index] = itemStack

		return copy(itemContents = ItemContainerContents.fromItems(newList))
	}

	private var lastTagVersion: Long = tagVersion.get()
	private val cache: MutableMap<CacheKey, Boolean> =
		object : LinkedHashMap<CacheKey, Boolean>(64, 0.75f, true) {
			override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey, Boolean>?): Boolean {
				return size > MAX_CACHE_SIZE
			}
		}

	@JvmOverloads
	fun passesFilter(checkedStack: ItemStack, depth: Int = 0): Boolean {
		if (depth >= MAX_NESTING_DEPTH) return false
		if (checkedStack.isEmpty) return isInverted

		if (depth != 0) return checkPassesFilter(checkedStack, depth)
		val currentTagVersion = if (useTags || hasNestedFilter) tagVersion.get() else 0L
		val cacheKey = createCacheKey(checkedStack, currentTagVersion)

		synchronized(cache) {
			if (currentTagVersion != 0L && lastTagVersion != currentTagVersion) {
				cache.clear()
				lastTagVersion = currentTagVersion
			}

			val cachedResult = cache[cacheKey]
			if (cachedResult != null) return cachedResult
		}

		val result = checkPassesFilter(checkedStack, depth)

		synchronized(cache) {
			if (currentTagVersion == 0L || currentTagVersion == tagVersion.get()) {
				if (currentTagVersion != 0L && lastTagVersion != currentTagVersion) {
					cache.clear()
					lastTagVersion = currentTagVersion
				}

				cache[cacheKey] = result
			}
		}

		return result
	}

	private fun createCacheKey(stack: ItemStack, currentTagVersion: Long): CacheKey {
		val components = when {
			ignoreAllComponents && !hasNestedFilter -> DataComponentPatch.EMPTY
			ignoreDamage && !hasNestedFilter -> {
				val patch = stack.componentsPatch
				if (patch.get(DataComponents.DAMAGE) == null) {
					patch
				} else {
					patch.forget { it === DataComponents.DAMAGE }
				}
			}

			else -> stack.componentsPatch
		}

		return CacheKey(stack.item, components, currentTagVersion)
	}

	private fun checkPassesFilter(checkedStack: ItemStack, depth: Int): Boolean {
		for (slot in 0 until itemContents.slots) {
			val stackInFilter = itemContents.getStackInSlot(slot)
			if (stackInFilter.isEmpty) continue

			// Allow for nested Item Filters
			// If it passes the nested Filter, return true (unless the outer Filter is inverted)
			if (stackInFilter.isItem(ModItems.ITEM_FILTER)) {
				val passesNestedFilter = ItemFilterItem.passesFilter(stackInFilter, checkedStack, depth + 1)
				if (passesNestedFilter) return !isInverted
				continue
			}

			// If using tags it ignores item + components and just checks if
			// the stack in the filter has any of the tags of the checked stack
			if (useTags) {
				val tagsMatch = stackInFilter.tags.anyMatch { checkedStack.isItem(it) }
				if (tagsMatch) return !isInverted
			}

			// At this point it can only pass it's the same item
			if (!stackInFilter.isItem(checkedStack.item)) continue

			// Everything after this is just comparing components
			// If we're ignoring components, none of that matters
			if (ignoreAllComponents) {
				return !isInverted
			}

			// If we're ignoring damage, remove the damage component and compare the rest
			if (ignoreDamage) {
				if (isSameComponentsWithoutDamage(stackInFilter, checkedStack)) {
					return !isInverted
				}
				continue
			}

			if (stackInFilter.isSameItemSameComponents(checkedStack)) {
				return !isInverted
			}
		}

		// To reach here, checkedStack has to match with none of the stacks in the filter,
		// so return false (or true if inverted)

		return isInverted
	}

	companion object {
		const val CONTAINER_SIZE = 16
		const val MAX_NESTING_DEPTH = 16
		const val MAX_CACHE_SIZE = 512

		private val tagVersion = AtomicLong(1L)

		fun invalidateTagCache() {
			tagVersion.incrementAndGet()
		}

		val CODEC: Codec<ItemFilterComponent> =
			RecordCodecBuilder.create { instance ->
				instance.group(
					ItemContainerContents.CODEC
						.optionalFieldOf("items", ItemContainerContents.EMPTY)
						.forGetter(ItemFilterComponent::itemContents),
					Flag.CODEC.listOf()
						.optionalFieldOf("flags", emptyList())
						.forGetter(ItemFilterComponent::flags)
				).apply(instance, ::ItemFilterComponent)
			}

		val STREAM_CODEC: StreamCodec<RegistryFriendlyByteBuf, ItemFilterComponent> =
			StreamCodec.composite(
				ItemContainerContents.STREAM_CODEC, ItemFilterComponent::itemContents,
				Flag.STREAM_CODEC.apply(ByteBufCodecs.list()), ItemFilterComponent::flags,
				::ItemFilterComponent
			)

		private fun isSameComponentsWithoutDamage(leftStack: ItemStack, rightStack: ItemStack): Boolean {
			if (leftStack.item != rightStack.item) return false

			val leftMap = Reference2ObjectOpenHashMap<DataComponentType<*>, Optional<*>>()
			val rightMap = Reference2ObjectOpenHashMap<DataComponentType<*>, Optional<*>>()

			for ((type, value) in leftStack.componentsPatch.entrySet()) {
				if (type === DataComponents.DAMAGE) continue
				leftMap[type] = value
			}

			for ((type, value) in rightStack.componentsPatch.entrySet()) {
				if (type === DataComponents.DAMAGE) continue
				rightMap[type] = value
			}

			return leftMap == rightMap
		}
	}

	data class CacheKey(
		val item: Item,
		val components: DataComponentPatch,
		val tagVersion: Long = 0L
	) {
		constructor(stack: ItemStack) : this(stack.item, stack.componentsPatch)
	}

	enum class Flag(
		private val id: String,
		private val messageOn: String,
		private val messageOf: String
	) : StringRepresentable {
		INVERTED("inverted", ModMenuLang.INVERTED_ON, ModMenuLang.INVERTED_OFF),
		USE_TAGS("use_tags", ModMenuLang.USE_TAGS_ON, ModMenuLang.USE_TAGS_OFF),
		IGNORE_DAMAGE("ignore_damage", ModMenuLang.IGNORE_DAMAGE_ON, ModMenuLang.IGNORE_DAMAGE_OFF),
		IGNORE_ALL_COMPONENTS("ignore_all_components", ModMenuLang.IGNORE_ALL_COMPONENTS_ON, ModMenuLang.IGNORE_ALL_COMPONENTS_OFF)
		;

		override fun getSerializedName(): String = id

		fun getMessage(isOn: Boolean): MutableComponent {
			val message = if (isOn) messageOn else messageOf
			return message.toGrayComponent()
		}

		companion object {
			val CODEC: StringRepresentable.EnumCodec<Flag> = StringRepresentable.fromEnum { entries.toTypedArray() }
			val STREAM_CODEC: StreamCodec<ByteBuf, Flag> = AaronExtraStreamCodecs.enumStreamCodec(Flag::class.java)
		}
	}

}