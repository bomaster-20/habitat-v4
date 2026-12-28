package com.habitat.companion.v4.core.domain.meta

/** Single source of truth for DB schema version so UI copy never hardcodes stale "Room v5". */
object AppDbMeta {
    const val DB_NAME = "habitat.db"
    const val SCHEMA_VERSION = 6
    const val SCHEMA_LABEL = "Room v$SCHEMA_VERSION"
}
