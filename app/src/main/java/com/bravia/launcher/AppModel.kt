package com.bravia.launcher

import android.graphics.drawable.Drawable

data class AppModel(
    val label: String,
    val packageName: String,
    val icon: Drawable,
    val launchIntent: android.content.Intent?
)
