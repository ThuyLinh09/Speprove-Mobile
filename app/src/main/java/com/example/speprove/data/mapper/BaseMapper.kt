package com.example.speprove.data.mapper


interface BaseMapper<T,R> {
    fun toDomain(response: T):R

    fun mapList(entities: List<T>): List<R>{
        return entities.map { toDomain(it) }
    }
}