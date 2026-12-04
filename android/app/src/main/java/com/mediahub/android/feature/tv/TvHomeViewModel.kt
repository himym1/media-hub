package com.mediahub.android.feature.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mediahub.android.core.network.EmbyItem
import com.mediahub.android.core.network.MediaLibrary
import com.mediahub.android.data.MediaHubRepository
import com.mediahub.android.feature.library.libraryDisplayName
import com.mediahub.android.feature.library.rootLibraries
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TvLibraryPageSize = 20

internal data class TvPosterRow(
    val libraryId: String,
    val title: String,
    val collectionType: String?,
    val items: List<EmbyItem>,
    val total: Int,
    val loadingMore: Boolean = false,
) {
    val hasMore: Boolean get() = items.size < total
}

internal data class TvHomeUiState(
    val loading: Boolean = false,
    val rows: List<TvPosterRow> = emptyList(),
    val errorMessage: String? = null,
)

/**
 * 电视端首页数据 ViewModel：
 * 按媒体库类型（电影优先、电视剧其次、其余根库在后）并发拉取各行海报墙，
 * 支持滚到行尾按需加载下一页。
 */
internal class TvHomeViewModel(
    private val repository: MediaHubRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(TvHomeUiState())
    val uiState: StateFlow<TvHomeUiState> = _uiState.asStateFlow()
    private var loaded = false

    fun load(force: Boolean = false) {
        if (_uiState.value.loading || (loaded && !force)) return
        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            try {
                val orderedLibraries = orderTvLibraries(rootLibraries(repository.libraries()))
                val rows = coroutineScope {
                    orderedLibraries.map { library ->
                        async {
                            val page = runCatching {
                                repository.libraryItems(
                                    libraryId = library.id,
                                    offset = 0,
                                    limit = TvLibraryPageSize,
                                )
                            }.getOrNull()
                            TvPosterRow(
                                libraryId = library.id,
                                title = tvLibraryRowTitle(library),
                                collectionType = library.collectionType,
                                items = page?.items.orEmpty(),
                                total = page?.total ?: 0,
                            )
                        }
                    }.awaitAll()
                }.filter { it.items.isNotEmpty() }
                loaded = true
                _uiState.value = TvHomeUiState(loading = false, rows = rows, errorMessage = null)
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        loading = false,
                        errorMessage = error.message ?: "无法加载媒体库",
                    )
                }
            }
        }
    }

    fun loadMore(libraryId: String) {
        val row = _uiState.value.rows.firstOrNull { it.libraryId == libraryId } ?: return
        if (row.loadingMore || !row.hasMore) return
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    rows = state.rows.map {
                        if (it.libraryId == libraryId) it.copy(loadingMore = true) else it
                    },
                )
            }
            try {
                val page = repository.libraryItems(
                    libraryId = libraryId,
                    offset = row.items.size,
                    limit = TvLibraryPageSize,
                )
                _uiState.update { state ->
                    state.copy(
                        rows = state.rows.map { current ->
                            if (current.libraryId != libraryId) {
                                current
                            } else {
                                val existingIds = current.items.mapTo(HashSet()) { it.id }
                                val merged = current.items + page.items.filter { it.id !in existingIds }
                                current.copy(
                                    items = merged,
                                    total = page.total.coerceAtLeast(merged.size),
                                    loadingMore = false,
                                )
                            }
                        },
                    )
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        rows = state.rows.map {
                            if (it.libraryId == libraryId) it.copy(loadingMore = false) else it
                        },
                    )
                }
            }
        }
    }
}

/**
 * 排序电视首页媒体库行：电影 -> 电视剧 -> 其他库。
 */
internal fun orderTvLibraries(libraries: List<MediaLibrary>): List<MediaLibrary> =
    libraries.sortedWith(
        compareBy<MediaLibrary> { library ->
            when (library.collectionType?.lowercase()) {
                "movies" -> 0
                "tvshows" -> 1
                else -> 2
            }
        },
    )

internal fun tvLibraryRowTitle(library: MediaLibrary): String {
    val display = libraryDisplayName(library.name).trim()
    if (display.isNotEmpty()) return display
    return when (library.collectionType?.lowercase()) {
        "movies" -> "电影"
        "tvshows" -> "电视剧"
        else -> "媒体库"
    }
}
