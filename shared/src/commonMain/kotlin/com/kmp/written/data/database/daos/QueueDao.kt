package com.kmp.written.data.database.daos

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import com.kmp.written.data.database.entities.QueueItem
import com.kmp.written.data.database.entities.QueueItemWithDetails
import com.kmp.written.domain.models.ChapterInfoId
import kotlinx.coroutines.flow.Flow

@Dao
abstract class QueueDao {

    @Query("""
        SELECT COUNT(*) 
        FROM queue_items
    """)
    abstract suspend fun count(): Int

    @Transaction
    @Query("""
        SELECT * 
        FROM queue_items 
        ORDER BY position ASC
    """)
    abstract fun observeQueue(): Flow<List<QueueItemWithDetails>>

    @Transaction
    @Query("""
        SELECT * 
        FROM queue_items 
        WHERE position < (
            SELECT position 
            FROM queue_items 
            WHERE isCurrent = 1 
            LIMIT 1
        ) ORDER BY position ASC
     """)
    abstract fun observeHistory(): Flow<List<QueueItemWithDetails>>

    @Transaction
    @Query("""
        SELECT * 
        FROM queue_items 
        WHERE isCurrent = 1 
        LIMIT 1
    """)
    abstract fun peek(): Flow<QueueItemWithDetails?>

    @Query("""
        SELECT position 
        FROM queue_items 
        WHERE isCurrent = 1 
        LIMIT 1
    """)
    abstract suspend fun currentPosition(): Int?

    @Query("""
        SELECT MAX(position) 
        FROM queue_items
    """)
    abstract suspend fun maxPosition(): Int?

    @Query("""
        UPDATE queue_items 
        SET isCurrent = CASE 
        WHEN position = :newPosition 
        THEN 1 ELSE 0 END
    """)
    abstract suspend fun updateCurrentPosition(newPosition: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertQueueItems(items: List<QueueItem>)

    @Query("DELETE FROM queue_items")
    abstract suspend fun clearQueue()

    @Query("""
        DELETE FROM queue_items 
        WHERE chapterId IN (:chapterIds)
    """)
    abstract suspend fun deleteQueueItems(chapterIds: List<ChapterInfoId>)

    @Transaction
    open suspend fun enqueueChapters(chapterIds: List<ChapterInfoId>) {
        val startPos = (maxPosition() ?: -1) + 1
        val isFirstBatch = (startPos == 0)
        val items = chapterIds.mapIndexed { index, chapterId ->
            QueueItem(
                position = startPos + index,
                chapterId = chapterId,
                isCurrent = isFirstBatch && (index == 0)
            )
        }
        insertQueueItems(items)
    }

    @Transaction
    open suspend fun stepNext(): QueueItemWithDetails? {
        val currentPos = currentPosition() ?: return null
        val nextPos = currentPos + 1
        updateCurrentPosition(nextPos)
        return getQueueItemAtPosition(nextPos)
    }

    @Transaction
    open suspend fun stepPrevious(): QueueItemWithDetails? {
        val currentPos = currentPosition() ?: return null
        val prevPos = (currentPos - 1).coerceAtLeast(0)
        updateCurrentPosition(prevPos)
        return getQueueItemAtPosition(prevPos)
    }

    @Transaction
    @Query("""
        SELECT * 
        FROM queue_items 
        WHERE position = :pos 
        LIMIT 1
    """)
    abstract suspend fun getQueueItemAtPosition(pos: Int): QueueItemWithDetails?

    @Query("""
        SELECT position 
        FROM queue_items 
        WHERE chapterId = :chapterId 
        LIMIT 1
    """)
    abstract suspend fun findPosition(chapterId: ChapterInfoId): Int?

    @Transaction
    open suspend fun swapPositions(fromPos: Int, toPos: Int) {
        val itemA = getQueueItemAtPosition(fromPos)?.queueItem ?: return
        val itemB = getQueueItemAtPosition(toPos)?.queueItem ?: return

        deleteQueueItems(listOf(itemA.chapterId, itemB.chapterId))
        insertQueueItems(
            listOf(
                itemA.copy(position = toPos),
                itemB.copy(position = fromPos)
            )
        )
    }
}