package com.nusaka.app.feature.story

import android.content.Context
import coil.imageLoader
import coil.request.ImageRequest
import com.nusaka.app.core.model.NoConnectionException
import com.nusaka.app.core.network.inIndonesian
import com.nusaka.app.core.network.safeApiCall
import com.nusaka.app.core.system.ConnectivityMonitor
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface StoryRepository {
    suspend fun getStories(): Result<List<Story>>
    suspend fun getStoryPages(storyId: String): Result<StoryContent>
    suspend fun unlockStory(storyId: String): Result<Unit>
    suspend fun completeStory(storyId: String): Result<StoryCompletion>

    suspend fun saveLastReadPage(storyId: String, page: Int)
    suspend fun getLastReadPage(storyId: String): Int?

    val downloads: Flow<List<DownloadedStory>>
    suspend fun download(storyId: String): Result<Unit>
    suspend fun removeDownload(storyId: String)
}

@Singleton
class StoryRepositoryImpl @Inject constructor(
    private val api: StoryApi,
    private val local: StoryLocalStore,
    private val network: ConnectivityMonitor,
    @ApplicationContext private val context: Context,
) : StoryRepository {
    private var known: Map<String, Story> = emptyMap()

    private fun <T> offline(): Result<T> = Result.failure(NoConnectionException())

    override suspend fun getStories(): Result<List<Story>> {
        if (!network.isOnlineNow()) return offline()
        val pages = local.lastReadPages.first()
        return safeApiCall({ api.getStories() }) { l -> l.orEmpty().map { it.toDomain() } }
            .inIndonesian()
            .map { list ->
                list.map { s ->
                    val download = local.sizeOf(s.id)?.let { StoryDownload(it, local.savedAt(s.id) ?: 0L) }
                    s.copy(
                        lastReadPage = pages[s.id],
                        download = download,
                        isUnlocked = s.isUnlocked || download != null,
                    )
                }.also { known = it.associateBy(Story::id) }
            }
    }

    override suspend fun getStoryPages(storyId: String): Result<StoryContent> {
        local.load(storyId)?.let { return Result.success(it) }
        if (!network.isOnlineNow()) return offline()
        return safeApiCall({ api.getStoryPages(storyId) }) { it!!.toDomain() }
            .inIndonesian()
            .map { it.withListInfo() }
    }

    private fun StoryContent.withListInfo(): StoryContent {
        val s = known[id] ?: return this
        return copy(
            coverImageUrl = coverImageUrl ?: s.coverImageUrl,
            languageCode = languageCode.ifBlank { s.languageCode },
            languageName = languageName.ifBlank { s.languageName },
        )
    }

    override suspend fun unlockStory(storyId: String): Result<Unit> =
        if (!network.isOnlineNow()) offline()
        else safeApiCall({ api.unlockStory(storyId) }) { }.inIndonesian()

    override suspend fun completeStory(storyId: String): Result<StoryCompletion> =
        if (!network.isOnlineNow()) offline()
        else safeApiCall({ api.completeStory(storyId) }) { d ->
            StoryCompletion(
                xpReward = d!!.xpReward,
                firstCompletion = d.firstCompletion,
                currentStreak = d.stats.currentStreak,
            )
        }.inIndonesian()

    override suspend fun saveLastReadPage(storyId: String, page: Int) = local.saveLastReadPage(storyId, page)

    override suspend fun getLastReadPage(storyId: String): Int? = local.lastReadPages.first()[storyId]

    override val downloads: Flow<List<DownloadedStory>> = local.downloads

    override suspend fun download(storyId: String): Result<Unit> {
        if (!network.isOnlineNow()) return offline()
        return safeApiCall({ api.getStoryPages(storyId) }) { it!!.toDomain() }
            .inIndonesian()
            .mapCatching { raw ->
                val content = raw.withListInfo()
                local.save(content)
                prefetchImages(content)
            }
    }

    private fun prefetchImages(content: StoryContent) {
        val urls = (listOfNotNull(content.coverImageUrl) + content.pages.mapNotNull { it.imageUrl })
            .filter { it.isNotBlank() }
            .distinct()
        urls.forEach { url ->
            runCatching {
                context.imageLoader.enqueue(ImageRequest.Builder(context).data(url).build())
            }
        }
    }

    override suspend fun removeDownload(storyId: String) = local.remove(storyId)
}
