package de.poligent.legislation.document

import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import java.io.File
import java.sql.DriverManager

/**
 * Writes how the chunker cuts every Key document in the dev database, so a person can read what
 * gets embedded. Run it with `./gradlew :api:chunkReport`, see eval/README.md.
 */
@Tag("report")
class ChunkReport {
    private val reports = File(System.getProperty("report.dir"))

    @Test
    fun `writes the chunks of every Key document`() {
        val documents = keyDocuments()
        check(documents.isNotEmpty()) { "No Key document text in the database. Run the backfill." }
        reports.mkdirs()

        val rows = documents.map { document ->
            val chunks = chunkText(document.text)
            File(reports, "${document.fileName}.md").writeText(documentReport(document, chunks))
            row(document, chunks)
        }

        File(reports, "index.md").writeText(
            buildString {
                appendLine("# Chunks")
                appendLine()
                appendLine("| Printed paper | Type | Words | Chunks | Median words | Most words |")
                appendLine("|---|---|---|---|---|---|")
                rows.forEach { appendLine(it) }
            },
        )
        println("Chunk report: ${File(reports, "index.md").absolutePath}")
    }

    private fun documentReport(document: Document, chunks: List<Chunk>) = buildString {
        appendLine("# ${document.number}: ${chunks.size} chunks")
        chunks.forEachIndexed { index, chunk ->
            appendLine()
            appendLine("## ${index + 1}. ${chunk.headingPath.ifEmpty { "(no heading)" }}")
            appendLine()
            appendLine("${words(chunk.text)} words")
            appendLine()
            appendLine("```text")
            appendLine(chunk.text)
            appendLine("```")
        }
    }

    private fun row(document: Document, chunks: List<Chunk>): String {
        val sizes = chunks.map { words(it.text) }.sorted()
        val link = "[${document.number}](${document.fileName}.md)"
        return "| $link | ${document.type} | ${words(document.text)} | ${chunks.size} | " +
            "${sizes.getOrElse(sizes.size / 2) { 0 }} | ${sizes.lastOrNull() ?: 0} |"
    }

    private fun keyDocuments(): List<Document> = DriverManager
        .getConnection(
            System.getProperty("report.db.url"),
            System.getProperty("report.db.user"),
            System.getProperty("report.db.password"),
        ).use { connection ->
            val result = connection.createStatement().executeQuery(
                """
                select document_number, document_type, full_text from printed_papers
                where full_text is not null order by document_number
                """,
            )
            buildList {
                while (result.next()) {
                    add(Document(result.getString(1), result.getString(2), result.getString(3)))
                }
            }
        }
}

private class Document(val number: String, val type: String, val text: String) {
    val fileName = number.replace("/", "-")
}

private fun words(text: String) = text.split(Regex("""\s+""")).count { it.isNotEmpty() }
