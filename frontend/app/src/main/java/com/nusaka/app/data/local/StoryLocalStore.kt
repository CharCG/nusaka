package com.nusaka.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.nusaka.app.domain.model.DownloadedStory
import com.nusaka.app.domain.model.StoryContent
import com.nusaka.app.domain.model.StoryPage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StoryLocalStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }
    private val dir get() = File(context.filesDir, "stories").apply { mkdirs() }
    private fun file(id: String) = File(dir, "${id.replace(Regex("[^A-Za-z0-9_-]"), "_")}.json")

    private val version = MutableStateFlow(0)

    private fun pageKey(id: String) = intPreferencesKey("story_page_$id")

    val lastReadPages: Flow<Map<String, Int>> = context.nusakaDataStore.data.map { p ->
        p.asMap().entries
            .filter { it.key.name.startsWith("story_page_") }
            .associate { it.key.name.removePrefix("story_page_") to (it.value as Int) }
    }

    suspend fun saveLastReadPage(id: String, page: Int) {
        context.nusakaDataStore.edit { it[pageKey(id)] = page }
    }

    suspend fun save(story: StoryContent) {
        withContext(Dispatchers.IO) {
            file(story.id).writeText(json.encodeToString(CachedStory.serializer(), CachedStory.from(story)))
        }
        version.value++
    }

    suspend fun load(id: String): StoryContent? = withContext(Dispatchers.IO) {
        val f = file(id)
        if (!f.exists()) null else runCatching { json.decodeFromString(CachedStory.serializer(), f.readText()).toDomain() }.getOrNull()
    }

    fun isSaved(id: String) = file(id).exists()

    fun sizeOf(id: String) = file(id).takeIf { it.exists() }?.length()

    fun savedAt(id: String) = file(id).takeIf { it.exists() }?.lastModified()

    suspend fun remove(id: String) {
        withContext(Dispatchers.IO) { file(id).delete() }
        version.value++
    }

    suspend fun clearAll() {
        withContext(Dispatchers.IO) {
            dir.listFiles { f -> f.extension == "json" }?.forEach { it.delete() }
        }
        context.nusakaDataStore.edit { p ->
            p.asMap().keys.filter { it.name.startsWith("story_page_") }.forEach { p.remove(it) }
        }
        version.value++
    }

    val downloads: Flow<List<DownloadedStory>> = combine(version, lastReadPages) { _, pages ->
        withContext(Dispatchers.IO) {
            (dir.listFiles { f -> f.extension == "json" } ?: emptyArray())
                .sortedByDescending { it.lastModified() }
                .mapNotNull { f ->
                    runCatching { json.decodeFromString(CachedStory.serializer(), f.readText()) }.getOrNull()?.let { c ->
                        DownloadedStory(c.id, c.title, c.coverImageUrl, c.languageCode, c.languageName, c.pages.size, f.length(), pages[c.id])
                    }
                }
        }
    }

    suspend fun downloadedIds(): Set<String> = downloads.first().map { it.id }.toSet()
}

@Serializable
private data class CachedStory(
    val id: String, val title: String, val coverImageUrl: String? = null, val languageCode: String, val languageName: String,
    val pages: List<CachedPage>,
) {
    fun toDomain() = StoryContent(
        id, title, coverImageUrl, languageCode, languageName,
        pages.map { StoryPage(it.id, it.order, it.content, it.imageUrl) },
    )

    companion object {
        fun from(s: StoryContent) = CachedStory(
            s.id, s.title, s.coverImageUrl, s.languageCode, s.languageName,
            s.pages.map { p -> CachedPage(p.id, p.order, p.content, p.imageUrl) },
        )
    }
}

@Serializable private data class CachedPage(val id: String, val order: Int, val content: String, val imageUrl: String? = null)
