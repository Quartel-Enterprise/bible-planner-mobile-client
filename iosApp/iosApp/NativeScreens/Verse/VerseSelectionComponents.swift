import Shared
import SwiftUI

/// The highlight colors: the presets (the last ones locked for free users), the user's custom colors and the button
/// that opens the custom color picker. Tapping the color already on the selection removes it, so that one is checked.
struct HighlightPaletteView: View {
    private let swatchSize: CGFloat = 34
    private let spacing: CGFloat = 9

    let state: VerseSelectionUiState
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void

    var body: some View {
        LazyVGrid(columns: [GridItem(.adaptive(minimum: swatchSize), spacing: spacing)], spacing: spacing) {
            ForEach(PresetHighlightColor.entries, id: \.self) { preset in
                presetSwatch(preset)
            }
            ForEach(state.customColors, id: \.key) { custom in
                customSwatch(custom)
            }
            customColorButton
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 10)
        .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
    }

    private func isActive(_ color: any HighlightColor) -> Bool {
        state.activeColor?.key == color.key
    }

    private func presetSwatch(_ preset: PresetHighlightColor) -> some View {
        let color = HighlightColorPreset(preset: preset)
        let isLocked = preset.requiresPro && !state.isProUser
        let name = strings.presetName(preset)
        return Button {
            if isLocked {
                onEvent(VerseSelectionUiEventOnLockedColorClick.shared)
            } else {
                onEvent(VerseSelectionUiEventOnHighlightColorClick(color: color))
            }
        } label: {
            ZStack {
                Circle()
                    .fill(ReadHighlight.swatch(color))
                    .opacity(isLocked ? 0.42 : 1)
                if isLocked {
                    Image(systemName: "lock.fill")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(Color.black.opacity(0.6))
                } else if isActive(color) {
                    Image(systemName: "checkmark")
                        .font(.system(size: 15, weight: .bold))
                        .foregroundStyle(Color.black.opacity(0.75))
                }
            }
            .frame(width: swatchSize, height: swatchSize)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(isLocked ? "\(name), \(strings.text("pro_only"))" : name)
        .accessibilityAddTraits(isActive(color) ? .isSelected : [])
    }

    /// A tap applies it and a long press asks to remove it from the palette, as the hint under the colors says.
    private func customSwatch(_ custom: HighlightColorCustom) -> some View {
        ZStack {
            Circle()
                .fill(ReadHighlight.swatch(custom))
            if isActive(custom) {
                Image(systemName: "checkmark")
                    .font(.system(size: 15, weight: .bold))
                    .foregroundStyle(Color.black.opacity(0.75))
            }
        }
        .frame(width: swatchSize, height: swatchSize)
        .contentShape(Circle())
        .onTapGesture {
            onEvent(VerseSelectionUiEventOnHighlightColorClick(color: custom))
        }
        .onLongPressGesture {
            onEvent(VerseSelectionUiEventOnCustomColorLongClick(color: custom))
        }
        .accessibilityElement()
        .accessibilityLabel(strings.text("custom_color"))
        .accessibilityAddTraits(.isButton)
        .accessibilityAddTraits(isActive(custom) ? .isSelected : [])
        .accessibilityAction {
            onEvent(VerseSelectionUiEventOnHighlightColorClick(color: custom))
        }
        .accessibilityAction(named: Text(strings.text("remove_custom_color"))) {
            onEvent(VerseSelectionUiEventOnCustomColorLongClick(color: custom))
        }
    }

    private var customColorButton: some View {
        let isLocked = !state.isProUser
        let label = strings.text("custom_color")
        return Button {
            onEvent(VerseSelectionUiEventOnCustomColorPickerOpen.shared)
        } label: {
            ZStack(alignment: .bottomTrailing) {
                ZStack {
                    Circle()
                        .fill(AngularGradient(colors: isLocked ? Self.lockedRainbow : Self.rainbow, center: .center))
                    Circle()
                        .strokeBorder(Color.white.opacity(0.35), lineWidth: 1.5)
                    Image(systemName: "paintpalette")
                        .font(.system(size: 15, weight: .semibold))
                        .foregroundStyle(.white)
                }
                .opacity(isLocked ? 0.75 : 1)
                if isLocked {
                    Image(systemName: "lock.fill")
                        .font(.system(size: 8, weight: .bold))
                        .foregroundStyle(Color.accentColor)
                        .frame(width: 16, height: 16)
                        .background(Circle().fill(Color(uiColor: .systemBackground)))
                        .offset(x: 2, y: 2)
                }
            }
            .frame(width: swatchSize, height: swatchSize)
            .contentShape(Circle())
        }
        .buttonStyle(.plain)
        .accessibilityLabel(isLocked ? "\(label), \(strings.text("pro_only"))" : label)
    }

    private static let rainbow: [Color] = [
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_6B6B)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_D166)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF6B_CB77)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF4D_96FF)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFB3_88F5)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFEC_6FA8)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_6B6B)),
    ]

    private static let lockedRainbow: [Color] = [
        Color(kotlinArgb: Int32(bitPattern: 0xFF8F_7F7F)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFA0_9479)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF7F_9B83)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF7B_8AA8)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF8F_83A3)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFA4_849A)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF8F_7F7F)),
    ]
}

