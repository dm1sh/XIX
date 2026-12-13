package ru.dm1sh.xix.utils

import android.app.Activity
import android.os.Build
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi

/**
 * with back callbacks enabled system doesn't call [Activity.onBackPressed]
 * anymore, so the activity has to ask for it explicitly
 */
fun Activity.dispatchSystemBackToOnBackPressed() {
    if (Build.VERSION.SDK_INT >= 33) {
        BackCallbacks.register(this)
    }
}

@RequiresApi(33)
private object BackCallbacks {

    fun register(activity: Activity) {
        activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                OnBackInvokedCallback { activity.onBackPressed() }
        )
    }
}
