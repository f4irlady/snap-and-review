package com.zhengxu.snapreview

import android.app.Application
import com.zhengxu.snapreview.di.AppContainer

class SnapReviewApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
