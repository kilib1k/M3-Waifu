package com.m3waifu.app

import android.app.Application
import com.m3waifu.app.data.AppContainer

class WaifuApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
