package com.zhengxu.snapreview.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EntryDao {

    @Insert
    suspend fun insert(entry: Entry): Long

    @Update
    suspend fun update(entry: Entry)

    @Delete
    suspend fun delete(entry: Entry)

    @Query("SELECT * FROM entries ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE status = :status ORDER BY createdAt DESC")
    fun observeByStatus(status: String): Flow<List<Entry>>

    @Query(
        "SELECT * FROM entries WHERE status = 'ACTIVE' AND dueAt IS NOT NULL AND dueAt <= :now " +
            "ORDER BY dueAt ASC"
    )
    fun observeDue(now: Long): Flow<List<Entry>>

    @Query("SELECT * FROM entries WHERE id = :id")
    suspend fun findById(id: Long): Entry?

    @Query("SELECT * FROM entries WHERE id = :id")
    fun observeById(id: Long): Flow<Entry?>

    @Query("SELECT * FROM entries ORDER BY createdAt DESC")
    suspend fun getAll(): List<Entry>

    @Query("SELECT * FROM entries WHERE id IN (:ids)")
    suspend fun findAllByIds(ids: List<Long>): List<Entry>

    @Query(
        "SELECT * FROM entries " +
            "WHERE (:course IS NULL OR course = :course) " +
            "AND (:errorType IS NULL OR errorType = :errorType) " +
            "AND (:keyword IS NULL OR text LIKE '%' || :keyword || '%' OR note LIKE '%' || :keyword || '%') " +
            "ORDER BY createdAt DESC LIMIT :limit"
    )
    suspend fun search(course: String?, errorType: String?, keyword: String?, limit: Int): List<Entry>

    @Query("SELECT errorType AS label, COUNT(*) AS count FROM entries GROUP BY errorType")
    suspend fun countByErrorType(): List<CountRow>

    @Query(
        "SELECT course AS label, COUNT(*) AS count FROM entries GROUP BY course ORDER BY count DESC"
    )
    suspend fun countByCourse(): List<CountRow>

    @Query("SELECT COUNT(*) FROM entries")
    suspend fun totalCount(): Int

    @Query("SELECT COUNT(*) FROM entries WHERE createdAt >= :since")
    suspend fun countSince(since: Long): Int

    @Query("SELECT COUNT(*) FROM entries WHERE status = 'ACTIVE' AND dueAt IS NOT NULL AND dueAt <= :now")
    suspend fun countDue(now: Long): Int
}
