package dev.xinto.imetheme.ime

import android.os.Bundle
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.lang.reflect.Modifier

private val colorFields = ColorScheme::class.java.declaredFields
    .filter { field ->
        field.type == Long::class.javaPrimitiveType &&
            Modifier.isFinal(field.modifiers) &&
            !Modifier.isStatic(field.modifiers)
    }
    .onEach { it.isAccessible = true }

class ColorSnapshot(val argb: IntArray) {
    fun toImeBundle(): Bundle = Bundle(colorFields.size).apply {
        for (i in colorFields.indices) {
            putInt(colorFields[i].name, argb[i])
        }
    }

    override fun equals(other: Any?) = other is ColorSnapshot && argb.contentEquals(other.argb)
    override fun hashCode() = argb.contentHashCode()
}

fun ColorScheme.toColorSnapshot(): ColorSnapshot = ColorSnapshot(
    IntArray(colorFields.size) { i ->
        Color(colorFields[i].getLong(this).toULong()).toArgb()
    },
)
