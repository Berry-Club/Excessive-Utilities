package dev.aaronhowser.mods.excessive_utilities.packet.client_to_server

import dev.aaronhowser.mods.aaron.packet.AaronPacket
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterMenu
import dev.aaronhowser.mods.excessive_utilities.menu.enchanter.EnchanterRecipeTransfer
import dev.aaronhowser.mods.excessive_utilities.recipe.machine.EnchanterRecipe
import io.netty.buffer.ByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.network.handling.IPayloadContext

class TransferEnchanterRecipePacket(
	val containerId: Int,
	val recipeId: ResourceLocation,
	val fillMaximum: Boolean
) : AaronPacket() {

	override fun handleOnServer(context: IPayloadContext) {
		val player = context.player() as? ServerPlayer ?: return
		val menu = player.containerMenu as? EnchanterMenu ?: return
		if (menu.containerId != containerId || !menu.stillValid(player)) return

		val recipe = player.level().recipeManager.byKey(recipeId).orElse(null)?.value as? EnchanterRecipe ?: return
		val transfer = EnchanterRecipeTransfer.plan(menu, player.inventory, recipe, fillMaximum) ?: return
		transfer.apply(menu, player.inventory)
		menu.broadcastChanges()
	}

	override fun type(): CustomPacketPayload.Type<out CustomPacketPayload?> = TYPE

	companion object {
		val TYPE: CustomPacketPayload.Type<TransferEnchanterRecipePacket> =
			makeType(ExcessiveUtilities.MOD_ID, "transfer_enchanter_recipe")

		val STREAM_CODEC: StreamCodec<ByteBuf, TransferEnchanterRecipePacket> =
			StreamCodec.composite(
				ByteBufCodecs.VAR_INT, TransferEnchanterRecipePacket::containerId,
				ResourceLocation.STREAM_CODEC, TransferEnchanterRecipePacket::recipeId,
				ByteBufCodecs.BOOL, TransferEnchanterRecipePacket::fillMaximum,
				::TransferEnchanterRecipePacket
			)
	}
}