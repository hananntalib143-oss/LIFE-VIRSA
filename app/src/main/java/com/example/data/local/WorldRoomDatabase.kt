package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "cached_places")
data class CachedPlaceEntity(
    @PrimaryKey val placeId: String,
    val name: String,
    val category: String,
    val subCategory: String,
    val continent: String,
    val country: String,
    val provinceOrState: String,
    val district: String,
    val city: String,
    val neighborhood: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val phone: String,
    val website: String,
    val operatingHours: String,
    val attribution: String,
    val hasSimulatedInterior: Boolean,
    val simulatedSummary: String
)

@Dao
interface WorldPlaceDao {
    @Query("SELECT * FROM cached_places ORDER BY city ASC, name ASC")
    fun observeAllPlaces(): Flow<List<CachedPlaceEntity>>

    @Query("SELECT * FROM cached_places WHERE city = :city ORDER BY name ASC")
    fun observePlacesByCity(city: String): Flow<List<CachedPlaceEntity>>

    @Query("SELECT COUNT(*) FROM cached_places")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(places: List<CachedPlaceEntity>)
}

typealias WorldRoomDatabase = AppDatabase
