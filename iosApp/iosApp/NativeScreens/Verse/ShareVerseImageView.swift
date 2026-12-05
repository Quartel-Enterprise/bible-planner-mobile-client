import Shared
import SwiftUI

/// The share image composer: the card's preview over its toggles, fonts, backgrounds and the share and save actions,
/// or beside them on a wide sheet. Reads the in-app language once: the sheet covers the screen, so the app language
/// screen can't open while it shows.
struct ShareVerseImageView: View {
    private static let wideCardSlotWidth: CGFloat = 300
    private static let wideMinWidth: CGFloat = 640

    @Bindable var model: ShareVerseImageScreenModel
    /// Closes the composer once, however many times it is asked.
    let onClose: () -> Void
    @State private var localization = NativeLocalization.current()
    @Environment(\.displayScale) private var displayScale

    var body: some View {
        let strings = VerseText(localization: localization)
        NavigationStack {
            Group {
                if let state = model.state {
                    ViewThatFits(in: .horizontal) {
                        wideContent(state, strings: strings)
                            .frame(minWidth: Self.wideMinWidth)
                        narrowContent(state, strings: strings)
                    }
                } else {
                    SkeletonPage(
                        label: strings.text("loading"),
                        maxWidth: 420,
                        spacing: 16,
                        hasGroupedBackground: false
                    ) {
                        SkeletonBlock(height: 380, cornerRadius: 20)
                        SkeletonBlock(height: 44)
                        SkeletonBlock(height: 44)
                    }
                }
            }
            .navigationTitle(strings.text("share_verse_image_title"))
            .inlineNavigationTitle()
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button(action: onClose) {
                        Image(systemName: "xmark")
                    }
                    .accessibilityLabel(strings.text("close"))
                }
            }
        }
        .overlay(alignment: .bottom) {
            if let message = model.message {
                Text(strings.text(message.rawValue))
                    .font(.subheadline.weight(.medium))
                    .padding(.horizontal, 16)
                    .padding(.vertical, 10)
                    .background(.regularMaterial, in: Capsule())
                    .padding(.bottom, 24)
                    .transition(.move(edge: .bottom).combined(with: .opacity))
            }
        }
        .animation(.default, value: model.message)
        .sheet(isPresented: $model.isPhotoPickerShown) {
            PhotoLibraryPicker(onFinish: model.receiveLibraryPhoto)
                .ignoresSafeArea()
        }
        .environment(\.locale, localization.locale)
    }

    private func narrowContent(_ state: ShareVerseUiState, strings: VerseText) -> some View {
        ScrollView {
            VStack(spacing: 16) {
                card(state, strings: strings)
                CardTogglesRow(state: state, strings: strings, onEvent: model.send)
                FontPicker(state: state, fontPostScriptNames: model.fontPostScriptNames, strings: strings) {
                    model.send($0)
                }
                BackgroundPicker(state: state, photo: model.photo, strings: strings, onEvent: model.send)
                actionsRow(strings: strings)
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
        }
    }

    /// The card keeps its width on a wide sheet; only the controls grow, as on the Compose dialog.
    private func wideContent(_ state: ShareVerseUiState, strings: VerseText) -> some View {
        HStack(alignment: .top, spacing: 20) {
            card(state, strings: strings)
                .frame(width: Self.wideCardSlotWidth)
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(state.reference)
                            .font(.headline)
                        Text(state.versionAbbreviation)
                            .font(.footnote)
                            .foregroundStyle(.secondary)
                    }
                    CardTogglesRow(state: state, strings: strings, onEvent: model.send)
                    FontPicker(state: state, fontPostScriptNames: model.fontPostScriptNames, strings: strings) {
                        model.send($0)
                    }
                    BackgroundPicker(state: state, photo: model.photo, strings: strings, onEvent: model.send)
                    actionsRow(strings: strings)
                        .padding(.top, 2)
                }
            }
        }
        .padding(18)
    }

    private func card(_ state: ShareVerseUiState, strings: VerseText) -> some View {
        ShareCardView(
            state: state,
            photo: model.photo,
            logo: model.logo,
            fontPostScriptName: model.fontPostScriptNames[state.font.name],
            strings: strings
        )
        .accessibilityElement(children: .combine)
    }

    private func actionsRow(strings: VerseText) -> some View {
        HStack(spacing: 8) {
            Button {
                model.capture(scale: displayScale, strings: strings) { ShareVerseUiEventOnShareImageReady(imageBytes: $0) }
            } label: {
                Label(strings.text("share"), systemImage: "square.and.arrow.up")
                    .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .buttonBorderShape(.capsule)
            // The Mac can't save the image yet: the shared save always fails there, so the button stays out.
            #if os(iOS)
            Button {
                model.capture(scale: displayScale, strings: strings) { ShareVerseUiEventOnDownloadImageReady(imageBytes: $0) }
            } label: {
                Image(systemName: "arrow.down.to.line")
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.circle)
            .accessibilityLabel(strings.text("share_download"))
            #endif
        }
        .controlSize(.large)
        .disabled(!model.isCaptureReady)
    }
}

