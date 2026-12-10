package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.block.DrumBlock
import dev.aaronhowser.mods.excessive_utilities.block.EnderQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.FilingCabinetBlock
import dev.aaronhowser.mods.excessive_utilities.block.GeneratorBlock
import dev.aaronhowser.mods.excessive_utilities.block.QuantumQuarryActuatorBlock
import dev.aaronhowser.mods.excessive_utilities.block.QuantumQuarryBlock
import dev.aaronhowser.mods.excessive_utilities.block.ResonatorBlock
import dev.aaronhowser.mods.excessive_utilities.block.base.GpSourceBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.DrumBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.EnderQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.FilingCabinetBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryActuatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.QuantumQuarryBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.ResonatorBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpSourceBlockEntity
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.generator.GeneratorBlockEntity
import snownee.jade.api.IWailaClientRegistration
import snownee.jade.api.IWailaCommonRegistration
import snownee.jade.api.IWailaPlugin
import snownee.jade.api.WailaPlugin

@WailaPlugin
class ModJadePlugin : IWailaPlugin {

	override fun register(registration: IWailaCommonRegistration) {
		registration.registerBlockDataProvider(EnderQuarryProvider, EnderQuarryBlockEntity::class.java)
		registration.registerBlockDataProvider(QuantumQuarryProvider, QuantumQuarryBlockEntity::class.java)
		registration.registerBlockDataProvider(QuantumQuarryProvider, QuantumQuarryActuatorBlockEntity::class.java)
		registration.registerBlockDataProvider(GeneratorProvider, GeneratorBlockEntity::class.java)
		registration.registerBlockDataProvider(ResonatorProvider, ResonatorBlockEntity::class.java)
		registration.registerBlockDataProvider(GpSourceProvider, GpSourceBlockEntity::class.java)
		registration.registerBlockDataProvider(FilingCabinetProvider, FilingCabinetBlockEntity::class.java)
		registration.registerBlockDataProvider(DrumProvider, DrumBlockEntity::class.java)
	}

	override fun registerClient(registration: IWailaClientRegistration) {
		registration.registerBlockComponent(EnderQuarryProvider, EnderQuarryBlock::class.java)
		registration.registerBlockComponent(QuantumQuarryProvider, QuantumQuarryBlock::class.java)
		registration.registerBlockComponent(QuantumQuarryProvider, QuantumQuarryActuatorBlock::class.java)
		registration.registerBlockComponent(GeneratorProvider, GeneratorBlock::class.java)
		registration.registerBlockComponent(ResonatorProvider, ResonatorBlock::class.java)
		registration.registerBlockComponent(GpSourceProvider, GpSourceBlock::class.java)
		registration.registerBlockComponent(FilingCabinetProvider, FilingCabinetBlock::class.java)
		registration.registerBlockComponent(DrumProvider, DrumBlock::class.java)
	}

}