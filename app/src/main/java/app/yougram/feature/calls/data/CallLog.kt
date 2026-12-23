package app.yougram.feature.calls.data

import android.util.Log
import app.yougram.BuildConfig

/** Диагностика только в debug. Ничего не сохраняем в общие файлы пользователя. */
internal object CallLog {
    fun d(tag: String, msg: String) {
        if (BuildConfig.DEBUG) Log.d(tag, msg)
    }

    fun e(tag: String, msg: String, t: Throwable? = null) {
        if (BuildConfig.DEBUG) Log.e(tag, msg, t)
    }
}
