package com.example.enkkaufsliste.data

import android.content.Context
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import com.example.enkkaufsliste.R

class SyncRepository(context: Context) {
    private val dao = AppDatabase.get(context).itemDao()
    private val settings = Settings(context)
    private val appContext = context.applicationContext
    private val mutex = Mutex()

    var currentListId: String?
        get() = settings.currentListId
        set(value) {
            settings.currentListId = value
        }

    var alexaListId: String?
        get() = settings.alexaListId
        set(value) {
            settings.alexaListId = value
        }

    /** Beim Start: alte Liste aus Version 1.1 übernehmen, mindestens eine Liste sicherstellen. */
    suspend fun init() {
        if (!settings.legacyImported) {
            settings.legacyImported = true
            val old = settings.legacyListId
            if (old != null && dao.getListByRemoteId(old) == null) {
                dao.upsertList(
                    ShoppingList(
                        remoteId = old,
                        name = appContext.getString(R.string.legacy_list_name),
                        color = 0,
                        updatedAt = 0L,
                        metaDirty = false
                    )
                )
            }
        }
        ensureList()
    }

    /** Stellt sicher, dass es eine Liste gibt und eine davon ausgewählt ist. */
    suspend fun ensureList() {
        if (dao.getLists().isEmpty()) {
            dao.upsertList(ShoppingList(name = appContext.getString(R.string.default_list_name)))
        }
        val lists = dao.getLists()
        val cur = settings.currentListId
        if (cur == null || lists.none { it.id == cur }) {
            settings.currentListId = lists.first().id
        }
    }

    /** Gibt true zurück, wenn der Abgleich geklappt hat (oder nichts abzugleichen war). */
    suspend fun syncList(listId: String): Boolean = mutex.withLock {
        try {
            doSync(listId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
    }

    suspend fun syncAll(): Boolean {
        var ok = true
        for (l in dao.getLists()) {
            if (l.remoteId != null && !syncList(l.id)) ok = false
        }
        return ok
    }

    private suspend fun doSync(listId: String): Boolean {
        val list = dao.getList(listId) ?: return true
        val remoteId = list.remoteId ?: return true
        val dirty = dao.getDirty(list.id)
        val meta = if (list.metaDirty) ListMeta(list.name, list.color, list.updatedAt) else null

        val result = Api.sync(remoteId, list.id, dirty, list.cursor, meta)

        dirty.forEach { dao.markClean(it.id, it.updatedAt) }
        result.items.forEach { remote ->
            val local = dao.getById(remote.id)
            if (local == null || remote.updatedAt > local.updatedAt) {
                dao.upsert(remote)
            }
        }

        var updated = dao.getList(list.id) ?: return true
        val rm = result.meta
        if (rm != null && rm.updatedAt > updated.updatedAt) {
            updated = updated.copy(
                name = rm.name,
                color = rm.color,
                updatedAt = rm.updatedAt,
                metaDirty = false
            )
        } else if (meta != null && updated.updatedAt == meta.updatedAt) {
            updated = updated.copy(metaDirty = false)
        }
        dao.upsertList(updated.copy(cursor = result.cursor))
        return true
    }

    /** Neue Liste, zunächst nur auf diesem Gerät. */
    suspend fun createLocalList(name: String, color: Int): String {
        val l = ShoppingList(name = name.trim(), color = color)
        dao.upsertList(l)
        return l.id
    }

    suspend fun updateMeta(listId: String, name: String, color: Int) {
        val l = dao.getList(listId) ?: return
        dao.upsertList(
            l.copy(
                name = name.trim(),
                color = color,
                updatedAt = System.currentTimeMillis(),
                metaDirty = true
            )
        )
        syncList(listId)
    }

    /** Verbindet eine lokale Liste mit dem Server (falls nötig) und erzeugt einen PIN. */
    suspend fun createPin(listId: String): String {
        val list = dao.getList(listId) ?: throw ApiException("Liste nicht gefunden")
        var remote = list.remoteId
        if (remote == null) {
            remote = Api.createList()
            dao.upsertList(list.copy(remoteId = remote, metaDirty = true, cursor = 0L))
            dao.markAllDirty(listId)
            syncList(listId)
        }
        return Api.createPin(remote)
    }

    /** Tritt einer Liste per PIN bei und gibt die lokale Kennung der Liste zurück. */
    suspend fun joinWithPin(pin: String): String {
        val remote = Api.pair(pin)
        val existing = dao.getListByRemoteId(remote)
        val id = existing?.id ?: run {
            val l = ShoppingList(
                remoteId = remote,
                name = appContext.getString(R.string.joined_list_name),
                color = 0,
                updatedAt = 0L,
                metaDirty = false
            )
            dao.upsertList(l)
            l.id
        }
        syncList(id)
        return id
    }

    /** Liste auf diesem Gerät verlassen bzw. löschen. */
    suspend fun leaveList(listId: String) {
        mutex.withLock {
            dao.deleteItemsOf(listId)
            dao.deleteList(listId)
        }
        ensureList()
    }
}