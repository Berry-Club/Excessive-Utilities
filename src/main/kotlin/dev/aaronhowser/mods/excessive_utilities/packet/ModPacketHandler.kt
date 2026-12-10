package dev.aaronhowser.mods.excessive_utilities.packet

import dev.aaronhowser.mods.aaron.packet.AaronPacketRegistrar
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.ConfigureEnderFrequencyPacket
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.TransferEnchanterRecipePacket
import dev.aaronhowser.mods.excessive_utilities.packet.client_to_server.UpdateControlsPacket
import dev.aaronhowser.mods.excessive_utilities.packet.server_to_client.TransferNodeParticlesPacket
import dev.aaronhowser.mods.excessive_utilities.packet.server_to_client.UpdateGridPowerPacket
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent

object ModPacketHandler : AaronPacketRegistrar {

	fun registerPayloads(event: RegisterPayloadHandlersEvent) {
		val registrar = event.registrar("1")

		toClient(
			registrar,
			TransferNodeParticlesPacket.TYPE,
			TransferNodeParticlesPacket.STREAM_CODEC
		)
		toClient(
			registrar,
			UpdateGridPowerPacket.TYPE,
			UpdateGridPowerPacket.STREAM_CODEC
		)

		toServer(
			registrar,
			UpdateControlsPacket.TYPE,
			UpdateControlsPacket.STREAM_CODEC
		)
		toServer(
			registrar,
			TransferEnchanterRecipePacket.TYPE,
			TransferEnchanterRecipePacket.STREAM_CODEC
		)
		toServer(
			registrar,
			ConfigureEnderFrequencyPacket.TYPE,
			ConfigureEnderFrequencyPacket.STREAM_CODEC
		)

	}

}