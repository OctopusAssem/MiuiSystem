package com.resukisu.resukisu.data.module

import com.resukisu.resukisu.data.network.NetworkRequestRepository
import com.resukisu.resukisu.data.network.NetworkStatusRepository
import com.resukisu.resukisu.domain.model.CatalogAuthor
import com.resukisu.resukisu.domain.model.CatalogModule
import com.resukisu.resukisu.domain.model.ModuleCatalogFailure
import com.resukisu.resukisu.domain.model.ModuleCatalogResult
import com.resukisu.resukisu.domain.model.ModuleRelease
import com.resukisu.resukisu.domain.model.ModuleReleaseAsset
import com.topjohnwu.superuser.io.SuFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

// For modules repo (KernelSU modules registry API v1)
class ModuleCatalogRepository(
    private val networkStatusRepository: NetworkStatusRepository,
    private val networkRequestRepository: NetworkRequestRepository,
) {
    private companion object {
        const val MODULES_BASE_URL = "https://modules.kernelsu.org/"
        const val MODULES_URL = MODULES_BASE_URL + "api/v1/modules.json"
    }

    private val refreshMutex = Mutex()
    private val mutableModules = MutableStateFlow<List<CatalogModule>>(emptyList())
    private val mutableRefreshing = MutableStateFlow(false)
    private val mutableOffline = MutableStateFlow(false)

    val modules: StateFlow<List<CatalogModule>> = mutableModules.asStateFlow()
    val refreshing: StateFlow<Boolean> = mutableRefreshing.asStateFlow()
    val offline: StateFlow<Boolean> = mutableOffline.asStateFlow()

    suspend fun refresh(): ModuleCatalogResult<List<CatalogModule>> = refreshMutex.withLock {
        if (!networkStatusRepository.isAvailable()) {
            mutableOffline.value = true
            return@withLock ModuleCatalogResult.Failure(ModuleCatalogFailure.Offline)
        }
        mutableOffline.value = false
        mutableRefreshing.value = true
        try {
            withContext(Dispatchers.IO) {
                runCatching { fetchModules() }
                    .fold(
                        onSuccess = {
                            mutableModules.value = it
                            ModuleCatalogResult.Success(it)
                        },
                        onFailure = {
                            ModuleCatalogResult.Failure(
                                ModuleCatalogFailure.Network(it.message.orEmpty())
                            )
                        },
                    )
            }
        } finally {
            mutableRefreshing.value = false
        }
    }

    suspend fun get(moduleId: String): ModuleCatalogResult<CatalogModule> {
        mutableModules.value.firstOrNull { it.moduleId == moduleId }?.let {
            return ModuleCatalogResult.Success(it)
        }
        return when (val refreshed = refresh()) {
            is ModuleCatalogResult.Failure -> refreshed
            is ModuleCatalogResult.Success -> refreshed.value.firstOrNull { it.moduleId == moduleId }
                ?.let { ModuleCatalogResult.Success(it) }
                ?: ModuleCatalogResult.Failure(ModuleCatalogFailure.NotFound)
        }
    }

    private suspend fun fetchModules(): List<CatalogModule> {
        val body = networkRequestRepository.fetch(MODULES_URL).getOrThrow()
        val json = JSONObject(body)
        val array = json.optJSONArray("modules") ?: JSONArray()
        return coroutineScope {
            (0 until array.length()).map { index ->
                async(Dispatchers.IO) { array.optJSONObject(index)?.let { parseModule(it) } }
            }.awaitAll().filterNotNull()
        }
    }

    private suspend fun parseModule(item: JSONObject): CatalogModule? {
        val moduleId = item.optString("id").takeIf(String::isNotEmpty) ?: return null
        val authorList = item.optJSONArray("authors")?.let { authors ->
            (0 until authors.length()).mapNotNull { index ->
                authors.optJSONObject(index)?.let { author ->
                    val name = author.optString("name").trim()
                    name.takeIf(String::isNotEmpty)?.let {
                        CatalogAuthor(it, stripTicks(author.optString("url")))
                    }
                }
            }
        }.orEmpty()
        val stableObject = item.optJSONObject("stable")
        val latestRelease = stableObject?.optString("version").orEmpty()
        val detail = fetchModuleDetail(moduleId)
        val releases = detail?.releases.orEmpty()
        val latestAsset = releases.firstOrNull { it.name == latestRelease || it.tagName == latestRelease }
            ?: releases.firstOrNull()

        return CatalogModule(
            moduleId = moduleId,
            moduleName = item.optString("name"),
            authors = authorList.takeIf { it.isNotEmpty() }?.joinToString(", ") { it.name }.orEmpty(),
            authorList = authorList,
            summary = item.optString("summary"),
            metamodule = item.optBoolean("metamodule"),
            stargazerCount = item.optInt("stars"),
            updatedAt = item.optString("updatedAt"),
            createdAt = "",
            latestRelease = latestRelease,
            latestReleaseTime = stableObject?.optString("publishedAt").orEmpty(),
            latestVersionCode = stableObject?.opt("versionCode").toIntCompat(),
            latestAsset = latestAsset,
            installed = SuFile.open("/data/adb/modules/$moduleId/module.prop").exists(),
            readme = detail?.readme.orEmpty(),
            sourceUrl = detail?.sourceUrl.orEmpty(),
            releases = releases,
        )
    }

    private suspend fun fetchModuleDetail(moduleId: String): Detail? {
        return networkRequestRepository
            .fetch(MODULES_BASE_URL + "api/v1/modules/$moduleId.json")
            .getOrNull()
            ?.let { body ->
                val json = JSONObject(body)
                val releases = json.optJSONArray("releases")?.let { array ->
                    (0 until array.length()).mapNotNull { index ->
                        array.optJSONObject(index)?.toRelease()
                    }
                }.orEmpty()
                Detail(
                    readme = fetchReadme(json.optString("readme")),
                    sourceUrl = stripTicks(
                        json.optJSONObject("source")?.optString("url").takeUnless(String::isEmpty)
                            ?: json.optString("homepage")
                    ),
                    releases = releases,
                )
            }
    }

    private suspend fun fetchReadme(path: String): String {
        // The registry returns a relative document path for the rendered readme.
        if (path.isEmpty() || path.contains("://")) return ""
        return networkRequestRepository.fetch(MODULES_BASE_URL + path).getOrDefault("")
    }

    private fun JSONObject.toRelease(): ModuleRelease {
        val zip = optJSONObject("zip")
        val assets = listOfNotNull(
            zip?.takeIf { it.optString("url").isNotBlank() }?.let {
                ModuleReleaseAsset(
                    name = it.optString("name", optString("version").ifEmpty { "module.zip" }),
                    downloadUrl = it.optString("url"),
                    size = it.optLong("size"),
                    downloadCount = 0,
                )
            }
        )
        return ModuleRelease(
            name = optString("name", optString("version", optString("tag"))),
            tagName = optString("tag", optString("name")),
            publishedAt = optString("publishedAt"),
            descriptionHTML = optString("changelogHtml"),
            assets = assets,
        )
    }

    private fun stripTicks(value: String): String = value.trim().let {
        if (it.startsWith('`') && it.endsWith('`') && it.length >= 2) {
            it.substring(1, it.length - 1)
        } else {
            it
        }
    }

    private fun Any?.toIntCompat(): Int = when (this) {
        is Number -> toInt()
        is String -> toIntOrNull() ?: 0
        else -> 0
    }

    private data class Detail(
        val readme: String,
        val sourceUrl: String,
        val releases: List<ModuleRelease>,
    )
}
