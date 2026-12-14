package com.example.splitsphere

import android.app.Application
import com.example.splitsphere.di.AppContainer
import com.example.splitsphere.di.DefaultAppContainer

class SplitSphereApplication : Application() {
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
