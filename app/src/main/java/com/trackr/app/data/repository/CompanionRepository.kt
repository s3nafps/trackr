package com.trackr.app.data.repository

import com.trackr.app.domain.model.MediaItem
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

@Serializable
data class Showcase(
    @SerialName("user_id") val userId: String,
    val pins: List<String> = emptyList(),
    val banner: String? = null,
)

@Serializable
data class Ballot(
    @SerialName("list_id") val listId: String,
    val source: String,
    @SerialName("external_id") val externalId: String,
    @SerialName("user_id") val userId: String,
    val picked: Boolean,
) {
    val key get() = "$source:$externalId"
}

@Serializable
data class Party(
    @SerialName("list_id") val listId: String,
    val source: String,
    @SerialName("external_id") val externalId: String,
    @SerialName("starts_ms") val starts: Long,
) {
    val key get() = "$source:$externalId"
}

@Serializable
data class Review(val id: String, @SerialName("user_id") val userId: String, val body: String)

data class Night(val votes: List<Ballot>, val party: Party?) {
    fun yes(key: String) = votes.filter { it.picked && it.key == key }.map { it.userId }.toSet()
    fun matched(key: String, members: Set<String>) = members.size > 1 && yes(key).containsAll(members)
}

class CompanionRepository @Inject constructor(
    private val db: SupabaseClient,
    private val profiles: ProfileRepository,
    private val auth: AuthRepository,
) {
    val currentUserId get() = auth.currentUserId
    private val me get() = requireNotNull(currentUserId)

    suspend fun showcase(id: String) = db.from("showcases").select {
        filter { eq("user_id", id) }
    }.decodeList<Showcase>().firstOrNull() ?: Showcase(id)

    suspend fun publish(data: Showcase) {
        require(data.userId == me)
        db.from("showcases").upsert(buildJsonObject {
            put("user_id", data.userId)
            put("pins", kotlinx.serialization.json.JsonArray(data.pins.map { kotlinx.serialization.json.JsonPrimitive(it) }))
            put("banner", data.banner)
        })
    }

    suspend fun night(id: String): Night {
        val votes = db.from("night_votes").select { filter { eq("list_id", id) } }.decodeList<Ballot>()
        val party = db.from("watch_parties").select { filter { eq("list_id", id) } }.decodeList<Party>().firstOrNull()
        return Night(votes, party)
    }

    suspend fun vote(id: String, item: MediaItem, yes: Boolean) {
        db.from("night_votes").upsert(Ballot(id, item.source.key, item.externalId, me, yes))
    }

    suspend fun schedule(id: String, item: MediaItem, starts: Long) {
        db.from("watch_parties").upsert(Party(id, item.source.key, item.externalId, starts))
    }

    suspend fun cancel(id: String) {
        db.from("watch_parties").delete { filter { eq("list_id", id) } }
    }

    suspend fun reviews(item: MediaItem, number: Int): List<Pair<Review, String>> {
        val rows = db.from("episode_reviews").select {
            filter { eq("source", item.source.key); eq("external_id", item.externalId); eq("episode", number) }
            order("created_at", Order.DESCENDING)
            limit(100)
        }.decodeList<Review>()
        if (rows.isEmpty()) return emptyList()
        val names = profiles.getProfiles(rows.map { it.userId }.distinct()).associate { it.id to it.username }
        return rows.map { it to (names[it.userId] ?: "Friend") }
    }

    suspend fun post(item: MediaItem, episode: Int, text: String) {
        db.from("episode_reviews").insert(buildJsonObject {
            put("source", item.source.key)
            put("external_id", item.externalId)
            put("episode", episode)
            put("body", text.trim())
        })
    }

    suspend fun removeReview(id: String) {
        db.from("episode_reviews").delete { filter { eq("id", id); eq("user_id", me) } }
    }
}
