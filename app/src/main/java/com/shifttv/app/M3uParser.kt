package com.shifttv.app

object M3uParser {
    private val attr = Regex("""([\w-]+)="([^"]*)"""")

    fun parse(text: String): List<Channel> {
        val out = ArrayList<Channel>()
        var name = ""
        var logo: String? = null
        var group = ""
        var pending = false
        var index = 0

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.startsWith("#EXTINF", ignoreCase = true)) {
                pending = true
                val attrs = HashMap<String, String>()
                for (m in attr.findAll(line)) {
                    attrs[m.groupValues[1].lowercase()] = m.groupValues[2]
                }
                logo = attrs["tvg-logo"]?.takeIf { it.isNotBlank() }
                group = attrs["group-title"].orEmpty()
                val afterComma = if (line.contains(',')) line.substringAfterLast(',').trim() else ""
                name = afterComma.ifEmpty { attrs["tvg-name"].orEmpty() }
            } else if (line.startsWith("#EXTGRP:", ignoreCase = true)) {
                if (group.isEmpty()) group = line.substringAfter(':').trim()
            } else if (line.isEmpty() || line.startsWith("#")) {
                continue
            } else if (pending) {
                out.add(
                    Channel(
                        id = "m$index",
                        name = name.ifEmpty { line },
                        url = line,
                        logo = logo,
                        group = group.ifEmpty { "Other" },
                    ),
                )
                index++
                pending = false
                name = ""
                logo = null
                group = ""
            }
        }
        return out
    }
}
