package com.example.enkkaufsliste.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ListMeta(val name: String, val color: Int, val updatedAt: Long)

data class SyncResult(val items: List<ShoppingItem>, val cursor: Long, val meta: ListMeta?)

class ApiException(message: String, val code: Int = 0) : Exception(message)

object Api {
    private const val BASE = "https://einkaufsliste-api.nkruse.workers.dev"

    private suspend fun post(path: String, body: JSONObject): JSONObject =
        withContext(Dispatchers.IO) {
            val conn = URL(BASE + path).openConnection() as HttpURLConnection
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 10_000
                conn.readTimeout = 15_000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() } ?: ""
                if (code !in 200..299) throw ApiException("HTTP $code", code)
                JSONObject(text)
            } finally {
                conn.disconnect()
            }
        }

    suspend fun createList(): String =
        post("/lists", JSONObject()).getString("listId")

    suspend fun createPin(remoteId: String): String =
        post("/lists/$remoteId/pin", JSONObject()).getString("pin")

    suspend fun pair(pin: String): String =
        post("/pair", JSONObject().put("pin", pin)).getString("listId")

    /**
     * Gleicht eine Liste ab. [localListId] ist die lokale Kennung, damit die
     * empfangenen Artikel der richtigen Liste zugeordnet werden.
     * [meta] ist null, wenn Name und Farbe nicht hochgeladen werden müssen.
     */
    suspend fun sync(
        remoteId: String,
        localListId: String,
        items: List<ShoppingItem>,
        since: Long,
        meta: ListMeta?
    ): SyncResult {
        val arr = JSONArray()
        items.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("name", it.name)
                    .put("quantity", it.quantity)
                    .put("checked", it.checked)
                    .put("deleted", it.deleted)
                    .put("updatedAt", it.updatedAt)
            )
        }
        val body = JSONObject().put("items", arr).put("since", since)
        if (meta != null) {
            body.put(
                "meta",
                JSONObject()
                    .put("name", meta.name)
                    .put("color", meta.color)
                    .put("updatedAt", meta.updatedAt)
            )
        }
        val res = post("/lists/$remoteId/sync", body)
        val list = res.getJSONArray("items")
        val out = (0 until list.length()).map { i ->
            val o = list.getJSONObject(i)
            ShoppingItem(
                id = o.getString("id"),
                listId = localListId,
                name = o.getString("name"),
                quantity = o.getString("quantity"),
                checked = o.getBoolean("checked"),
                deleted = o.getBoolean("deleted"),
                updatedAt = o.getLong("updatedAt"),
                dirty = false
            )
        }
        val m = res.optJSONObject("meta")
        val remoteMeta = if (m != null) {
            ListMeta(m.getString("name"), m.getInt("color"), m.getLong("updatedAt"))
        } else null
        return SyncResult(out, res.getLong("cursor"), remoteMeta)
    }
}