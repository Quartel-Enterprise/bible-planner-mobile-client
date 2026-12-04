package com.quare.bibleplanner.core.utils.version

object VersionComparator : Comparator<String> {
    override fun compare(
        v1: String,
        v2: String,
    ): Int {
        val v1Parts = parseVersion(v1)
        val v2Parts = parseVersion(v2)
        val length = maxOf(v1Parts.size, v2Parts.size)

        for (i in 0 until length) {
            val comparison = v1Parts.getOrElse(i) { 0 }.compareTo(v2Parts.getOrElse(i) { 0 })
            if (comparison != 0) return comparison
        }
        // Why: "2.15.1-beta-1" comes before the 2.15.1 it leads to, so a beta is still offered its stable version.
        return isPreRelease(v2).compareTo(isPreRelease(v1))
    }

    private fun isPreRelease(version: String): Boolean = '-' in version

    private fun parseVersion(version: String): List<Int> {
        // Why: a beta build is named "2.15.1-beta-1", and it is version 2.15.1, not 2.15.0.
        val parts = version
            .substringBefore('-')
            .substringBefore('+')
            .split(".")
            .map { it.toIntOrNull() ?: 0 }
        val maxLength = parts.size.coerceAtLeast(3)
        return List(maxLength) { i -> parts.getOrElse(i) { 0 } }
    }
}
