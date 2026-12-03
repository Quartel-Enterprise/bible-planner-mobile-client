package com.quare.bibleplanner.core.utils

// Why: the JVM target only runs tests and tools, never a shipped build, so it always uses the sandbox keys.
fun isDebugBuild(): Boolean = true
