package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "account_containers")
data class AccountContainerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val emailHint: String,
    val profileKey: String,
    val targetUrl: String = OFFICIAL_VMOS_URL,
    val regionCode: String = "US-E",
    val status: String = InstanceStatus.STANDBY.name,
    val afkEnabled: Boolean = false,
    val autoReconnect: Boolean = true,
    val batterySaver: Boolean = true,
    val scheduleOn: String = "08:00",
    val scheduleOff: String = "23:30",
    val assignedProxy: String = "",
    val androidVersion: String = "Android 13",
    val specTier: String = "4 vCPU · 6 GB RAM",
    val lastActiveMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_proxies")
data class SavedProxyEntity(
    @PrimaryKey val addressKey: String, // host:port
    val host: String,
    val port: Int,
    val country: String,
    val protocol: String,
    val source: String,
    val pingMs: Int,
    val savedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "touch_macros")
data class TouchMacroEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val stepsJson: String,
    val loopEnabled: Boolean = true,
    val stepCount: Int = 0,
    val totalDurationMs: Long = 0,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "redeemed_codes")
data class RedeemedCodeEntity(
    @PrimaryKey val code: String,
    val rewardCredits: Int,
    val description: String,
    val redeemedAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "session_logs")
data class SessionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val containerName: String,
    val event: String,
    val endpoint: String,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface VamosDao {
    @Query("SELECT * FROM account_containers ORDER BY id ASC")
    fun observeContainers(): Flow<List<AccountContainerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContainer(container: AccountContainerEntity): Long

    @Update
    suspend fun updateContainer(container: AccountContainerEntity)

    @Query("DELETE FROM account_containers WHERE id = :id")
    suspend fun deleteContainerById(id: Long)

    @Query("SELECT COUNT(*) FROM account_containers")
    suspend fun countContainers(): Int

    @Query("SELECT * FROM saved_proxies ORDER BY pingMs ASC")
    fun observeSavedProxies(): Flow<List<SavedProxyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedProxy(proxy: SavedProxyEntity)

    @Query("DELETE FROM saved_proxies WHERE addressKey = :addressKey")
    suspend fun deleteSavedProxy(addressKey: String)

    @Query("SELECT * FROM touch_macros ORDER BY createdAtMillis DESC")
    fun observeMacros(): Flow<List<TouchMacroEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMacro(macro: TouchMacroEntity): Long

    @Query("DELETE FROM touch_macros WHERE id = :id")
    suspend fun deleteMacroById(id: Long)

    @Query("SELECT * FROM redeemed_codes ORDER BY redeemedAtMillis DESC")
    fun observeRedeemedCodes(): Flow<List<RedeemedCodeEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRedeemedCode(entity: RedeemedCodeEntity): Long

    @Query("SELECT * FROM session_logs ORDER BY createdAtMillis DESC LIMIT 30")
    fun observeSessionLogs(): Flow<List<SessionLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSessionLog(log: SessionLogEntity)

    @Query("UPDATE session_logs SET isActive = 0 WHERE id = :id")
    suspend fun revokeSession(id: Long)

    @Query("UPDATE session_logs SET isActive = 0")
    suspend fun revokeAllSessions()
}

@Database(
    entities = [
        AccountContainerEntity::class,
        SavedProxyEntity::class,
        TouchMacroEntity::class,
        RedeemedCodeEntity::class,
        SessionLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class VamosDatabase : RoomDatabase() {
    abstract fun dao(): VamosDao

    companion object {
        @Volatile
        private var INSTANCE: VamosDatabase? = null

        fun getInstance(context: Context): VamosDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VamosDatabase::class.java,
                    "vamos_cloud.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also {
                    INSTANCE = it
                }
            }
        }
    }
}

class VamosRepository(private val dao: VamosDao) {
    val containers: Flow<List<AccountContainerEntity>> = dao.observeContainers()
    val savedProxies: Flow<List<SavedProxyEntity>> = dao.observeSavedProxies()
    val macros: Flow<List<TouchMacroEntity>> = dao.observeMacros()
    val redeemedCodes: Flow<List<RedeemedCodeEntity>> = dao.observeRedeemedCodes()
    val sessionLogs: Flow<List<SessionLogEntity>> = dao.observeSessionLogs()

