/// The values a text field sent to its ViewModel, so the field can tell the ViewModel's echo of what the user typed
/// from a change made elsewhere (cleared with the filters, deleted from a dialog), which must replace the field's text.
///
/// A value that matches a pending echo is an echo, and so is the last echo already acknowledged: a state can come back
/// with it again (another field of the state changed) before the newer values are processed, and must not overwrite
/// newer typing. Older acknowledged values are forgotten, since the ViewModel has moved past them and only a change
/// made elsewhere can bring one back.
struct PendingEchoes {
    private var pending: [String] = []
    private var lastAcknowledged: String?

    /// Records a value just sent to the ViewModel.
    mutating func append(_ value: String) {
        pending.append(value)
    }

    /// Whether `value`, as the ViewModel's state reports it, is an echo of something sent. A matched pending echo is
    /// acknowledged, along with the older ones the conflated state skipped.
    private mutating func acknowledge(_ value: String) -> Bool {
        if let echoIndex = pending.firstIndex(of: value) {
            pending.removeFirst(echoIndex + 1)
            lastAcknowledged = value
            return true
        }
        return value == lastAcknowledged
    }

    /// Forgets every echo, after a change made elsewhere replaced the field's text.
    private mutating func reset() {
        pending.removeAll()
        lastAcknowledged = nil
    }
}

extension PendingEchoes {
    /// The text that replaces the field's `fieldText` once the ViewModel reports `stateValue`, forgetting the echoes;
    /// nil when the field keeps its text, for an echo or an equal value.
    mutating func replacement(for stateValue: String, fieldText: String) -> String? {
        if acknowledge(stateValue) || stateValue == fieldText {
            return nil
        }
        reset()
        return stateValue
    }
}
