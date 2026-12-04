import Shared
import SwiftUI

/// The reader appearance sheet: text size, font, the note icon, the reading ruler, the focused verse (wide layouts
/// only) and vertical reading.
struct ReaderAppearanceView: View {
    let model: ReaderAppearanceScreenModel
    @State private var localization = NativeLocalization.current()

    var body: some View {
        let strings = ReaderAppearanceText(localization: localization)
        SheetNavigation(
            title: strings.text("title"),
            doneTitle: strings.text("done"),
            onDone: { model.send(ReaderAppearanceUiEventOnDismiss.shared) }
        ) {
            if let state = model.state {
                ReaderAppearanceForm(state: state, isWide: model.isWide, strings: strings, onEvent: model.send)
            } else {
                ProgressView()
            }
        }
        .environment(\.locale, localization.locale)
        .followingAppLanguage($localization)
    }
}

private struct ReaderAppearanceForm: View {
    let state: ReaderAppearanceUiState
    let isWide: Bool
    let strings: ReaderAppearanceText
    let onEvent: (any ReaderAppearanceUiEvent) -> Void

    /// The size the slider shows while it is dragged, ahead of the saved setting coming back.
    @State private var draggedFontSize: Float?
    @State private var isDraggingFontSize = false
    /// Each font's PostScript name once registered, by `ReaderFont` name, so a tile previews its own font.
    @State private var postScriptNames: [String: String] = [:]

    private var settings: ReaderSettingsModel {
        state.settings
    }

    var body: some View {
        Form {
            textSizeSection
            fontSection
            Section {
                SettingToggle(
                    title: strings.text("note_icon"),
                    description: strings.text("note_icon_description"),
                    systemImage: "note.text",
                    isOn: settings.isNoteIconEnabled,
                    onChange: { onEvent(ReaderAppearanceUiEventOnNoteIconChange(isEnabled: $0)) }
                )
            }
            rulerSection
            if isWide {
                Section {
                    SettingToggle(
                        title: strings.text("focused_verse"),
                        description: strings.text("focused_verse_description"),
                        systemImage: "scope",
                        isOn: settings.isFocusedVerseEnabled,
                        onChange: { isOn in
                            onEvent(ReaderAppearanceUiEventOnFocusAidChange(
                                focusAid: isOn ? ReaderFocusAid.focusedVerse : ReaderFocusAid.none
                            ))
                        }
                    )
                }
            }
            Section {
                SettingToggle(
                    title: strings.text("vertical_reading"),
                    description: strings.text("vertical_reading_description"),
                    systemImage: "arrow.up.arrow.down",
                    isOn: settings.isVerticalReadingEnabled,
                    onChange: { onEvent(ReaderAppearanceUiEventOnVerticalReadingChange(isEnabled: $0)) }
                )
            }
        }
        .animation(.default, value: settings.isRulerEnabled)
        .animation(.default, value: state.isFontMenuExpanded)
        .onChange(of: settings.fontSizeSp) { _, savedFontSize in
            // Keeps the dragged size until the saved one catches up, so the thumb doesn't jump back a step.
            guard !isDraggingFontSize, savedFontSize == draggedFontSize else { return }
            draggedFontSize = nil
        }
        .task {
            await loadPostScriptNames()
        }
    }

    // MARK: Text size

    private var textSizeSection: some View {
        let fontSize = draggedFontSize ?? settings.fontSizeSp
        let limits = NativeReaderAppearanceLimits.shared
        return Section {
            HStack(spacing: 12) {
                Text(strings.text("text_size_sample"))
                    .font(.system(size: 13, design: .serif))
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
                Slider(
                    value: Binding(
                        get: { fontSize },
                        set: { newValue in
                            guard newValue != fontSize else { return }
                            draggedFontSize = newValue
                            onEvent(ReaderAppearanceUiEventOnFontSizeChange(fontSizeSp: newValue))
                        }
                    ),
                    in: limits.minFontSize ... limits.maxFontSize,
                    step: limits.fontSizeStep,
                    onEditingChanged: { isEditing in
                        isDraggingFontSize = isEditing
                        guard !isEditing else { return }
                        // Read now: the last step may not have rendered yet, so the captured size can be a step behind.
                        let finishedFontSize = draggedFontSize ?? settings.fontSizeSp
                        onEvent(ReaderAppearanceUiEventOnFontSizeChangeFinished(fontSizeSp: finishedFontSize))
                        if settings.fontSizeSp == finishedFontSize {
                            draggedFontSize = nil
                        }
                    }
                )
                .accessibilityLabel(strings.text("text_size"))
                .accessibilityValue(strings.fontSizeValue(fontSize))
                Text(strings.text("text_size_sample"))
                    .font(.system(size: 22, design: .serif))
                    .foregroundStyle(.secondary)
                    .accessibilityHidden(true)
            }
        } header: {
            HStack {
                Text(strings.text("text_size"))
                Spacer()
                Text(strings.fontSizeValue(fontSize))
                    .monospacedDigit()
            }
        }
    }

