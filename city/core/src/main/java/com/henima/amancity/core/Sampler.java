package com.henima.amancity.core;

/** Natural terrain height before any city is built; must be deterministic and cheap enough to call
 *  a few dozen times per city (the game adapter uses the chunk generator's noise). */
public interface Sampler {
    int height(int x, int z);
    int seaLevel();
    /** a quick estimate without the small bumps, for plans that look at thousands of places */
    default int rough(int x, int z) { return height(x, z); }
}
