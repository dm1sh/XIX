/*
 * xviii - messenger for vk
 * Copyright (C) 2021  TwoEightNine
 * Copyright (C) 2026  RedFox3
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

package ru.dm1sh.xix.views

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import ru.dm1sh.xix.databinding.DialogFingerprintBinding
import ru.dm1sh.xix.extensions.load
import ru.dm1sh.xix.utils.stylize

class FingerPrintAlertDialog(context: Context,
                             fingerprint: String) : AlertDialog(context) {

    init {
        DialogFingerprintBinding.inflate(LayoutInflater.from(context)).apply {
            setView(root)
            tvPrint.text = getUiFriendlyHash(fingerprint)
            ivGravatar.load("https://www.gravatar.com/avatar/$fingerprint?s=256&d=identicon&r=PG")
            root.setOnClickListener { dismiss() }
        }
    }

    override fun show() {
        super.show()
        stylize()
    }

    private fun getUiFriendlyHash(hash: String) = hash
            .mapIndexed { index, c -> if (index % 2 == 0) c.toString() else "$c " } // spaces
            .mapIndexed { index, s -> if (index % 16 == 15) "$s\n" else s } // new lines
            .joinToString(separator = "")
}