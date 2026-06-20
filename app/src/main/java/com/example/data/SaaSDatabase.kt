package com.example.data

import android.content.Context
import androidx.room.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// --- Room Entities ---

@Entity(tableName = "audit_reports")
data class AuditEntity(
    @PrimaryKey val url: String,
    val timestamp: Long,
    val reportJson: String
)

@Entity(tableName = "competitor_reports")
data class CompetitorEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val siteUrl: String,
    val competitorUrl: String,
    val timestamp: Long,
    val reportJson: String
)

// --- Room DAO ---

@Dao
interface SaasDao {
    @Query("SELECT * FROM audit_reports ORDER BY timestamp DESC")
    fun getAllAuditsFlow(): Flow<List<AuditEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAudit(audit: AuditEntity)

    @Query("DELETE FROM audit_reports WHERE url = :url")
    suspend fun deleteAuditByUrl(url: String)

    @Query("SELECT * FROM competitor_reports ORDER BY timestamp DESC")
    fun getAllCompetitorReportsFlow(): Flow<List<CompetitorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompetitorReport(report: CompetitorEntity)

    @Query("DELETE FROM competitor_reports WHERE id = :id")
    suspend fun deleteCompetitorReportById(id: Int)
}

// --- Room Database ---

@Database(entities = [AuditEntity::class, CompetitorEntity::class], version = 1, exportSchema = false)
abstract class SaaSAppDatabase : RoomDatabase() {
    abstract fun saasDao(): SaasDao

    companion object {
        @Volatile
        private var INSTANCE: SaaSAppDatabase? = null

        fun getDatabase(context: Context): SaaSAppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SaaSAppDatabase::class.java,
                    "saas_seo_genius_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

// --- Repository abstraction ---

class SaasRepository(private val saasDao: SaasDao) {
    
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
        
    private val auditAdapter = moshi.adapter(AuditReport::class.java)
    private val competitorAdapter = moshi.adapter(CompetitorReport::class.java)

    // Flow for Audit reports parsed automatically
    val allParsedAudits: Flow<List<AuditReport>> = saasDao.getAllAuditsFlow().map { entities ->
        entities.mapNotNull { entity ->
            try {
                auditAdapter.fromJson(entity.reportJson)
            } catch (e: Exception) {
                null
            }
        }
    }

    // Flow for Competitor reports parsed automatically
    val allParsedCompetitors: Flow<List<CompetitorReport>> = saasDao.getAllCompetitorReportsFlow().map { entities ->
        entities.mapNotNull { entity ->
            try {
                competitorAdapter.fromJson(entity.reportJson)
            } catch (e: Exception) {
                null
            }
        }
    }

    suspend fun saveAuditReport(report: AuditReport) {
        val json = auditAdapter.toJson(report)
        saasDao.insertAudit(
            AuditEntity(
                url = report.url,
                timestamp = report.timestamp,
                reportJson = json
            )
        )
    }

    suspend fun deleteAuditReport(url: String) {
        saasDao.deleteAuditByUrl(url)
    }

    suspend fun saveCompetitorReport(report: CompetitorReport) {
        val json = competitorAdapter.toJson(report)
        saasDao.insertCompetitorReport(
            CompetitorEntity(
                siteUrl = report.siteUrl,
                competitorUrl = report.competitorUrl,
                timestamp = report.timestamp,
                reportJson = json
            )
        )
    }

    suspend fun deleteCompetitorReport(id: Int) {
        saasDao.deleteCompetitorReportById(id)
    }
}
