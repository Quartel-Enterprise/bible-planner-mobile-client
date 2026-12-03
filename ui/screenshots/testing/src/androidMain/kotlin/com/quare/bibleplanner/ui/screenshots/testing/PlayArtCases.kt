package com.quare.bibleplanner.ui.screenshots.testing

private const val LOCALES_PROPERTY = "playArt.locales"
private const val DEVICES_PROPERTY = "playArt.devices"

/** The strip on top of each capture where the art draws Android's status bar (its height in compose.mjs). */
const val STATUS_BAR_HEIGHT_DP = 32

/** Every device and listing language of the screens, as a subclass's `@Parameters` function returns them. */
fun playArtCases(vararg screens: PlayArtScreen): List<Array<Any>> {
    val tags = checkNotNull(System.getProperty(LOCALES_PROPERTY)) {
        "$LOCALES_PROPERTY is not set: configurePlayStoreScreenshots sets it"
    }.split(',')
        .filter { tag -> tag.isNotBlank() }
    // Why: the README's opening image (-PreadmeHero) takes the phone alone; the listing art takes every device.
    val directories = System
        .getProperty(DEVICES_PROPERTY)
        .orEmpty()
        .split(',')
        .filter { directory -> directory.isNotBlank() }
    val devices = PlayArtDevice.entries
        .filter { device -> directories.isEmpty() || device.directory in directories }
    return devices.flatMap { device ->
        tags.flatMap { tag ->
            screens.map { screen ->
                arrayOf<Any>(
                    PlayArtCase(
                        device = device,
                        tag = tag,
                        screen = screen,
                    ),
                )
            }
        }
    }
}
