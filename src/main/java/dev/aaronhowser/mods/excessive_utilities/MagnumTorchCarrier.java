package dev.aaronhowser.mods.excessive_utilities;

import it.unimi.dsi.fastutil.longs.LongSet;

public interface MagnumTorchCarrier {

	default LongSet eu$getMagnumTorchBlockPositions() {
		throw new IllegalStateException();
	}

}
