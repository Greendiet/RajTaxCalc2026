package com.rajtax.calculator.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "employee_profiles")
data class EmployeeProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val employeeName: String,
    val employeePost: String,
    val pan: String,
    val payloadJson: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface EmployeeProfileDao {
    @Query("SELECT * FROM employee_profiles ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<EmployeeProfileEntity>>

    @Query("SELECT * FROM employee_profiles ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<EmployeeProfileEntity>

    @Query("SELECT COUNT(*) FROM employee_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: EmployeeProfileEntity): Long

    @Delete
    suspend fun delete(entity: EmployeeProfileEntity)
}

@Database(entities = [EmployeeProfileEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun profileDao(): EmployeeProfileDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "raj_tax_calc_2026.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
