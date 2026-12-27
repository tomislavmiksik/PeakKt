package dev.tomislavmiksik.peak.core.domain.model

/** A library in this build of Peak (TOM-139). [id] is its Maven coordinates, such as "com.squareup.okio:okio". */
data class OpenSourceLibrary(
    val id: String,
    val name: String,
    val version: String,
    val licenses: List<LibraryLicense>,
)

/** A licence with its whole text, one paragraph per item. [url] is its official page. */
data class LibraryLicense(val name: String, val url: String?, val paragraphs: List<String>)
