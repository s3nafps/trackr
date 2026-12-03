package com.trackr.app.domain.model

data class ListEntry(
    val source: MediaSource,
    val externalId: String,
    val mediaType: MediaType,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val status: ListStatus,
    val rating: Int?,
    val progress: Int,
    val totalEpisodes: Int?,
    val updatedAt: Long,
    val notify: Boolean = false,
    /**
     * Epoch millis when it was marked Completed. Null when not completed, or completed before this was recorded
     * (then [updatedAt] is the best guess); [COMPLETED_DATE_UNKNOWN] when imported without a date.
     */
    val completedAt: Long? = null,
    /** Times watched again after the first time; a rewatch in progress counts once it starts. */
    val rewatchCount: Int = 0,
) {
    val key: String get() = "${source.key}:$externalId"
    val fraction: Float
        get() = if (totalEpisodes != null && totalEpisodes > 0) (progress.toFloat() / totalEpisodes).coerceIn(0f, 1f) else 0f

    /** A TV series can outgrow the episode total saved when it was first tracked. */
    fun withAiredTotal(aired: Int?): ListEntry =
        if (mediaType == MediaType.TV && totalEpisodes != null && aired != null && aired > totalEpisodes)
            copy(totalEpisodes = aired)
        else this

    fun isCaughtUp(aired: Int?): Boolean = mediaType == MediaType.TV && status == ListStatus.WATCHING &&
        progress > 0 && (aired ?: totalEpisodes)?.let { progress >= it } == true

    companion object {
        const val COMPLETED_DATE_UNKNOWN = 0L
    }
}
