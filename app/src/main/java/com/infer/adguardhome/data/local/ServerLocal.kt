package com.infer.adguardhome.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "servers")
data class ServerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val protocol: String = "http",
    val host: String,
    val port: Int = 3000,
    val basePath: String = "",
    val username: String = "",
    val encryptedPassword: String = "",
    val trustSelfSigned: Boolean = false,
    val isDemo: Boolean = false,
    val isActive: Boolean = false,
    val lastKnownVersion: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class ServerConfig(
    val id: Long = 0,
    val name: String,
    val protocol: String = "http",
    val host: String,
    val port: Int = 3000,
    val basePath: String = "",
    val username: String = "",
    val password: String = "",
    val trustSelfSigned: Boolean = false,
    val isDemo: Boolean = false,
    val isActive: Boolean = false,
    val lastKnownVersion: String = "",
) {
    fun buildBaseUrl(): String {
        val cleanHost = host.trim()
            .removePrefix("http://")
            .removePrefix("https://")
            .trimEnd('/')
        val cleanPath = basePath.trim().trim('/')
        val defaultPort = (protocol == "http" && port == 80) || (protocol == "https" && port == 443)
        val portSegment = if (port > 0 && !defaultPort) ":$port" else ""
        val pathSegment = if (cleanPath.isNotEmpty()) "/$cleanPath" else ""
        return "$protocol://$cleanHost$portSegment$pathSegment/"
    }

    fun displayAddress(): String = if (isDemo) {
        "demo://adguard.local"
    } else {
        buildBaseUrl().removeSuffix("/")
    }
}

@Dao
interface ServerDao {
    @Query("SELECT * FROM servers ORDER BY isActive DESC, isDemo ASC, createdAt ASC")
    fun observeAll(): Flow<List<ServerEntity>>

    @Query("SELECT * FROM servers WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<ServerEntity?>

    @Query("SELECT * FROM servers WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): ServerEntity?

    @Query("SELECT * FROM servers")
    suspend fun getAll(): List<ServerEntity>

    @Query("SELECT * FROM servers WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ServerEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ServerEntity): Long

    @Update
    suspend fun update(entity: ServerEntity)

    @Delete
    suspend fun delete(entity: ServerEntity)

    @Query("UPDATE servers SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE servers SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: Long)

    @Query("UPDATE servers SET lastKnownVersion = :version WHERE id = :id")
    suspend fun updateVersion(id: Long, version: String)
}

@Database(entities = [ServerEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun serverDao(): ServerDao
}
