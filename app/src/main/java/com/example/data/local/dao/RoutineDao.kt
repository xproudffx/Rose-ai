package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.AssistantRoutineEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RoutineDao {
    @Query("SELECT * FROM assistant_routines ORDER BY id ASC")
    fun getAllRoutines(): Flow<List<AssistantRoutineEntity>>

    @Query("SELECT * FROM assistant_routines WHERE isEnabled = 1")
    suspend fun getEnabledRoutines(): List<AssistantRoutineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: AssistantRoutineEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertRoutines(routines: List<AssistantRoutineEntity>)

    @Update
    suspend fun updateRoutine(routine: AssistantRoutineEntity)

    @Query("DELETE FROM assistant_routines WHERE id = :id")
    suspend fun deleteRoutineById(id: Long)
}
