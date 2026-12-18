package com.example.speprove.data.remote.query

enum class SortOrder(val value: String) { ASC("asc"), DESC("desc") }

data class ListQuery(
    val page: Int = 1,
    val limit: Int = 10,
    val search: String = "",
    val sortBy: String? = "createdAt",
    val sortOrder: SortOrder = SortOrder.DESC
) {
    init {
        require(page >= 1)
        require(limit > 0)
        require(sortBy == null || sortBy.isNotBlank())
    }

    fun toQueryMap(): Map<String, String> = buildMap {
        put("page", page.toString())
        put("limit", limit.toString())
        if (sortBy != null) {
            put("sortBy", sortBy)
            put("sortOrder", sortOrder.value)
        }
        search.trim().takeIf { it.isNotEmpty() }?.let { put("search", it) }
    }
}
