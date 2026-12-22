package dev.tomislavmiksik.peak.core.data.importexport

import org.junit.Assert.assertEquals
import org.junit.Test

class CsvReaderTest {

    @Test
    fun `reads plain rows with LF and CRLF line ends`() {
        assertEquals(
            listOf(listOf("a", "b"), listOf("1", "2"), listOf("3", "")),
            CsvReader.read("a,b\r\n1,2\n3,\n"),
        )
    }

    @Test
    fun `quoted fields keep commas, line breaks and doubled quotes`() {
        assertEquals(
            listOf(listOf("28 Mar 2024, 00:00", "say \"hi\"", "two\nlines")),
            CsvReader.read("\"28 Mar 2024, 00:00\",\"say \"\"hi\"\"\",\"two\nlines\""),
        )
    }

    @Test
    fun `ignores a byte order mark and empty lines`() {
        assertEquals(listOf(listOf("date"), listOf("x")), CsvReader.read("\uFEFFdate\n\n\r\nx"))
    }

    @Test
    fun `an empty text has no rows`() {
        assertEquals(emptyList<List<String>>(), CsvReader.read(""))
    }
}
