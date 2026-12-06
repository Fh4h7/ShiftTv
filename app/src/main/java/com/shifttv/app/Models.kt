package com.shifttv.app

enum class SourceType { M3U, XTREAM }

enum class Screen { SOURCES, CHANNELS, PLAYER }

data class Source(
    val id: String,
    val name: String,
    val type: SourceType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val ext: String = "ts",
)

data class Channel(
    val id: String,
    val name: String,
    val url: String,
    val logo: String?,
    val group: String,
)
