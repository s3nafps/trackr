package com.trackr.app.data.repository

import com.trackr.app.data.airing.AiringRefreshScheduler
import com.trackr.app.data.history.WatchHistoryRepository
import com.trackr.app.data.local.ListEntryDao
import com.trackr.app.data.mapper.ListEntryMapper.toDomain
import com.trackr.app.data.mapper.ListEntryMapper.toEntity
import com.trackr.app.data.remote.supabase.ListEntryDto
import com.trackr.app.data.remote.supabase.toRow
import com.trackr.app.data.sync.ListRemote
import com.trackr.app.data.sync.ListSyncer
import com.trackr.app.data.sync.fetchAllPages
import com.trackr.app.data.sync.SyncScheduler
import com.trackr.app.domain.model.ListEntry
import com.trackr.app.domain.model.ListStatus
import com.trackr.app.domain.util.AiredProgress
import com.trackr.app.domain.model.MediaType
import com.trackr.app.domain.model.MediaItem
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseListRemote @Inject constructor(private val supabase: SupabaseClient) : ListRemote {
    override suspend fun fetchAll(userId: String): List<ListEntryDto> = fetchAllPages { from, to ->
        supabase.from("list_entries").select {
            filter { eq("user_id", userId) }
            order("id", Order.ASCENDING)
            range(from, to)
        }.decodeList()
    }

    override suspend fun upsertAll(dtos: List<ListEntryDto>) {
        dtos.chunked(BATCH).forEach { chunk ->
            supabase.from("list_entries").upsert(chunk.map { it.toRow() }) { onConflict = "user_id,source,external_id" }
        }
    }

    override suspend fun deleteAll(userId: String, keys: List<Pair<String, String>>) {
        keys.groupBy({ it.first }, { it.second }).forEach { (source, ids) ->
            ids.chunked(BATCH).forEach { chunk ->
                supabase.from("list_entries").delete {
                    filter { eq("user_id", userId); eq("source", source); isIn("external_id", chunk) }
                }
            }
        }
    }

    private companion object {
        /** Rows per request: big imports go up in a few requests, each well under request-size limits. */
        const val BATCH = 200
    }
}