    // MARK: Font

    private var fontSection: some View {
        let selectedName = settings.font.name
        return Section {
            DisclosureGroup(
                isExpanded: Binding(
                    get: { state.isFontMenuExpanded },
                    set: { onEvent(ReaderAppearanceUiEventOnFontMenuToggle(isExpanded: $0)) }
                )
            ) {
                LazyVGrid(columns: [GridItem(.adaptive(minimum: 92), spacing: 8)], spacing: 8) {
                    ForEach(NativeReaderFonts.shared.fonts, id: \.name) { font in
                        FontTile(
                            name: strings.fontName(ReaderFontKind(name: font.name)),
                            preview: strings.text("font_preview"),
                            font: previewFont(fontName: font.name, size: 20),
                            isSelected: font.name == selectedName,
                            action: { onEvent(ReaderAppearanceUiEventOnFontClick(font: font)) }
                        )
                    }
                }
                .padding(.vertical, 4)
            } label: {
                HStack {
                    Label(strings.text("font"), systemImage: "textformat")
                    Spacer()
                    Text(strings.fontName(ReaderFontKind(name: selectedName)))
                        .font(previewFont(fontName: selectedName, size: 17))
                        .foregroundStyle(Color.accentColor)
                }
            }
        }
    }

    private func previewFont(fontName: String, size: CGFloat) -> Font {
        if let postScriptName = postScriptNames[fontName] {
            return .custom(postScriptName, size: size)
        }
        return .system(size: size, design: ReaderFontKind(name: fontName).design)
    }

    private func loadPostScriptNames() async {
        let registry = ReaderFontRegistry.shared
        for font in NativeReaderFonts.shared.fonts where ReaderFontKind(name: font.name) != .system {
            if let name = await registry.postScriptName(for: font.name) {
                postScriptNames[font.name] = name
            }
        }
    }

    // MARK: Ruler

    private var rulerSection: some View {
        Section {
            SettingToggle(
                title: strings.text("ruler"),
                description: strings.text(isWide ? "ruler_description_wide" : "ruler_description"),
                systemImage: "ruler",
                isOn: settings.isRulerEnabled,
                onChange: { isOn in
                    onEvent(ReaderAppearanceUiEventOnFocusAidChange(
                        focusAid: isOn ? ReaderFocusAid.ruler : ReaderFocusAid.none
                    ))
                }
            )
            if settings.isRulerEnabled {
                let lines = Int(settings.rulerLines)
                let limits = NativeReaderAppearanceLimits.shared
                Stepper(
                    value: Binding(
                        get: { lines },
                        set: { newValue in
                            guard newValue != lines else { return }
                            onEvent(ReaderAppearanceUiEventOnRulerLinesChange(lines: Int32(newValue)))
                        }
                    ),
                    in: Int(limits.minRulerLines) ... Int(limits.maxRulerLines)
                ) {
                    LabeledContent(strings.text("ruler_height"), value: strings.rulerLines(lines))
                }
            }
        }
    }
}

/// A setting switched on or off, with what it does under its title.
private struct SettingToggle: View {
    let title: String
    let description: String
    let systemImage: String
    let isOn: Bool
    let onChange: (Bool) -> Void

    var body: some View {
        Toggle(isOn: Binding(get: { isOn }, set: onChange)) {
            Label {
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                    Text(description)
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
            } icon: {
                Image(systemName: systemImage)
            }
        }
        .tint(.accentColor)
    }
}

/// A reader font: a preview in the font itself and its name, highlighted when chosen.
private struct FontTile: View {
    let name: String
    let preview: String
    let font: Font
    let isSelected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 2) {
                Text(preview)
                    .font(font)
                Text(name)
                    .font(.caption2)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
            .frame(maxWidth: .infinity, minHeight: 58)
            .background(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .fill(isSelected ? Color.accentColor.opacity(0.18) : Color(uiColor: .tertiarySystemFill))
            )
            .overlay(
                RoundedRectangle(cornerRadius: 12, style: .continuous)
                    .strokeBorder(isSelected ? Color.accentColor : Color.clear, lineWidth: 1.5)
            )
            .contentShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
        }
        .buttonStyle(.plain)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(name)
        .accessibilityAddTraits(isSelected ? [.isButton, .isSelected] : [.isButton])
    }
}
