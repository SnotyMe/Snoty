package me.snoty.extension.state

import org.bson.Document

sealed class DiffResult {
    data object Unchanged : DiffResult()
    data class Created(val checksum: Long, val fields: Document) : DiffResult()
    data class Updated(val checksum: Long, val change: Diff) : DiffResult()
    data class Deleted(val checksum: Long, val previous: Document) : DiffResult()
}
