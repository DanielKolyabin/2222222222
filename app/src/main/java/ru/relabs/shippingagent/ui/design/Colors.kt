package ru.relabs.shippingagent.ui.design

import android.graphics.Color
import androidx.core.graphics.ColorUtils

object Colors {

    fun white(): Int = Color.WHITE
    fun textPrimary(): Int = normalize(0x424242)
    fun textHint(): Int = normalize(0x616161)
    fun selection(): Int = Color.parseColor("#ffbfecff")

    fun normalize(color: Int): Int = ColorUtils.setAlphaComponent(color, 255)

}