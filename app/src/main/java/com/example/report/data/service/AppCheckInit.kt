package com.example.report.data.service

import android.content.Context
import android.content.Intent
import android.util.Log

private const val TAG = "AppCheckInit"

fun configureAppCheck(context: Context, intent: Intent?) {
    // معطّل لبناء APK المحلي/الداخلي دون الحاجة لمكتبات Firebase App Check
    Log.d(TAG, "App Check skipped for standalone APK build (pkg=${context.packageName}, hasIntent=${intent != null}).")
}