/// Mixes a custom highlight color from a hue and a lightness; the saturation is fixed so every mix stays legible
/// behind verse text.
struct CustomHighlightColorPicker: View {
    private static let minLightness = 30
    private static let maxLightness = 85
    /// The lightness track runs past the range, so its light end doesn't look washed out at the thumb.
    private static let lightnessTrackEnd = 88
    private let previewSize: CGFloat = 46

    let picker: CustomColorUiModel
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void

    var body: some View {
        let hue = Int(picker.hue)
        let lightness = Int(picker.lightness)
        VStack(spacing: 12) {
            HStack(spacing: 14) {
                Circle()
                    .fill(ReadHighlight.customSwatch(hue: hue, lightness: lightness))
                    .overlay(Circle().strokeBorder(Color.black.opacity(0.12), lineWidth: 2))
                    .frame(width: previewSize, height: previewSize)
                    .accessibilityHidden(true)
                VStack(spacing: 12) {
                    GradientSlider(
                        value: hue,
                        range: 0...360,
                        colors: Self.hueStops,
                        label: strings.text("hue")
                    ) { newHue in
                        change(hue: newHue, lightness: lightness)
                    }
                    GradientSlider(
                        value: lightness,
                        range: Self.minLightness...Self.maxLightness,
                        colors: [
                            ReadHighlight.customSwatch(hue: hue, lightness: Self.minLightness),
                            ReadHighlight.customSwatch(hue: hue, lightness: Self.lightnessTrackEnd),
                        ],
                        label: strings.text("lightness")
                    ) { newLightness in
                        change(hue: hue, lightness: newLightness)
                    }
                }
            }
            HStack(spacing: 8) {
                Button {
                    onEvent(VerseSelectionUiEventOnCustomColorCancelClick.shared)
                } label: {
                    Text(strings.text("cancel"))
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.bordered)
                Button {
                    onEvent(VerseSelectionUiEventOnCustomColorApplyClick.shared)
                } label: {
                    Text(strings.text("apply_color"))
                        .fontWeight(.semibold)
                        .frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
            }
            .controlSize(.large)
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 14)
        .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 16))
    }

    private func change(hue: Int, lightness: Int) {
        onEvent(VerseSelectionUiEventOnCustomColorChange(hue: Int32(hue), lightness: Int32(lightness)))
    }

    /// The hue track's colors, shared with the share card's custom color.
    static let hueStops: [Color] = [
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_5555)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_FF55)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF55_FF55)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF55_FFFF)),
        Color(kotlinArgb: Int32(bitPattern: 0xFF55_55FF)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_55FF)),
        Color(kotlinArgb: Int32(bitPattern: 0xFFFF_5555)),
    ]
}

