package com.goldenshine.admin

/**
 * Piasters to a display string. This is formatting, not calculation: no rounding, no division that
 * changes the value, no totals. The server sends every figure already rounded; the app only renders it.
 */
fun formatPiasters(piasters: Long): String {
    val negative = piasters < 0
    val absolute = if (negative) -piasters else piasters
    val whole = absolute / 100
    val fraction = (absolute % 100).toString().padStart(2, '0')
    val grouped = whole.toString().reversed().chunked(3).joinToString(",").reversed()
    return (if (negative) "-" else "") + grouped + "." + fraction
}
