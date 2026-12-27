package dev.tomislavmiksik.peak.core.data.licenses

import dev.tomislavmiksik.peak.core.domain.model.LibraryLicense
import dev.tomislavmiksik.peak.core.domain.model.OpenSourceLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

/** Reading the list the AboutLibraries plugin writes (TOM-139). */
class ParseLibrariesTest {

    @Test
    fun `libraries come by name, whatever its case, with the text of their license`() {
        val libraries = parseLibraries(
            """
            {"libraries":[
              {"uniqueId":"com.squareup.retrofit2:retrofit","artifactVersion":"2.11.0","name":"Retrofit","licenses":["Apache-2.0"]},
              {"uniqueId":"com.squareup.okio:okio","artifactVersion":"3.9.0","name":"okio","licenses":["Apache-2.0"],"extra":1}
            ],"licenses":{"Apache-2.0":{"name":"Apache License 2.0","url":"https://a.org","hash":"Apache-2.0","content":"One\n\nTwo"}}}
            """.trimIndent(),
        )

        val apache = LibraryLicense("Apache License 2.0", "https://a.org", listOf("One", "Two"))
        assertEquals(
            listOf(
                OpenSourceLibrary("com.squareup.okio:okio", "okio", "3.9.0", listOf(apache)),
                OpenSourceLibrary("com.squareup.retrofit2:retrofit", "Retrofit", "2.11.0", listOf(apache)),
            ),
            libraries,
        )
    }

    @Test
    fun `a damaged list is an error, not an empty list`() {
        assertThrows(IOException::class.java) { parseLibraries("""{"libraries":[""") }
        assertThrows(IOException::class.java) { parseLibraries("{}") }
    }
}
