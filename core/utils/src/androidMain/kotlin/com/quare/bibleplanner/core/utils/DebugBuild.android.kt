package com.quare.bibleplanner.core.utils

import android.content.Context
import android.content.pm.ApplicationInfo

fun Context.isDebuggable(): Boolean = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
