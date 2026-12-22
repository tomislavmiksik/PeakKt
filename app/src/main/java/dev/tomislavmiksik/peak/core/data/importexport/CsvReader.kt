package dev.tomislavmiksik.peak.core.data.importexport

/**
 * A small CSV reader (TOM-150): comma-separated, fields in double quotes may hold commas, line
 * breaks and doubled quotes. Ignores a byte order mark and reads LF and CRLF line ends.
 */
object CsvReader {

    private const val BOM = '\uFEFF'

    /** Every row of [text] as its fields; empty lines are left out. */
    fun read(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = if (text.startsWith(BOM)) 1 else 0

        fun endRow() {
            row += field.toString()
            field.clear()
            if (row.size > 1 || row.single().isNotEmpty()) rows += row.toList()
            row.clear()
        }

        while (i < text.length) {
            val c = text[i]
            when {
                inQuotes && c == '"' && text.getOrNull(i + 1) == '"' -> {
                    field.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                inQuotes -> field.append(c)
                c == ',' -> {
                    row += field.toString()
                    field.clear()
                }
                c == '\r' && text.getOrNull(i + 1) == '\n' -> Unit
                c == '\n' || c == '\r' -> endRow()
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) endRow()
        return rows
    }
}
