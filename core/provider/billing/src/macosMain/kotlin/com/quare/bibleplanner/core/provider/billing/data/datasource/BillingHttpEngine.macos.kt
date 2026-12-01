package com.quare.bibleplanner.core.provider.billing.data.datasource

import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin

internal actual fun createBillingHttpEngine(): HttpClientEngine = Darwin.create()