    suspend fun ensureSeeded() {
        if (dao.countContainers() == 0) {
            dao.insertContainer(
                AccountContainerEntity(
                    name = "Principal · Cloud #1",
                    emailHint = "Sesión aislada #1",
                    profileKey = "vamos_profile_1",
                    targetUrl = OFFICIAL_VMOS_URL,
                    regionCode = "US-E",
                    status = InstanceStatus.RUNNING.name,
                    afkEnabled = false,
                    androidVersion = "Android 13",
                    specTier = "6 vCPU · 8 GB RAM"
                )
            )
            dao.insertContainer(
                AccountContainerEntity(
                    name = "Granja AFK · Cloud #2",
                    emailHint = "Sesión aislada #2",
                    profileKey = "vamos_profile_2",
                    targetUrl = OFFICIAL_VMOS_URL,
                    regionCode = "BR-S",
                    status = InstanceStatus.AFK.name,
                    afkEnabled = true,
                    scheduleOn = "00:00",
                    scheduleOff = "23:59",
                    androidVersion = "Android 12",
                    specTier = "4 vCPU · 6 GB RAM"
                )
            )
            dao.insertContainer(
                AccountContainerEntity(
                    name = "Testing APK · Cloud #3",
                    emailHint = "Sesión aislada #3",
                    profileKey = "vamos_profile_3",
                    targetUrl = OFFICIAL_VMOS_URL,
                    regionCode = "EU-W",
                    status = InstanceStatus.STANDBY.name,
                    androidVersion = "Android 14",
                    specTier = "8 vCPU · 12 GB RAM"
                )
            )
            dao.insertSessionLog(
                SessionLogEntity(
                    containerName = "Principal · Cloud #1",
                    event = "Perfil aislado inicializado",
                    endpoint = "cloud.vmoscloud.com",
                    isActive = true
                )
            )
            dao.insertMacro(
                TouchMacroEntity(
                    name = "Loop Farm Diario",
                    stepsJson = """[{"action":"TAP","xPct":0.5,"yPct":0.78,"delayMs":1200},{"action":"TAP","xPct":0.82,"yPct":0.74,"delayMs":1800},{"action":"WAIT","xPct":0.5,"yPct":0.5,"delayMs":3000}]""",
                    loopEnabled = true,
                    stepCount = 3,
                    totalDurationMs = 6000
                )
            )
        }
    }

    suspend fun insertContainer(container: AccountContainerEntity): Long = dao.insertContainer(container)
    suspend fun updateContainer(container: AccountContainerEntity) = dao.updateContainer(container)
    suspend fun deleteContainerById(id: Long) = dao.deleteContainerById(id)
    suspend fun saveProxy(node: ProxyNode) = dao.insertSavedProxy(
        SavedProxyEntity(
            addressKey = node.address,
            host = node.host,
            port = node.port,
            country = node.country,
            protocol = node.protocol.name,
            source = node.source,
            pingMs = node.pingMs
        )
    )
    suspend fun deleteSavedProxy(addressKey: String) = dao.deleteSavedProxy(addressKey)
    suspend fun insertMacro(macro: TouchMacroEntity): Long = dao.insertMacro(macro)
    suspend fun deleteMacroById(id: Long) = dao.deleteMacroById(id)
    suspend fun redeemCode(code: String, credits: Int, desc: String): Boolean {
        return dao.insertRedeemedCode(RedeemedCodeEntity(code, credits, desc)) != -1L
    }
    suspend fun logSession(containerName: String, event: String, endpoint: String) {
        dao.insertSessionLog(SessionLogEntity(containerName = containerName, event = event, endpoint = endpoint, isActive = true))
    }
    suspend fun revokeSession(id: Long) = dao.revokeSession(id)
    suspend fun revokeAllSessions() = dao.revokeAllSessions()
}
