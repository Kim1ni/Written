package com.kmp.written.domain.repositories

import com.kmp.written.domain.player.models.PlayerChapter
import kotlinx.coroutines.flow.Flow

interface QueueRepository {

    suspend fun isEmpty(): Boolean

    /**
     * Current index pointer in the queue
     */
    val currentIndex: Flow<Int>

    /**
     * Returns all elements in the queue
     */
    suspend fun observeQueue(): Flow<List<PlayerChapter>>

    /**
     * Returns previously played items in the queue
     */
    suspend fun observeHistory(): Flow<List<PlayerChapter>>

    /**
     * Returns the chapter currently at the front/active index without removing it
     */
    suspend fun peek(): Flow<PlayerChapter?>

    /**
     * Enqueues a single chapter
     */
    suspend fun enqueue(chapter: PlayerChapter)

    /**
     * Enqueues multiple chapters
     */
    suspend fun enqueue(chapters: List<PlayerChapter>)

    /**
     * Advances to the next chapter in the queue if available
     */
    suspend fun stepNext(): PlayerChapter?

    /**
     * Steps back to the previous played chapter in the queue if available
     */
    suspend fun stepPrevious(): PlayerChapter?

    /**
     * Clears all chapters and resets position
     */
    suspend fun dequeue()

    /**
     * Removes specific chapters from the queue
     */
    suspend fun dequeue(chapters: List<PlayerChapter>)

    /**
     * Removes a single chapter from the queue
     */
    suspend fun dequeue(chapter: PlayerChapter)

    /**
     * Updates active position pointer to the given [chapter] in the existing queue
     */
    suspend fun selectQueueItem(chapter: PlayerChapter)

    /**
     * Swaps positions of two queue items
     */
    suspend fun swapItems(fromPosition: Int, toPosition: Int)

}