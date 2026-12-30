package com.sabtain.neonshapemerge.engine

import java.util.Calendar
import java.util.TimeZone

class Xoshiro128 {
    val state = uintArrayOf(0x12345678u, 0x9ABCDEF0u, 0xFEDCBA98u, 0x76543210u)

    private fun rotl(x: UInt, k: Int): UInt = (x shl k) or (x shr (32 - k))

    private fun splitMix32(box: UIntArray): UInt {
        box[0] = box[0] + 0x9E3779B9u
        var z = box[0]
        z = (z xor (z shr 16)) * 0x85EBCA6Bu
        z = (z xor (z shr 13)) * 0xC2B2AE35u
        return z xor (z shr 16)
    }

    fun seed(seedValue: UInt) {
        val box = uintArrayOf(seedValue)
        for (i in 0 until 4) {
            state[i] = splitMix32(box)
        }
    }

    fun nextUInt(): UInt {
        val res = rotl(state[0] + state[3], 7) + state[0]
        val t = state[1] shl 9
        state[2] = state[2] xor state[0]
        state[3] = state[3] xor state[1]
        state[1] = state[1] xor state[2]
        state[0] = state[0] xor state[3]
        state[2] = state[2] xor t
        state[3] = rotl(state[3], 11)
        return res
    }

    fun nextInt(lo: Int, hi: Int): Int {
        val span = (hi - lo + 1).toUInt()
        return lo + (nextUInt() % span).toInt()
    }
}

fun utcDateSeed(timeMillis: Long = System.currentTimeMillis()): Int {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = timeMillis
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return y * 10000 + m * 100 + d
}
