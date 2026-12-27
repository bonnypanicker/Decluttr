package com.tool.decluttr

import android.app.Application
import android.content.Context
import android.os.Looper
import android.os.MessageQueue
import android.util.Log
import android.view.Choreographer
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.tool.decluttr.data.local.DecluttrDatabase
import com.tool.decluttr.domain.repository.AppRepository
import com.tool.decluttr.domain.usecase.IconCacheManager
import com.tool.decluttr.presentation.util.AppIconFetcher
import com.tool.decluttr.presentation.util.AppIconKeyer
import com.tool.decluttr.presentation.util.GuestSession
import com.tool.decluttr.presentation.util.ThemePreferences
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import javax.inject.Inject

@HiltAndroidApp
class DecluttrApp : Application(), ImageLoaderFactory {

    @Inject
    lateinit var iconCacheManager: IconCacheManager

    @Inject
    lateinit var appRepository: AppRepository
    
    @Inject
    lateinit var database: DecluttrDatabase

    override fun onCreate() {
        startLogWriter()
        appendStartupLog(this, "Application onCreate start")
        // Apply theme immediately to prevent light mode flashes if system is light
        ThemePreferences.applyTheme(this)
        appendStartupLog(this, "Theme applied")

        // Room keeps its first open off the main thread; it is the only disk work
        // needed before the first query.
        logScope.launch {
            runCatching { database.openHelper.readableDatabase }
        }

        val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            appendStartupLog(this, "Uncaught exception on ${thread.name}", throwable)
            recordExceptionIfAvailable(this, throwable)
            previousHandler?.uncaughtException(thread, throwable)
        }
        super.onCreate()
        appendStartupLog(this, "Singleton graph injected")

        // Once a real account signs in, drop any lingering guest-mode flag so a later
        // sign-out returns the user to onboarding instead of silently re-entering as
        // guest. It needs FirebaseAuth, whose first use loads the persisted user from
        // disk on the calling thread, so it waits for the first frame - by then
        // MainActivity has already asked Auth who is signed in.
        Choreographer.getInstance().postFrameCallback { registerGuestFlagReconciliation() }

        // Startup stays free of WebView/Chromium work: MainActivity creates the
        // onboarding destination only after it has chosen it. Existing signed-in and
        // guest sessions opt into telemetry once the first frame is idle.
        Looper.myQueue().addIdleHandler(object : MessageQueue.IdleHandler {
            override fun queueIdle(): Boolean {
                val hasSignedInUser = if (FirebaseApp.getApps(this@DecluttrApp).isNotEmpty()) {
                    runCatching { FirebaseAuth.getInstance().currentUser != null }
                        .getOrDefault(false)
                } else {
                    false
                }
                val hasExistingSession = hasSignedInUser || GuestSession.isGuest(this@DecluttrApp)
                if (hasExistingSession) {
                    runCatching {
                        FirebaseCrashlytics.getInstance().setCrashlyticsCollectionEnabled(true)
                        FirebaseAnalytics.getInstance(this@DecluttrApp)
                            .setAnalyticsCollectionEnabled(true)
                    }
                }
                return false // Run only once
            }
        })

        appendStartupLog(this, "Application onCreate complete")
    }

    /**
     * Registers after the first frame: FirebaseAuth's first use is the expensive part,
     * and by this point MainActivity has already paid for it to choose a start
     * destination, so registering here is a map lookup rather than startup work.
     */
    private fun registerGuestFlagReconciliation() {
        if (FirebaseApp.getApps(this).isEmpty()) return
        runCatching {
            FirebaseAuth.getInstance().addAuthStateListener { auth ->
                if (auth.currentUser != null && GuestSession.isGuest(this)) {
                    GuestSession.clear(this)
                }
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        appendStartupLog(this, "newImageLoader invoked")
        return ImageLoader.Builder(this)
            .components {
                add(AppIconFetcher.Factory(this@DecluttrApp, iconCacheManager, appRepository))
                add(AppIconKeyer())
            }
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .build()
    }

    companion object {
        private const val STARTUP_LOG_TAG = "DecluttrStartup"
        private const val STARTUP_LOG_FILE = "startup_debug.log"
        
        private val logChannel = Channel<Pair<Context, String>>(Channel.UNLIMITED)
        private val logScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun startLogWriter() {
            logScope.launch {
                for (log in logChannel) {
                    runCatching {
                        File(log.first.cacheDir, STARTUP_LOG_FILE).appendText(log.second)
                    }
                }
            }
        }

        fun appendStartupLog(context: Context, message: String, throwable: Throwable? = null) {
            val body = buildString {
                append(System.currentTimeMillis())
                append(" | ")
                append(message)
                if (throwable != null) {
                    append('\n')
                    append(throwable.stackTraceToStringSafe())
                }
                append('\n')
            }
            logChannel.trySend(context.applicationContext to body)
            
            if (throwable == null) {
                Log.d(STARTUP_LOG_TAG, message)
            } else {
                Log.e(STARTUP_LOG_TAG, message, throwable)
            }
        }

        fun recordExceptionIfAvailable(context: Context, throwable: Throwable) {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                runCatching { FirebaseCrashlytics.getInstance().recordException(throwable) }
            }
        }

        private fun Throwable.stackTraceToStringSafe(): String {
            return StringWriter().also { writer ->
                printStackTrace(PrintWriter(writer))
            }.toString()
        }
    }
}
