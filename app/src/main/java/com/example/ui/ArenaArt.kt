package com.example.ui

import androidx.annotation.DrawableRes
import com.example.R

@DrawableRes
fun arenaDrawableRes(mapId: String): Int = when (mapId) {
    "desert_battlefield" -> R.drawable.img_arena_desert
    "abandoned_base" -> R.drawable.img_arena_base
    "dense_forest" -> R.drawable.img_arena_forest
    "industrial_city" -> R.drawable.img_arena_industrial
    "snow_zone" -> R.drawable.img_arena_snow
    "underground_bunker" -> R.drawable.img_arena_bunker
    "ancient_dungeon" -> R.drawable.img_arena_bunker
    "ruined_castle" -> R.drawable.img_arena_base
    "underground_lab" -> R.drawable.img_arena_industrial
    "volcanic_arena" -> R.drawable.img_arena_desert
    else -> R.drawable.img_arena_desert
}
