package com.example.speprove.data.mapper.pagination

import com.example.speprove.data.mapper.BaseMapper
import com.example.speprove.data.remote.dto.PaginationMeta
import com.example.speprove.domain.models.pagination.Pagination

object PaginationMapper : BaseMapper<PaginationMeta, Pagination> {
    override fun toDomain(response: PaginationMeta): Pagination {
        return Pagination(
            page = response.page,
            limit = response.limit,
            total = response.total,
            totalPages = response.totalPages,
            hasNext = response.hasNext,
            hasPrev = response.hasPrev
        )
    }
}
