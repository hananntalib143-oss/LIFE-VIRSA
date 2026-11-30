package com.example.di

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.LifeVistaApplication
import com.example.R
import com.example.ai.AdvisorClient
import com.example.ai.GeminiAdvisorRepository
import com.example.data.local.AppDatabase
import com.example.data.local.CharacterDao
import com.example.data.local.SettingsDataStore
import com.example.data.repository.CharacterAttributesRepository
import com.example.data.repository.LifeVistaRepository
import com.example.maps.NominatimApiService
import com.example.ui.CharacterViewModel
import com.example.ui.GeminiAdvisorViewModel
import com.example.ui.LifeVistaViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

interface AppContainer {
    val database: AppDatabase
    val characterDao: CharacterDao
    val settingsDataStore: SettingsDataStore
    val characterAttributesRepository: CharacterAttributesRepository
    val nominatimApiService: NominatimApiService
    val geminiAdvisorRepository: AdvisorClient
    fun createLifeVistaRepository(auth: FirebaseAuth): LifeVistaRepository
    fun characterViewModelFactory(userId: String): ViewModelProvider.Factory
    fun characterAttributesViewModelFactory(userId: String): ViewModelProvider.Factory
    fun lifeVistaViewModelFactory(userId: String, auth: FirebaseAuth): ViewModelProvider.Factory
    fun geminiAdvisorViewModelFactory(): ViewModelProvider.Factory
}

class DefaultAppContainer(context: Context) : AppContainer {
    private val appContext: Context = context.applicationContext

    override val database: AppDatabase by lazy {
        AppDatabase.getInstance(appContext)
    }

    override val characterDao: CharacterDao
        get() = database.characterDao()

    override val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(appContext)
    }

    override val characterAttributesRepository: CharacterAttributesRepository by lazy {
        CharacterAttributesRepository(
            dao = database.characterAttributesDao(),
            characterDao = database.characterDao()
        )
    }

    override val nominatimApiService: NominatimApiService by lazy {
        NominatimApiService.create()
    }

    override val geminiAdvisorRepository: AdvisorClient by lazy {
        GeminiAdvisorRepository()
    }

    override fun createLifeVistaRepository(auth: FirebaseAuth): LifeVistaRepository {
        val dbId = appContext.getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(dbId)
        return LifeVistaRepository(
            db = firestore,
            worldPlaceDao = database.worldPlaceDao(),
            nominatimApi = nominatimApiService,
            auth = auth
        )
    }

    override fun characterViewModelFactory(userId: String): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(CharacterViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return CharacterViewModel(
                    repository = characterAttributesRepository,
                    userId = userId
                ) as T
            }
        }

    override fun characterAttributesViewModelFactory(userId: String): ViewModelProvider.Factory =
        characterViewModelFactory(userId)

    override fun lifeVistaViewModelFactory(
        userId: String,
        auth: FirebaseAuth
    ): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(LifeVistaViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return LifeVistaViewModel(
                    repository = createLifeVistaRepository(auth),
                    settingsDataStore = settingsDataStore,
                    currentUserId = userId
                ) as T
            }
        }

    override fun geminiAdvisorViewModelFactory(): ViewModelProvider.Factory =
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(GeminiAdvisorViewModel::class.java)) {
                    "Unknown ViewModel class: ${modelClass.name}"
                }
                return GeminiAdvisorViewModel(
                    repository = geminiAdvisorRepository
                ) as T
            }
        }
}

object AppContainerProvider {
    @Volatile
    private var INSTANCE: AppContainer? = null

    fun getContainer(context: Context): AppContainer {
        val app = context.applicationContext
        if (app is LifeVistaApplication) {
            return app.container
        }
        return INSTANCE ?: synchronized(this) {
            INSTANCE ?: DefaultAppContainer(app).also { INSTANCE = it }
        }
    }
}
