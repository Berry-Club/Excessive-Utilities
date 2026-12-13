package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentUtils
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig
import java.util.Locale

object EnderQuarryProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("ender_quarry")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val be = accessor.blockEntity as? EnderQuarryBlockEntity ?: return
		data.putString("Status", be.lastStatusReason.id)
		data.putInt("Buffered", be.getBufferedItemCount())

		val target = be.targetPos
		if (target != null) {
			data.putBoolean("HasTarget", true)
			data.putInt("TargetX", target.x)
			data.putInt("TargetY", target.y)
			data.putInt("TargetZ", target.z)
		}

		val upgrades = be.getUpgrades(removeInvalid = false)
		if (upgrades.isNotEmpty()) {
			val names = upgrades.joinToString(", ") { upgrade ->
				upgrade.id.lowercase().split('_').joinToString(" ") { part ->
					part.replaceFirstChar(Char::uppercase)
				}
			}
			data.putString("Upgrades", names)
		}
	}

	override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
		val data = accessor.serverData
		if (!data.contains("Status")) return

		val statusId = data.getString("Status")
		val color = when (statusId) {
			EnderQuarryBlockEntity.StatusReason.ACTIVE.id -> ChatFormatting.GREEN
			EnderQuarryBlockEntity.StatusReason.STALLED_OUTPUT.id -> ChatFormatting.RED
			EnderQuarryBlockEntity.StatusReason.FINISHED.id -> ChatFormatting.AQUA
			EnderQuarryBlockEntity.StatusReason.REDSTONE_PAUSED.id,
			EnderQuarryBlockEntity.StatusReason.LOW_ENERGY.id -> ChatFormatting.YELLOW

			else -> ChatFormatting.GRAY
		}
		tooltip.add(
			Component.translatable("jade.excessive_utilities.ender_quarry.status.$statusId").withStyle(color)
		)

		if (data.getBoolean("HasTarget")) {
			tooltip.add(
				Component.translatable(
					"jade.excessive_utilities.ender_quarry.target",
					data.getInt("TargetX"),
					data.getInt("TargetY"),
					data.getInt("TargetZ")
				).withStyle(ChatFormatting.GRAY)
			)
		}

		val buffered = data.getInt("Buffered")
		if (buffered > 0) {
			tooltip.add(
				Component.translatable(
					"jade.excessive_utilities.ender_quarry.buffered",
					String.format(Locale.ROOT, "%,d", buffered)
				).withStyle(ChatFormatting.RED)
			)
		}

		if (data.contains("Upgrades")) {
			val upgrades = data.getString("Upgrades")
			if (upgrades.isNotEmpty()) {
				// The server sends title-cased upgrade IDs separated by commas.
				val names = ComponentUtils.formatList(upgrades.split(", ")) { name ->
					Component.translatableWithFallback(ModMenuLang.enderQuarryUpgradeKey(name.replace(' ', '_')), name)
				}
				tooltip.add(
					Component.translatable(ModMenuLang.JADE_ENDER_QUARRY_UPGRADES, names)
						.withStyle(ChatFormatting.LIGHT_PURPLE)
				)
			}
		}
	}
}