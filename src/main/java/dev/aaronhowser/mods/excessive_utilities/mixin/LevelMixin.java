package dev.aaronhowser.mods.excessive_utilities.mixin;

import dev.aaronhowser.mods.excessive_utilities.ChandelierCarrier;
import dev.aaronhowser.mods.excessive_utilities.MagnumTorchCarrier;
import dev.aaronhowser.mods.excessive_utilities.SoundMufflerCarrier;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Level.class)
public abstract class LevelMixin implements ChandelierCarrier, MagnumTorchCarrier, SoundMufflerCarrier {

	@Unique
	private volatile LongSet eu$chandelierBlockPositions;
	@Unique
	private volatile LongSet eu$magnumTorchBlockPositions;
	@Unique
	private volatile LongSet eu$soundMufflerBlockPositions;

	@Unique
	@Override
	public LongSet eu$getChandelierBlockPositions() {
		LongSet positions = this.eu$chandelierBlockPositions;
		if (positions == null) {
			synchronized (this) {
				positions = this.eu$chandelierBlockPositions;
				if (positions == null) {
					positions = LongSets.synchronize(new LongOpenHashSet());
					this.eu$chandelierBlockPositions = positions;
				}
			}
		}
		return positions;
	}

	@Unique
	@Override
	public LongSet eu$getMagnumTorchBlockPositions() {
		LongSet positions = this.eu$magnumTorchBlockPositions;
		if (positions == null) {
			synchronized (this) {
				positions = this.eu$magnumTorchBlockPositions;
				if (positions == null) {
					positions = LongSets.synchronize(new LongOpenHashSet());
					this.eu$magnumTorchBlockPositions = positions;
				}
			}
		}
		return positions;
	}

	@Unique
	@Override
	public LongSet eu$getSoundMufflerBlockPositions() {
		LongSet positions = this.eu$soundMufflerBlockPositions;
		if (positions == null) {
			synchronized (this) {
				positions = this.eu$soundMufflerBlockPositions;
				if (positions == null) {
					positions = LongSets.synchronize(new LongOpenHashSet());
					this.eu$soundMufflerBlockPositions = positions;
				}
			}
		}
		return positions;
	}

}
