package com.erickshaw.batteryopt

import android.app.Application
import com.erickshaw.batteryopt.data.BatteryStore

class ERickshawApp : Application() {
    lateinit var store: BatteryStore
        private set

    override fun onCreate() {
        super.onCreate()
        store = BatteryStore(this)
    }
}
