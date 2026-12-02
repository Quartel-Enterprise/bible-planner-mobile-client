package com.quare.bibleplanner.core.utils

private const val PACKAGED_APP_PATH_PROPERTY = "jpackage.app-path"

fun isDebugBuild(): Boolean = System.getProperty(PACKAGED_APP_PATH_PROPERTY) == null
