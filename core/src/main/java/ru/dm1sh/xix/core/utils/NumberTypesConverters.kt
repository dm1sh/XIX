/*
 * xvii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package ru.dm1sh.xix.core.utils


private const val CONVERSION_RADIX = 36

fun Int.toByteArray(): ByteArray = toString(CONVERSION_RADIX).toByteArray()

fun ByteArray.toInt(): Int = String(this).toIntOrNull(CONVERSION_RADIX) ?: 0

/** Uses the same radix representation as historic Int IDs, preserving encrypted keys. */
fun Long.toByteArray(): ByteArray = toString(CONVERSION_RADIX).toByteArray()

fun ByteArray.toLong(): Long = String(this).toLongOrNull(CONVERSION_RADIX) ?: 0L
