package com.example.researchradar.di

import android.content.Context
import com.example.researchradar.data.local.AppDatabase
import com.example.researchradar.data.local.mappers.toDomain
import com.example.researchradar.data.remote.adapters.AclAdapter
import com.example.researchradar.data.remote.adapters.ArxivAdapter
import com.example.researchradar.data.remote.adapters.CrossrefAdapter
import com.example.researchradar.data.remote.adapters.OpenAlexAdapter
import com.example.researchradar.data.remote.adapters.OpenReviewAdapter
import com.example.researchradar.data.remote.adapters.SemanticScholarAdapter
import com.example.researchradar.data.remote.api.ArxivApi
import com.example.researchradar.data.remote.api.CrossrefApi
import com.example.researchradar.data.remote.api.OpenAlexApi
import com.example.researchradar.data.remote.api.OpenReviewApi
import com.example.researchradar.data.remote.api.SemanticScholarApi
import com.example.researchradar.data.repository.ProfileRepository
import com.example.researchradar.data.repository.ResearchRepository
import com.example.researchradar.domain.deduplication.IdentityStore
import com.example.researchradar.domain.deduplication.PaperIdentityResolver
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceScorer
import com.example.researchradar.domain.source.PaperSearch
import com.example.researchradar.domain.source.SourceAdapter
import com.example.researchradar.notifications.AppNotificationManager
import com.example.researchradar.sync.SyncManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import kotlinx.serialization.json.Json
import retrofit2.Retrofit
import retrofit2.converter.scalars.ScalarsConverterFactory

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val json: Json = Json { ignoreUnknownKeys = true }

    private val db: AppDatabase = AppDatabase.get(appContext)
    val paperDao = db.paperDao()
    val paperSourceDao = db.paperSourceDao()
    val profileDao = db.profileDao()
    val queryDao = db.queryDao()
    val profilePaperDao = db.profilePaperDao()
    val bookmarkDao = db.bookmarkDao()
    val followDao = db.followDao()
    val alertDao = db.alertDao()

    private val okHttp = OkHttpClient.Builder()
        .addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
        .build()

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttp)
        .addConverterFactory(ScalarsConverterFactory.create())
        .build()

    private val crossrefApi: CrossrefApi =
        retrofit("https://api.crossref.org/").create(CrossrefApi::class.java)

    private val adapters: Map<PaperSource, SourceAdapter> = mapOf(
        PaperSource.ARXIV to ArxivAdapter(retrofit("https://export.arxiv.org/").create(ArxivApi::class.java)),
        PaperSource.OPENALEX to OpenAlexAdapter(retrofit("https://api.openalex.org/").create(OpenAlexApi::class.java), json),
        PaperSource.SEMANTIC_SCHOLAR to SemanticScholarAdapter(retrofit("https://api.semanticscholar.org/").create(SemanticScholarApi::class.java), json),
        PaperSource.CROSSREF to CrossrefAdapter(crossrefApi, json),
        PaperSource.OPENREVIEW to OpenReviewAdapter(retrofit("https://api2.openreview.net/").create(OpenReviewApi::class.java), json),
        PaperSource.ACL_ANTHOLOGY to AclAdapter(crossrefApi, json)
    )

    private val identityStore = object : IdentityStore {
        override suspend fun findPaperIdByDoi(doi: String) = paperDao.findByDoi(doi)?.id
        override suspend fun findPaperIdByArxivId(id: String) = paperDao.findByArxivId(id)?.id
        override suspend fun findPaperIdByTitleHash(h: String) = paperDao.findByTitleHash(h)?.id
        override suspend fun findPaperIdBySourceExternalId(s: String, e: String) =
            paperSourceDao.findBySourceAndExternalId(s, e)?.paperId
        override suspend fun loadPaper(id: String) =
            paperDao.getById(id)?.toDomain(json)
    }

    private val identityResolver = PaperIdentityResolver(identityStore)

    val researchRepository: PaperSearch = ResearchRepository(
        paperDao = paperDao, paperSourceDao = paperSourceDao,
        adapters = adapters, resolver = identityResolver, json = json
    )

    val profileRepository = ProfileRepository(
        profileDao, queryDao, profilePaperDao, paperDao, bookmarkDao, followDao, alertDao, json
    )

    val notifier = AppNotificationManager(appContext)
    val scorer = RelevanceScorer()
    val syncManager = SyncManager(profileDao, queryDao, profilePaperDao, alertDao, researchRepository, scorer, notifier)

    companion object {
        @Volatile private var INSTANCE: AppContainer? = null
        fun get(context: Context): AppContainer = INSTANCE ?: synchronized(this) {
            INSTANCE ?: AppContainer(context).also { INSTANCE = it }
        }
    }
}
