package com.infinilens

import android.app.Application
import com.infinilens.ai.ModelLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class InfiniLensApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()

        // Load TFLite models in background at startup
        appScope.launch {
            ModelLoader.initialize(applicationContext)
        }
    }

    override fun onTerminate() {
        super.onTerminate()
        ModelLoader.close()
    }
}
