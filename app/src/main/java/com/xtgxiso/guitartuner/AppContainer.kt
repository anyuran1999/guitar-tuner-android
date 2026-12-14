package com.xtgxiso.guitartuner

import android.content.Context
import com.xtgxiso.guitartuner.data.SettingsRepository

/** 轻量依赖容器：全局唯一设置仓库，避免引入 Hilt/Koin 增加包体与复杂度 */
object AppContainer {
    lateinit var settings: SettingsRepository
        private set

    fun init(context: Context) {
        if (!this::settings.isInitialized) {
            settings = SettingsRepository(context)
        }
    }
}
