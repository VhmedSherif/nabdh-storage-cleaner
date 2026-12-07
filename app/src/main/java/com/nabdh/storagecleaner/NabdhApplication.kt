package com.nabdh.storagecleaner

import android.app.Application
import com.nabdh.storagecleaner.di.AppContainer

class NabdhApplication : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(applicationContext)
  }
}
