package com.felishash.app

import android.app.Application
import com.felishash.app.engine.HashcatRepository

class FelisHashApp : Application() {
    lateinit var repository: HashcatRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = HashcatRepository(this)
    }
}
