package com.handscript.app.presentation.studio

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

@Serializable
internal data class AccountItem(val id: String, val kind: String, val title: String, val revision: Int,
                                val cursor: Long, val deleted: Boolean)

@Serializable
internal data class AccountIndex(val schema: Int, val owner: String, val cursor: Long, val intro: Int,
                                val active: String?, val items: List<AccountItem>) {
    companion object {
        private val codec = Json { ignoreUnknownKeys = true }
        fun decode(raw: JsonObject, expected: String): AccountIndex {
            val value = codec.decodeFromJsonElement<AccountIndex>(raw)
            require(value.schema == 1 && value.cursor >= 0 && value.intro >= 0)
            require(UUID.fromString(value.owner).toString() == expected && value.owner == expected)
            val ids = mutableSetOf<String>()
            for (item in value.items) {
                require(UUID.fromString(item.id).toString() == item.id && ids.add(item.id))
                require(item.kind in setOf("profile", "sample", "document") && item.revision > 0)
                require(item.cursor in 1..value.cursor && item.title.length <= 240)
                require(if (item.deleted) item.title.isEmpty() else item.title.isNotBlank())
            }
            require(value.active == null || value.items.any { it.id == value.active && it.kind == "profile" && !it.deleted })
            return value
        }
    }
}
