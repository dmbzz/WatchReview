package com.watchreview.app.ui

import android.content.Context

object Prefs {
    private const val NAME = "watch_review_prefs"
    private const val KEY_FONT_LEVEL = "font_level" // 0 = 小, 1 = 中, 2 = 大

    fun getFontLevel(context: Context): Int {
        return context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .getInt(KEY_FONT_LEVEL, 1)
            .coerceIn(0, 2)
    }

    fun cycleFontLevel(context: Context): Int {
        val next = (getFontLevel(context) + 1) % 3
        context.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_FONT_LEVEL, next)
            .apply()
        return next
    }

    fun fontLevelLabel(level: Int): String = when (level) {
        0 -> "字小"
        2 -> "字大"
        else -> "字中"
    }

    fun bodySp(level: Int): Float = when (level) {
        0 -> 13.0f
        2 -> 16.5f
        else -> 14.5f
    }

    fun answerHeroSp(level: Int): Float = when (level) {
        0 -> 15.5f
        2 -> 19.5f
        else -> 17.5f
    }

    fun stepsSp(level: Int): Float = when (level) {
        0 -> 12.5f
        2 -> 15.5f
        else -> 13.8f
    }
}
