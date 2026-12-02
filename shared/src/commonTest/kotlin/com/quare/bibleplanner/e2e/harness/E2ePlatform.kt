package com.quare.bibleplanner.e2e.harness

// Why: each target draws the app its own way, so the flows here hand E2eApp the platform of the target they run on.
internal expect val e2ePlatform: E2ePlatform
