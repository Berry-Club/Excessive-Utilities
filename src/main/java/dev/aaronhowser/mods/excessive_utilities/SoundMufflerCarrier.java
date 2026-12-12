package dev.aaronhowser.mods.excessive_utilities;

import it.unimi.dsi.fastutil.longs.LongSet;

public interface SoundMufflerCarrier {

	default LongSet eu$getSoundMufflerBlockPositions() {
		throw new IllegalStateException();
	}

}