/// A slider over a gradient track, for a value the track's colors show better than a plain bar does.
struct GradientSlider: View {
    private let thumbSize: CGFloat = 26
    private let trackHeight: CGFloat = 12

    let value: Int
    let range: ClosedRange<Int>
    let colors: [Color]
    let label: String
    let onChange: (Int) -> Void

    var body: some View {
        GeometryReader { proxy in
            let travel = max(proxy.size.width - thumbSize, 1)
            ZStack(alignment: .leading) {
                Capsule()
                    .fill(LinearGradient(colors: colors, startPoint: .leading, endPoint: .trailing))
                    .frame(height: trackHeight)
                Circle()
                    .fill(Color.white)
                    .shadow(color: .black.opacity(0.25), radius: 2, y: 1)
                    .frame(width: thumbSize, height: thumbSize)
                    .offset(x: fraction * travel)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { gesture in
                        let position = min(max((gesture.location.x - thumbSize / 2) / travel, 0), 1)
                        let span = Double(range.upperBound - range.lowerBound)
                        let newValue = range.lowerBound + Int((Double(position) * span).rounded())
                        if newValue != value {
                            onChange(newValue)
                        }
                    }
            )
        }
        .frame(height: thumbSize)
        .accessibilityElement()
        .accessibilityLabel(label)
        .accessibilityValue("\(value)")
        .accessibilityAdjustableAction { direction in
            let step = max((range.upperBound - range.lowerBound) / 20, 1)
            switch direction {
            case .increment: onChange(min(value + step, range.upperBound))
            case .decrement: onChange(max(value - step, range.lowerBound))
            @unknown default: break
            }
        }
    }

    private var fraction: CGFloat {
        let span = range.upperBound - range.lowerBound
        guard span > 0 else { return 0 }
        return CGFloat(value - range.lowerBound) / CGFloat(span)
    }
}

/// Save, note, share and copy, each a tile with its symbol over its name; save and note show when they are on.
struct SelectionActionsRow: View {
    let state: VerseSelectionUiState
    let strings: VerseText
    let onEvent: (any VerseSelectionUiEvent) -> Void

    var body: some View {
        let hasNote = state.note != nil
        HStack(spacing: 8) {
            SelectionActionTile(
                systemImage: state.isSelectionSaved ? "bookmark.fill" : "bookmark",
                title: strings.text(state.isSelectionSaved ? "saved_verses" : "save_verses"),
                isActive: state.isSelectionSaved
            ) {
                onEvent(VerseSelectionUiEventOnToggleSavedClick.shared)
            }
            SelectionActionTile(
                systemImage: hasNote ? "note.text" : "square.and.pencil",
                title: strings.text(hasNote ? "view_note" : "add_note"),
                isActive: hasNote
            ) {
                onEvent(VerseSelectionUiEventOnNoteClick.shared)
            }
            SelectionActionTile(systemImage: "square.and.arrow.up", title: strings.text("share"), isActive: false) {
                onEvent(VerseSelectionUiEventOnShareClick.shared)
            }
            SelectionActionTile(systemImage: "doc.on.doc", title: strings.text("copy"), isActive: false) {
                onEvent(VerseSelectionUiEventOnCopyClick.shared)
            }
        }
    }
}

private struct SelectionActionTile: View {
    private let minHeight: CGFloat = 56

    let systemImage: String
    let title: String
    let isActive: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 4) {
                Image(systemName: systemImage)
                    .font(.system(size: 18, weight: .medium))
                    .accessibilityHidden(true)
                Text(title)
                    .font(.caption2)
                    .lineLimit(2)
                    .multilineTextAlignment(.center)
            }
            .foregroundStyle(isActive ? Color.accentColor : Color.primary)
            .padding(.vertical, 8)
            .frame(maxWidth: .infinity, minHeight: minHeight)
            .background(Color(uiColor: .secondarySystemBackground), in: RoundedRectangle(cornerRadius: 14))
            .contentShape(RoundedRectangle(cornerRadius: 14))
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isActive ? .isSelected : [])
    }
}
