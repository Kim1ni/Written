package com.kmp.written.data.impl.repositories

import com.kmp.written.data.database.daos.QueueDao
import com.kmp.written.domain.player.models.PlayerChapter
import com.kmp.written.domain.player.models.toPlayerChapter
import com.kmp.written.domain.repositories.QueueRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class QueueRepositoryImpl(
    private val queueDao: QueueDao
) : QueueRepository {

    override suspend fun isEmpty(): Boolean {
        return queueDao.count() == 0
    }

    override val currentIndex: Flow<Int>
        get() = queueDao.observeQueue().map { list ->
            list.indexOfFirst { it.queueItem.isCurrent }.coerceAtLeast(0)
        }

    override suspend fun observeQueue(): Flow<List<PlayerChapter>> {
        return queueDao.observeQueue().map { list ->
            list.mapNotNull { it.toPlayerChapter() }
        }
    }

    override suspend fun observeHistory(): Flow<List<PlayerChapter>> {
        return queueDao.observeHistory().map { list ->
            list.mapNotNull { it.toPlayerChapter() }
        }
    }

    override suspend fun peek(): Flow<PlayerChapter?> {
        return queueDao.peek().map { it?.toPlayerChapter() }
    }

    override suspend fun enqueue(chapter: PlayerChapter) {
        queueDao.enqueueChapters(listOf(chapter.uid))
    }

    override suspend fun enqueue(chapters: List<PlayerChapter>) {
        queueDao.enqueueChapters(chapters.map { it.uid })
    }

    override suspend fun stepNext(): PlayerChapter? {
        return queueDao.stepNext()?.toPlayerChapter()
    }

    override suspend fun stepPrevious(): PlayerChapter? {
        return queueDao.stepPrevious()?.toPlayerChapter()
    }

    override suspend fun dequeue() {
        queueDao.clearQueue()
    }

    override suspend fun dequeue(chapters: List<PlayerChapter>) {
        queueDao.deleteQueueItems(chapters.map { it.uid })
    }

    override suspend fun dequeue(chapter: PlayerChapter) {
        queueDao.deleteQueueItems(listOf(chapter.uid))
    }

    override suspend fun selectQueueItem(chapter: PlayerChapter) {
        val pos = queueDao.findPosition(chapter.uid) ?: return
        queueDao.updateCurrentPosition(pos)
    }

    override suspend fun swapItems(fromPosition: Int, toPosition: Int) {
        queueDao.swapPositions(fromPosition, toPosition)
    }
}