/// The streak and watermark toggles; the streak shows only once there is one to add.
private struct CardTogglesRow: View {
    let state: ShareVerseUiState
    let strings: VerseText
    let onEvent: (any ShareVerseUiEvent) -> Void

    var body: some View {
        HStack(spacing: 8) {
            if state.streakDays > 0 {
                toggle(
                    strings.text(state.isStreakShown ? "share_remove_streak" : "share_add_streak"),
                    systemImage: "flame.fill"
                ) {
                    onEvent(ShareVerseUiEventOnStreakToggleClick.shared)
                }
            }
            toggle(
                strings.text(state.isWatermarkShown ? "share_remove_watermark" : "share_show_watermark"),
                systemImage: watermarkSymbol
            ) {
                onEvent(ShareVerseUiEventOnWatermarkToggleClick.shared)
            }
        }
        .frame(maxWidth: .infinity)
    }

    private var watermarkSymbol: String {
        if !state.isProUser { return "lock.fill" }
        return state.isWatermarkShown ? "eye.slash" : "eye"
    }

    private func toggle(_ title: String, systemImage: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Label(title, systemImage: systemImage)
                .font(.subheadline)
        }
        .buttonStyle(.bordered)
        .buttonBorderShape(.capsule)
        .controlSize(.small)
    }
}

/// The card's fonts, each tile previewing its own font.
private struct FontPicker: View {
    private let tileSize: CGFloat = 42

