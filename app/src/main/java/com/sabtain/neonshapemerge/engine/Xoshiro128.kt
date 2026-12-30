package com.sabtain.neonshapemerge.engine

import java.util.Calendar
import java.util.TimeZone

class Xoshiro128 {
    val state = uintArrayOf(0x12345678u, 0x9ABCDEF0u, 0xFEDCBA98u, 0x76543210u)

    private fun rotl(x: UInt, k: Int): UInt = (x shl k) or (x shr (32 - k))

    private fun splitMix32(box: UIntArray): UInt {
        box[0] = box[0] + 0x9E3779B9u