/** Offline-first list: all writes go to Room and are pushed by [sync] (WorkManager + on demand). */
@Singleton
class ListRepository @Inject constructor(
    private val dao: ListEntryDao,
    private val remote: SupabaseListRemote,
    private val auth: AuthRepository,
    private val scheduler: SyncScheduler,
    private val airingRefresh: AiringRefreshScheduler,
    /** Null in tests that don't look at history. */
    private val history: WatchHistoryRepository? = null,
) {
    /** The worker, pull-to-refresh, "Sync now" and sign-out can all call [sync]; runs never overlap, nor with [clearLocal]. */
    private val syncLock = Mutex()

    val entries: Flow<List<ListEntry>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    fun entry(item: MediaItem): Flow<ListEntry?> = dao.observe(item.source.key, item.externalId).map { it?.toDomain() }
    fun entry(source: String, id: String): Flow<ListEntry?> = dao.observe(source, id).map { it?.toDomain() }

    /** Saves [entry] and, unless [recordHistory] is off, logs what it watched (or takes back what it undid). */
    private suspend fun write(entry: ListEntry, recordHistory: Boolean = true) {
        val now = System.currentTimeMillis()
        val previous = dao.get(entry.source.key, entry.externalId)?.takeIf { !it.deleted }
        // Becoming Completed stamps the date; staying Completed keeps the original one (pinning the old updatedAt
        // for rows completed before dates were recorded, since this write moves it); anything else clears it.
        val completedAt = when {
            entry.status != ListStatus.COMPLETED -> null
            previous?.status == ListStatus.COMPLETED.key -> previous.completedAt ?: previous.updatedAt
            else -> now
        }
        val saved = entry.copy(updatedAt = now, completedAt = completedAt)
        dao.upsert(saved.toEntity(dirty = true))
        if (recordHistory) history?.onWrite(previous?.toDomain(), saved, now)
        scheduler.syncNow()
        airingRefresh.refreshNow()
    }

    suspend fun save(item: MediaItem, status: ListStatus, rating: Int?, progress: Int) {
        // Saving from the sheet keeps what it doesn't show: the alert opt-in and the rewatch count.
        val existing = dao.get(item.source.key, item.externalId)?.takeIf { !it.deleted }
        val total = item.totalEpisodes
        val fixedProgress = when {
            status == ListStatus.COMPLETED && total != null -> total
            total != null -> progress.coerceIn(0, total)
            else -> progress.coerceAtLeast(0)
        }
        write(
            ListEntry(
                item.source, item.externalId, item.type, item.title, item.posterUrl, item.backdropUrl,
                status, rating?.coerceIn(1, 10), fixedProgress, total, 0L,
                notify = existing?.notify ?: false, rewatchCount = existing?.rewatchCount ?: 0,
            ),
        )
    }

    suspend fun update(entry: ListEntry, status: ListStatus = entry.status, rating: Int? = entry.rating, progress: Int = entry.progress) {
        val p = entry.totalEpisodes?.let { progress.coerceIn(0, it) } ?: progress.coerceAtLeast(0)
        write(entry.copy(status = status, rating = rating?.coerceIn(1, 10), progress = p))
    }

    suspend fun setNotify(entry: ListEntry, on: Boolean) = write(entry.copy(notify = on), recordHistory = false)

    /** "Watch again": a new watch-through from the start, counted as a rewatch and marked in the history. */
    suspend fun startRewatch(entry: ListEntry) {
        write(entry.copy(status = ListStatus.WATCHING, progress = 0, rewatchCount = entry.rewatchCount + 1), recordHistory = false)
        history?.startRewatch(entry, System.currentTimeMillis())
    }

    /** Corrects how many times it was watched again. */
    suspend fun setRewatchCount(entry: ListEntry, count: Int) =
        write(entry.copy(rewatchCount = count.coerceIn(0, MAX_REWATCHES)), recordHistory = false)

    /**
     * Adds imported entries that aren't in the list yet (a removed entry counts as absent) and never touches existing
     * ones. Returns how many were added; sync and airing refresh are scheduled once for the batch.
     */
    suspend fun importEntries(entries: List<ListEntry>): Int {
        val now = System.currentTimeMillis()
        var added = 0
        entries.distinctBy { it.key }.forEach { e ->
            val existing = dao.get(e.source.key, e.externalId)
            if (existing != null && !existing.deleted) return@forEach
            val total = e.totalEpisodes
            val progress = when {
                e.status == ListStatus.COMPLETED && total != null -> total
                total != null -> e.progress.coerceIn(0, total)
                else -> e.progress.coerceAtLeast(0)
            }
            val rating = e.rating?.takeIf { it > 0 }?.coerceIn(1, 10)
            // updatedAt becomes "now", so it can't stand in for a missing completion date (Year in review).
            val completedAt = if (e.status == ListStatus.COMPLETED) e.completedAt ?: ListEntry.COMPLETED_DATE_UNKNOWN else null
            dao.upsert(e.copy(progress = progress, rating = rating, updatedAt = now, completedAt = completedAt).toEntity(dirty = true))
            added++
        }
        if (added > 0) {
            scheduler.syncNow()
            airingRefresh.refreshNow()
        }
        return added
    }

    /**
     * "+1 episode" keeps TV shows in Watching between seasons. Other media complete at their known total. [aired] (the episodes out so
     * far, when known) caps it: an announced episode can't be marked watched before it airs.
     */
    suspend fun incrementProgress(entry: ListEntry, aired: Int? = null) {
        val current = entry.withAiredTotal(aired)
        val total = current.totalEpisodes
        val ceiling = AiredProgress.ceiling(total, aired)
        if (ceiling != null && entry.progress >= ceiling) return
        val next = entry.progress + 1
        val status = when {
            entry.mediaType != MediaType.TV && total != null && next >= total -> ListStatus.COMPLETED
            entry.status == ListStatus.COMPLETED -> ListStatus.COMPLETED
            else -> ListStatus.WATCHING
        }
        update(current, status = status, progress = next)
    }

    /** An older action must not reverse a later correction, rewatch or removal. */
    suspend fun undoIncrement(before: ListEntry) {
        val current = dao.get(before.source.key, before.externalId)?.takeIf { !it.deleted }?.toDomain() ?: return
        if (current.progress != before.progress + 1 || current.rewatchCount != before.rewatchCount ||
            current.status !in setOf(ListStatus.WATCHING, ListStatus.COMPLETED)) return
        update(current, status = before.status, progress = before.progress)
    }

    suspend fun remove(entry: ListEntry) {
        val existing = dao.get(entry.source.key, entry.externalId) ?: return
        dao.upsert(existing.copy(deleted = true, dirty = true, updatedAt = System.currentTimeMillis()))
        history?.removeTitle(entry.source.key, entry.externalId)
        scheduler.syncNow()
        airingRefresh.refreshNow()
    }

    /** Returns true when a sync ran. The user is read inside the lock so a sync queued behind sign-out is a no-op. */
    suspend fun sync(): Boolean = syncLock.withLock {
        val uid = auth.currentUserId ?: return@withLock false
        ListSyncer(dao, remote).sync(uid)
        // The history is extra: if it can't sync now (or the server doesn't have it yet), the list sync still counts.
        try {
            history?.sync(uid)
        } catch (c: kotlinx.coroutines.CancellationException) {
            throw c
        } catch (_: Exception) {
        }
        true
    }

    /** Edits on this device that haven't reached the account yet. */
    suspend fun pendingChanges(): Int = dao.getDirty().size

    /** Waits for an in-flight sync, which could otherwise re-insert the pulled rows of the account being wiped. */
    suspend fun clearLocal() = syncLock.withLock {
        dao.clear()
        history?.clear()
    }

    companion object {
        const val MAX_REWATCHES = 99
    }
}