    let state: ShareVerseUiState
    let fontPostScriptNames: [String: String]
    let strings: VerseText
    let onEvent: (any ShareVerseUiEvent) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: strings.text("share_typography"))
            HStack(spacing: 8) {
                ForEach(NativeShareCard.shared.fonts, id: \.name) { font in
                    let isSelected = font.name == state.font.name
                    Button {
                        onEvent(ShareVerseUiEventOnFontClick(font: font))
                    } label: {
                        Text(verbatim: "Aa")
                            .font(preview(font.name))
                            .foregroundStyle(.primary)
                            .frame(width: tileSize, height: tileSize)
                            .background(
                                isSelected ? Color.primary.opacity(0.14) : Color(uiColor: .secondarySystemBackground),
                                in: RoundedRectangle(cornerRadius: 10)
                            )
                            .overlay {
                                if isSelected {
                                    RoundedRectangle(cornerRadius: 10).strokeBorder(Color.primary.opacity(0.5), lineWidth: 1.5)
                                }
                            }
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(
                        strings.format("share_font_name", ShareCardFontKind(rawValue: font.name)?.displayName ?? font.name)
                    )
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }

    private func preview(_ fontName: String) -> Font {
        guard let postScriptName = fontPostScriptNames[fontName] else { return .system(size: 17, design: .serif) }
        return .custom(postScriptName, fixedSize: 17)
    }
}

/// The preset backgrounds, then the Pro custom color and photo, and the custom color's sliders while open.
private struct BackgroundPicker: View {
    private let swatchSize: CGFloat = 32

    let state: ShareVerseUiState
    let photo: PlatformImage?
    let strings: VerseText
    let onEvent: (any ShareVerseUiEvent) -> Void

    var body: some View {
        let background = state.background
        let isLocked = !state.isProUser
        VStack(alignment: .leading, spacing: 8) {
            SectionLabel(text: strings.text("share_background"))
            LazyVGrid(columns: [GridItem(.adaptive(minimum: swatchSize, maximum: swatchSize), spacing: 8)], spacing: 8) {
                ForEach(ShareCardBackground.entries, id: \.self) { entry in
                    let preset = ShareCardBackgroundUiModelPreset(background: entry)
                    let colors = NativeShareCard.shared.getColors(background: preset)
                    let isSelected = (background as? ShareCardBackgroundUiModelPreset)?.background == entry
                    swatch(isSelected: isSelected) {
                        onEvent(ShareVerseUiEventOnBackgroundClick(background: entry))
                    } content: {
                        LinearGradient(
                            colors: [Color(kotlinArgb: colors.startArgb), Color(kotlinArgb: colors.endArgb)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    }
                    .accessibilityLabel(strings.text("share_background_\(entry.name.lowercased())"))
                    .accessibilityAddTraits(isSelected ? .isSelected : [])
                }
                lockableSwatch(
                    label: strings.text("custom_color"),
                    isSelected: background is ShareCardBackgroundUiModelCustom,
                    isLocked: isLocked
                ) {
                    onEvent(ShareVerseUiEventOnCustomColorClick.shared)
                } content: {
                    AngularGradient(colors: CustomHighlightColorPicker.hueStops, center: .center)
                }
                lockableSwatch(
                    label: strings.text("share_photo_background"),
                    isSelected: background is ShareCardBackgroundUiModelPhoto,
                    isLocked: isLocked
                ) {
                    onEvent(ShareVerseUiEventOnPhotoBackgroundClick.shared)
                } content: {
                    photoSwatch(isPhoto: background is ShareCardBackgroundUiModelPhoto)
                }
            }
            if state.isColorPickerOpen {
                CustomCardColorPanel(color: state.customColor, strings: strings, onEvent: onEvent)
            }
        }
    }

    @ViewBuilder
    private func photoSwatch(isPhoto: Bool) -> some View {
        if isPhoto, let photo {
            Color.clear.overlay {
                Image(platformImage: photo)
                    .resizable()
                    .scaledToFill()
            }
        } else {
            ZStack {
                Circle()
                    .inset(by: 1)
                    .stroke(Color.secondary, style: StrokeStyle(lineWidth: 1.5, dash: [6, 5]))
                Image(systemName: "photo.badge.plus")
                    .font(.system(size: 14))
                    .foregroundStyle(.secondary)
            }
        }
    }

    private func lockableSwatch<Content: View>(
        label: String,
        isSelected: Bool,
        isLocked: Bool,
        action: @escaping () -> Void,
        @ViewBuilder content: () -> Content
    ) -> some View {
        swatch(isSelected: isSelected, action: action) {
            ZStack {
                content()
                if isLocked {
                    Color.black.opacity(0.45)
                    Image(systemName: "lock.fill")
                        .font(.system(size: 11))
                        .foregroundStyle(.white)
                }
            }
        }
        .accessibilityLabel(isLocked ? "\(label), \(strings.text("pro_only"))" : label)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func swatch<Content: View>(
        isSelected: Bool,
        action: @escaping () -> Void,
        @ViewBuilder content: () -> Content
    ) -> some View {
        // The selected swatch shrinks inside its ring, so the page shows between them: a ring drawn over the swatch
        // itself would vanish on a swatch of the label color (Midnight in light mode, Parchment in dark mode).
        let swatchInset: CGFloat = isSelected ? 4 : 0
        return Button(action: action) {
            content()
                .frame(width: swatchSize - swatchInset * 2, height: swatchSize - swatchInset * 2)
                .clipShape(Circle())
                .frame(width: swatchSize, height: swatchSize)
                .overlay {
                    if isSelected {
                        Circle().strokeBorder(Color.primary, lineWidth: 2)
                    }
                }
                .contentShape(Circle())
        }
        .buttonStyle(.plain)
    }
}

/// The custom card color's hue and lightness, with a swatch of the mix.
private struct CustomCardColorPanel: View {
    private let swatchSize: CGFloat = 32

    let color: ShareCardCustomColor
    let strings: VerseText
    let onEvent: (any ShareVerseUiEvent) -> Void

    var body: some View {
        let hue = Int(color.hue)
        let lightness = Int(color.lightness)
        let minLightness = Int(NativeShareCard.shared.minCustomLightness)
        let maxLightness = Int(NativeShareCard.shared.maxCustomLightness)
        HStack(spacing: 14) {
            Circle()
                .fill(swatch(hue: hue, lightness: lightness))
                .frame(width: swatchSize, height: swatchSize)
                .accessibilityHidden(true)
            VStack(spacing: 12) {
                GradientSlider(
                    value: hue,
                    range: 0...360,
                    colors: CustomHighlightColorPicker.hueStops,
                    label: strings.text("hue")
                ) { newHue in
                    change(hue: newHue, lightness: lightness)
                }
                GradientSlider(
                    value: lightness,
                    range: minLightness...maxLightness,
                    colors: [swatch(hue: hue, lightness: minLightness), swatch(hue: hue, lightness: maxLightness)],
                    label: strings.text("lightness")
                ) { newLightness in
                    change(hue: hue, lightness: newLightness)
                }
            }
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
    }

    private func swatch(hue: Int, lightness: Int) -> Color {
        let color = ShareCardCustomColor(hue: Int32(hue), lightness: Int32(lightness))
        return Color(kotlinArgb: NativeShareCard.shared.getSwatchArgb(color: color))
    }

    private func change(hue: Int, lightness: Int) {
        onEvent(ShareVerseUiEventOnCustomColorChange(hue: Int32(hue), lightness: Int32(lightness)))
    }
}

private struct SectionLabel: View {
    let text: String

    var body: some View {
        Text(text.uppercased())
            .font(.caption2.weight(.semibold))
            .foregroundStyle(.secondary)
            .frame(maxWidth: .infinity, alignment: .leading)
    }
}
