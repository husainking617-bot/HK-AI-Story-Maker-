package com.hk.storymaker

/** Keeps scene captions readable and prevents words from being split across lines. */
internal object SceneCaptionFormatter {
    fun format(caption: String, maxCharsPerLine: Int = 28, maxLines: Int = 4): String {
        require(maxCharsPerLine > 0) { "maxCharsPerLine must be positive" }
        require(maxLines > 0) { "maxLines must be positive" }

        val words = caption.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (words.isEmpty()) return ""

        val lines = mutableListOf<String>()
        var current = StringBuilder()
        var truncated = false

        for (word in words) {
            var remaining = word
            while (remaining.isNotEmpty()) {
                val available = maxCharsPerLine - current.length -
                    if (current.isNotEmpty()) 1 else 0
                if (available <= 0) {
                    lines.add(current.toString())
                    current = StringBuilder()
                    if (lines.size >= maxLines) {
                        truncated = true
                        break
                    }
                    continue
                }

                if (remaining.length <= available) {
                    if (current.isNotEmpty()) current.append(' ')
                    current.append(remaining)
                    remaining = ""
                } else if (current.isEmpty()) {
                    current.append(remaining.take(maxCharsPerLine))
                    remaining = remaining.drop(maxCharsPerLine)
                    if (remaining.isNotEmpty()) {
                        lines.add(current.toString())
                        current = StringBuilder()
                        if (lines.size >= maxLines) {
                            truncated = true
                            break
                        }
                    }
                } else {
                    lines.add(current.toString())
                    current = StringBuilder()
                    if (lines.size >= maxLines) {
                        truncated = true
                        break
                    }
                }
            }
            if (truncated) break
        }

        if (!truncated && current.isNotEmpty()) lines.add(current.toString())
        if (lines.size > maxLines) {
            while (lines.size > maxLines) lines.removeAt(lines.lastIndex)
            truncated = true
        }
        if (truncated && lines.isNotEmpty()) {
            val last = lines.last()
            lines[lines.lastIndex] = if (last.length >= maxCharsPerLine) {
                last.take(maxCharsPerLine - 1).trimEnd() + "…"
            } else {
                last.trimEnd() + "…"
            }
        }
        return lines.joinToString("\n")
    }
}
