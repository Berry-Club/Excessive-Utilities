package dev.aaronhowser.mods.excessive_utilities;

import it.unimi.dsi.fastutil.longs.LongSet;

public interface ChandelierCarrier {

	default LongSet eu$getChandelierBlockPositions() {
		throw new IllegalStateException();
	}

}
