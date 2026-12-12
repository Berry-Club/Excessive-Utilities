package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryActuatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import net.minecraft.ChatFormatting
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import snownee.jade.api.BlockAccessor
import snownee.jade.api.IBlockComponentProvider
import snownee.jade.api.IServerDataProvider
import snownee.jade.api.ITooltip
import snownee.jade.api.config.IPluginConfig
import java.util.Locale

object QuantumQuarryProvider : IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
	private val UID = ExcessiveUtilities.modResource("quantum_quarry")

	override fun getUid(): ResourceLocation = UID

	override fun appendServerData(data: CompoundTag, accessor: BlockAccessor) {
		val blockEntity = accessor.blockEntity
		val be = when (blockEntity) {
			is QuantumQuarryBlockEntity -> blockEntity
			is QuantumQuarryActuatorBlockEntity -> blockEntity.getLinkedQuarry()
			else -> null
		} ?: return
		val status = when {
			!be.hasAllActuators() -> "missing_actuators"
			be.isOutputStalled() -> "stalled_output"
			be.isRedstonePaused() -> "redstone_paused"
			be.getStoredEnergy() < ServerConfig.CONFIG.quantumQuarryFePerBlock.get() -> "low_energy"
			!be.hasMiningTarget() -> "searching"
			else -> "active"
		}
		data.putString("Status", status)
		data.putInt("BlocksBroken", be.getBlocksBroken())

		val biomeKey = be.getTargetBiomeKey()
		if (biomeKey != null) {
			data.putString("Biome", biomeKey.location().toString())
		}
	}

	override fun appendTooltip(tooltip: ITooltip, accessor: BlockAccessor, config: IPluginConfig) {
		val data = accessor.serverData
		if (!data.contains("Status")) return

		val status = data.getString("Status")
		val color = when (status) {
			"active" -> ChatFormatting.GREEN
			"missing_actuators", "stalled_output" -> ChatFormatting.RED
			else -> ChatFormatting.YELLOW
		}
		tooltip.add(
			Component.translatable("jade.excessive_utilities.quantum_quarry.status.$status").withStyle(color)
		)

		val mined = data.getInt("BlocksBroken")
		tooltip.add(
			Component.translatable(
				"jade.excessive_utilities.quantum_quarry.mined",
				String.format(Locale.ROOT, "%,d", mined)
			).withStyle(ChatFormatting.GRAY)
		)

		if (data.contains("Biome")) {
			val biomeId = ResourceLocation.tryParse(data.getString("Biome"))
			if (biomeId != null) {
				val biomeName = Component.translatable("biome.${biomeId.namespace}.${biomeId.path}")
				tooltip.add(
					Component.translatable("jade.excessive_utilities.quantum_quarry.biome", biomeName)
						.withStyle(ChatFormatting.AQUA)
				)
			}
		}
	}
}