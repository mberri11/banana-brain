package com.simobr.bananabrain.core.domain.rng

// Pinned algorithms, copied from docs/LOGIC.md ("Daily seed + board generation") and tools/ref/rng.py.
// Never replace with a platform RNG: its output is not pinned across Android versions.

/** FNV-1a 64-bit over the UTF-8 bytes of [s]. */
fun fnv1a64(s: String): Long {
    var h = -0x340d631b7bdddcdbL // 0xcbf29ce484222325
    for (b in s.encodeToByteArray()) {
        h = h xor (b.toLong() and 0xff)
        h *= 0x100000001b3L
    }
    return h
}

/** SplitMix64 with the pinned constants. Same seed → same sequence on every device. */
class SplitMix64(var s: Long) {
    fun next(): Long {
        s += -0x61c8864680b583ebL
        var z = s
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2fb644ecceee15L
        return z xor (z ushr 31)
    }

    fun nextInt(bound: Int): Int = ((next() ushr 1) % bound).toInt()
}
