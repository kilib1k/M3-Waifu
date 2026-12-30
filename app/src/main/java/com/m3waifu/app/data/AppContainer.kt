package com.m3waifu.app.data

import android.content.Context

/** Manual dependency container. One instance lives in [com.m3waifu.app.WaifuApp]. */
class AppContainer(context: Context) {
    val store: SessionStore = SessionStore(context)
    val api: ApiClient = ApiClient(store)
    val repo: HiWaifuRepository = HiWaifuRepository(api, store)
    val ws: WsClient = WsClient(api.http, api)
}
