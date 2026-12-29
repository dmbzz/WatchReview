package com.watchreview.app

import android.app.Application
import com.watchreview.app.data.DiagramCache
import com.watchreview.app.data.QuestionRepository
import com.watchreview.app.ui.RichMathFormatter

class WatchReviewApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val appCtx = this
        Thread({
            runCatching {
                val subjects = QuestionRepository.ensureLoaded(appCtx)
                RichMathFormatter.prewarmAll(appCtx, subjects)
                val diagrams = subjects.flatMap { it.questions }
                    .mapNotNull { it.diagramAsset }
                    .distinct()
                DiagramCache.prewarm(appCtx, diagrams)
            }
        }, "WatchReviewPrewarm").apply {
            priority = Thread.MIN_PRIORITY
            start()
        }
    }
}
