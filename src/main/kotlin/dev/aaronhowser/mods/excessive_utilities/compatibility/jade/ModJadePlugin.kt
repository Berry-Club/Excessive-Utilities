package dev.aaronhowser.mods.excessive_utilities.compatibility.jade

import dev.aaronhowser.mods.excessive_utilities.block.*
import dev.aaronhowser.mods.excessive_utilities.block.base.GpDrainBlock
import dev.aaronhowser.mods.excessive_utilities.block.base.GpSourceBlock
import dev.aaronhowser.mods.excessive_utilities.block_entity.*
import dev.aaronhowser.mods.excessive_utilities.block_entity.base.GpDrainBlockEntity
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
		registration.registerBlockDataProvider(GpDrainProvider, GpDrainBlockEntity::class.java)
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
		registration.registerBlockComponent(GpDrainProvider, GpDrainBlock::class.java)
		registration.registerBlockComponent(GpDrainProvider, MechanicalInteractorBlock::class.java)
		registration.registerBlockComponent(GpDrainProvider, WirelessFeTransmitterBlock::class.java)
		registration.registerBlockComponent(FilingCabinetProvider, FilingCabinetBlock::class.java)
		registration.registerBlockComponent(DrumProvider, DrumBlock::class.java)
	}

}