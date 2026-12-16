package com.example.util

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

object Code39Barcode {
    private val MAP = mapOf(
        '0' to "nnnwwnwnn", '1' to "wnnwnnnnw", '2' to "nnwwnnnnw", '3' to "wnwwnnnnn",
        '4' to "nnnwwnnnw", '5' to "wnnwwnnnn", '6' to "nnwwwnnnn", '7' to "nnnwnnwnw",
        '8' to "wnnwnnwnn", '9' to "nnwwnnwnn", 'A' to "wnnnnwnnw", 'B' to "nnwnnwnnw",
        'C' to "wnwnnwnnn", 'D' to "nnnnwwnnw", 'E' to "wnnnwwnnn", 'F' to "nnwnwwnnn",
        'G' to "nnnnnwwnw", 'H' to "wnnnnwwnn", 'I' to "nnwnnwwnn", 'J' to "nnnnwwwnn",
        'K' to "wnnnnnnww", 'L' to "nnwnnnnww", 'M' to "wnwnnnnwn", 'N' to "nnnnwnnww",
        'O' to "wnnnwnnwn", 'P' to "nnwnwnnwn", 'Q' to "nnnnnnwww", 'R' to "wnnnnnwwn",
        'S' to "nnwnnnwwn", 'T' to "nnnnwnwwn", 'U' to "wwnnnnnnw", 'V' to "nwwnnnnnw",
        'W' to "wwwnnnnnn", 'X' to "nwnnwnnnw", 'Y' to "wwnnwnnnn", 'Z' to "nwwnwnnnn",
        '-' to "nwnnnnwnw", '.' to "wwnnnnwnn", ' ' to "nwwnnnwnn", '*' to "nwnnwnwnn"
    )

    fun sanitize(raw: String): String {
        val clean = raw.uppercase().filter { it in MAP && it != '*' }
        return clean.ifEmpty { "890100101" }
    }

    fun computeBars(raw: String): Pair<Int, List<Pair<Int, Int>>> {
        val encoded = "*${sanitize(raw)}*"
        var x = 4
        val bars = mutableListOf<Pair<Int, Int>>()
        for (ch in encoded) {
            val pattern = MAP[ch] ?: MAP.getValue('0')
            for (j in 0 until 9) {
                val w = if (pattern[j] == 'w') 3 else 1
                if (j % 2 == 0) {
                    bars.add(x to w)
                }
                x += w
            }
            x += 1
        }
        return (x + 4) to bars
    }

    fun generateSvg(raw: String, height: Int = 34): String {
        val (totalW, bars) = computeBars(raw)
        val rects = bars.joinToString("") { (x, w) ->
            "<rect x=\"$x\" y=\"0\" width=\"$w\" height=\"$height\" fill=\"#000\"/>"
        }
        return "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 $totalW $height\" width=\"100%\" height=\"$height\" preserveAspectRatio=\"none\">$rects</svg>"
    }
}

@Composable
fun Code39BarcodeView(
    code: String,
    modifier: Modifier = Modifier
) {
    val (totalW, bars) = Code39Barcode.computeBars(code)
    Canvas(modifier = modifier) {
        drawRect(color = Color.White, size = size)
        val unitW = size.width / totalW.toFloat().coerceAtLeast(1f)
        for ((x, w) in bars) {
            drawRect(
                color = Color.Black,
                topLeft = Offset(x * unitW, 0f),
                size = Size(w * unitW, size.height)
            )
        }
    }
}
