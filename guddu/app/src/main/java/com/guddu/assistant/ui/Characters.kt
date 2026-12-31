package com.guddu.assistant.ui

import androidx.annotation.DrawableRes
import com.guddu.assistant.R

/** A selectable persona: avatar + a distinct voice pitch (female voices sit higher). */
data class Character(
    val id: String,
    val name: String,
    @DrawableRes val avatar: Int,
    val female: Boolean,
    val pitch: Float
)

object Characters {
    val all: List<Character> = listOf(
        Character("guddu", "GUDDU", R.drawable.ic_launcher, false, 1.0f),
        Character("ali", "Ali", R.drawable.ali, false, 0.90f),
        Character("hussain", "Hussain", R.drawable.hussain, false, 0.84f),
        Character("mahbub", "Mahbub", R.drawable.mahbub, false, 0.96f),
        Character("bilal", "Bilal", R.drawable.bilal, false, 0.88f),
        Character("hamza", "Hamza", R.drawable.hamza, false, 0.80f),
        Character("yusuf", "Yusuf", R.drawable.yusuf, false, 0.92f),
        Character("omar", "Omar", R.drawable.omar, false, 0.86f),
        Character("ayesha", "Ayesha", R.drawable.ayesha, true, 1.30f),
        Character("fatima", "Fatima", R.drawable.fatima, true, 1.24f),
        Character("zahra", "Zahra", R.drawable.zahra, true, 1.36f),
        Character("sayeda", "Sayeda", R.drawable.sayeda, true, 1.20f),
        Character("huur", "Huur", R.drawable.huur, true, 1.42f),
        Character("maryam", "Maryam", R.drawable.maryam, true, 1.28f)
    )

    fun byId(id: String): Character = all.firstOrNull { it.id == id } ?: all[0]
}
