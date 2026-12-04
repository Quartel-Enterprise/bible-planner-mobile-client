package com.quare.bibleplanner.feature.releasenotes.domain.utils

import com.quare.bibleplanner.feature.releasenotes.generated.ReleaseNotesBuildKonfig

// Why: a beta build is named "2.15.1-beta-1", and its notes are told under the version it leads to, 2.15.1.
internal val installedVersion: String = ReleaseNotesBuildKonfig.APP_VERSION.substringBefore('-')
