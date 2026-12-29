import Foundation

enum AdminJSON {
    static func int(_ value: Any?) -> Int {
        switch value {
        case let number as Int: return number
        case let number as Int64: return Int(number)
        case let number as Double: return Int(number)
        case let number as NSNumber: return number.intValue
        case let text as String: return Int(text) ?? 0
        default: return 0
        }
    }

    static func intOptional(_ value: Any?) -> Int? {
        if value == nil || value is NSNull { return nil }
        return int(value)
    }

    static func bool(_ value: Any?) -> Bool {
        switch value {
        case let flag as Bool: return flag
        case let number as NSNumber: return number.boolValue
        case let number as Int: return number != 0
        case let text as String:
            return ["1", "true", "yes", "verified"].contains(text.lowercased())
        default: return false
        }
    }

    static func string(_ value: Any?) -> String {
        switch value {
        case let text as String:
            let trimmed = text.trimmingCharacters(in: .whitespacesAndNewlines)
            let placeholders = ["not recorded", "none", "null", "n/a", "na", "undefined"]
            return placeholders.contains(trimmed.lowercased()) ? "" : trimmed
        case let number as NSNumber: return number.stringValue
        case is NSNull, nil: return ""
        default: return String(describing: value!)
        }
    }

    static func dictionary(_ value: Any?) -> [String: Any] {
        value as? [String: Any] ?? [:]
    }

    static func array(_ value: Any?) -> [[String: Any]] {
        if let rows = value as? [[String: Any]] { return rows }
        if let rows = value as? [Any] {
            return rows.compactMap { $0 as? [String: Any] }
        }
        return []
    }
}
