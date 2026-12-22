package com.github.libretube.yolo

import android.content.Context
import com.github.libretube.db.DatabaseHolder
import com.github.libretube.helpers.ImageHelper
import com.github.libretube.repo.UserDataRepositoryHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Everything that reveals what has been watched or searched for. */
object Traces {
    /** @return the message of the first error, or null if everything has been deleted */
    suspend fun wipe(context: Context): String? = withContext(Dispatchers.IO) {
        val database = DatabaseHolder.Database
        // a failing step (e.g. an unreachable sync server) must not prevent the others
        listOf<suspend () -> Unit>(
            { database.watchHistoryDao().deleteAll() },
            { database.watchPositionDao().deleteAll() },
            { database.searchHistoryDao().deleteAll() },
            { UserDataRepositoryHelper.userDataRepository.clearWatchHistory() },
            { YoloStats.clear() },
            { ChannelSpeed.clear() },
            { YoloMediaRepository.instance.clear() },
            { ImageHelper.clearCache() },
            { HomeCache.clear(context) },
            { context.cacheDir.resolve("share_image").deleteRecursively() }
        ).mapNotNull { step ->
            runCatching { step() }.exceptionOrNull()?.let { it.localizedMessage ?: it.toString() }
        }.firstOrNull()
    }
}
