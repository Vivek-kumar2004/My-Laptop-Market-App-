import Foundation

struct AdminDealer: Identifiable, Hashable {
    var id: Int
    var shopName: String
    var username: String
    var contactPerson: String
    var mobile: String
    var email: String
    var location: String
    var state: String
    var gstin: String
    var gstVerified: Bool
    var gstVerificationState: String
    var logoUrl: String
    var status: Int
    var applicationStatus: String
    var createdLabel: String
    var lastActiveLabel: String
    var displayName: String
    var accountStatus: String
    var billingAddress: String
    var subscriptionStatus: String
    var subscriptionEnd: String
    var gstLegalName: String
    var gstStatus: String
    var pinCode: String
    var businessType: String
    var descriptionText: String
    var whatsapp: String
    var altMobile: String

    var title: String {
        if !displayName.isEmpty { return displayName }
        if !shopName.isEmpty { return shopName }
        if !contactPerson.isEmpty { return contactPerson }
        if !username.isEmpty { return username }
        return "Dealer #\(id)"
    }

    var place: String {
        [location, state].filter { !$0.isEmpty }.joined(separator: ", ")
    }

    var verificationLabel: String {
        if gstVerified { return "GST verified" }
        switch gstVerificationState {
        case "invalid": return "GST invalid"
        case "needs_review": return "GST needs review"
        case "unavailable": return "GST verification unavailable"
        default: return "GST not verified"
        }
    }

    var accountLabel: String {
        if !accountStatus.isEmpty { return accountStatus.capitalized }
        if applicationStatus.lowercased() == "pending" { return "Pending approval" }
        return status == 1 ? "Enabled" : "Disabled"
    }

    static func parse(_ row: [String: Any]) -> AdminDealer {
        AdminDealer(
            id: AdminJSON.int(row["id"]),
            shopName: AdminJSON.string(row["shop_name"]),
            username: AdminJSON.string(row["username"]),
            contactPerson: AdminJSON.string(row["contact_person"]),
            mobile: AdminJSON.string(row["mobile"]),
            email: AdminJSON.string(row["email"]),
            location: AdminJSON.string(row["location"]),
            state: AdminJSON.string(row["state"]),
            gstin: AdminJSON.string(row["gstin"]),
            gstVerified: AdminJSON.bool(row["gst_verified"]),
            gstVerificationState: AdminJSON.string(row["gst_verification_state"]),
            logoUrl: AdminJSON.string(row["logo_url"]).isEmpty ? AdminJSON.string(row["logo"]) : AdminJSON.string(row["logo_url"]),
            status: AdminJSON.int(row["status"]),
            applicationStatus: AdminJSON.string(row["application_status"]),
            createdLabel: AdminJSON.string(row["created_label"]),
            lastActiveLabel: AdminJSON.string(row["last_active_label"]).isEmpty ? AdminJSON.string(row["last_login_label"]) : AdminJSON.string(row["last_active_label"]),
            displayName: AdminJSON.string(row["display_name"]),
            accountStatus: AdminJSON.string(row["account_status"]),
            billingAddress: AdminJSON.string(row["billing_address"]),
            subscriptionStatus: AdminJSON.string(row["subscription_status"]),
            subscriptionEnd: AdminJSON.string(row["subscription_end"]),
            gstLegalName: AdminJSON.string(row["gst_legal_name"]),
            gstStatus: AdminJSON.string(row["gst_status"]),
            pinCode: AdminJSON.string(row["pin_code"]),
            businessType: AdminJSON.string(row["business_type"]),
            descriptionText: AdminJSON.string(row["description"]),
            whatsapp: AdminJSON.string(row["whatsapp"]),
            altMobile: AdminJSON.string(row["alt_mobile"])
        )
    }
}

struct AdminRecordItem: Identifiable, Hashable {
    var id: String
    var title: String
    var status: String
    var extra: String
    var at: String
    var body: String

    static func parse(_ row: [String: Any], fallback: String) -> AdminRecordItem {
        let identifier = AdminJSON.string(row["id"])
        return AdminRecordItem(
            id: identifier.isEmpty ? fallback : identifier,
            title: AdminJSON.string(row["title"]).isEmpty ? AdminJSON.string(row["label"]) : AdminJSON.string(row["title"]),
            status: AdminJSON.string(row["status"]),
            extra: AdminJSON.string(row["extra"]),
            at: AdminJSON.string(row["at"]).isEmpty ? AdminJSON.string(row["created_label"]) : AdminJSON.string(row["at"]),
            body: AdminJSON.string(row["body"])
        )
    }
}

struct AdminDealerRecords {
    var products: [AdminRecordItem] = []
    var requirements: [AdminRecordItem] = []
    var shorts: [AdminRecordItem] = []
    var invoices: [AdminRecordItem] = []
    var warnings: [AdminRecordItem] = []
    var corrections: [AdminRecordItem] = []
    var timeline: [AdminRecordItem] = []
    var official: [AdminRecordItem] = []
    var notes: [AdminRecordItem] = []
    var history: [AdminRecordItem] = []

    static func parse(_ row: [String: Any]) -> AdminDealerRecords {
        func items(_ key: String) -> [AdminRecordItem] {
            AdminJSON.array(row[key]).enumerated().map { AdminRecordItem.parse($0.element, fallback: "\(key)-\($0.offset)") }
        }
        return AdminDealerRecords(
            products: items("products"),
            requirements: items("requirements"),
            shorts: items("shorts"),
            invoices: items("invoices"),
            warnings: items("warnings"),
            corrections: items("corrections"),
            timeline: items("timeline"),
            official: items("official"),
            notes: items("notes"),
            history: items("history")
        )
    }
}

struct AdminConversation: Identifiable, Hashable {
    var id: Int
    var name: String
    var preview: String
    var unread: Int
    var time: String
    var logoUrl: String
    var gstVerified: Bool
    var status: String

    static func parse(_ row: [String: Any]) -> AdminConversation {
        AdminConversation(
            id: AdminJSON.int(row["contact_id"]),
            name: AdminJSON.string(row["contact_name"]),
            preview: AdminJSON.string(row["last_message"]),
            unread: AdminJSON.int(row["unread_count"]),
            time: AdminJSON.string(row["last_message_time"]),
            logoUrl: AdminJSON.string(row["contact_logo_url"]),
            gstVerified: AdminJSON.bool(row["gst_verified"]),
            status: AdminJSON.string(row["thread_status"]).isEmpty ? "open" : AdminJSON.string(row["thread_status"])
        )
    }
}

struct AdminChatMessage: Identifiable, Hashable {
    var id: String
    var senderId: Int
    var senderName: String
    var message: String
    var createdAt: String

    var isOfficial: Bool { senderId == 0 || senderName.lowercased().contains("laptop market") }

    static func parse(_ row: [String: Any], index: Int) -> AdminChatMessage {
        AdminChatMessage(
            id: "\(AdminJSON.string(row["created_at"]))-\(index)",
            senderId: AdminJSON.int(row["sender_id"]),
            senderName: AdminJSON.string(row["sender_name"]),
            message: AdminJSON.string(row["message"]),
            createdAt: AdminJSON.string(row["created_at"])
        )
    }
}

struct AdminProduct: Identifiable, Hashable {
    var id: Int
    var name: String
    var category: String
    var price: String
    var stock: Int
    var vendorName: String
    var vendorId: Int
    var status: Int
    var moderation: String
    var imageUrl: String

    static func parse(_ row: [String: Any]) -> AdminProduct {
        AdminProduct(
            id: AdminJSON.int(row["id"]),
            name: AdminJSON.string(row["product_name"]),
            category: AdminJSON.string(row["category"]),
            price: AdminJSON.string(row["price"]),
            stock: AdminJSON.int(row["stock"]),
            vendorName: AdminJSON.string(row["vendor_name"]),
            vendorId: AdminJSON.int(row["vendor_id"]),
            status: AdminJSON.int(row["status"]),
            moderation: AdminJSON.string(row["moderation_status"]),
            imageUrl: AdminJSON.string(row["main_image"])
        )
    }
}

struct AdminRequirement: Identifiable, Hashable {
    var id: Int
    var title: String
    var vendorName: String
    var vendorId: Int
    var quantity: String
    var status: String
    var descriptionText: String

    static func parse(_ row: [String: Any]) -> AdminRequirement {
        AdminRequirement(
            id: AdminJSON.int(row["id"]),
            title: AdminJSON.string(row["canonical_title"]).isEmpty ? AdminJSON.string(row["title"]) : AdminJSON.string(row["canonical_title"]),
            vendorName: AdminJSON.string(row["vendor_name"]),
            vendorId: AdminJSON.int(row["vendor_id"]),
            quantity: AdminJSON.string(row["quantity"]),
            status: AdminJSON.string(row["status"]),
            descriptionText: AdminJSON.string(row["description"])
        )
    }
}

struct AdminShort: Identifiable, Hashable {
    var id: String
    var vendorName: String
    var caption: String
    var productName: String
    var status: String

    static func parse(_ row: [String: Any]) -> AdminShort {
        AdminShort(
            id: AdminJSON.string(row["id"]),
            vendorName: AdminJSON.string(row["vendor_name"]),
            caption: AdminJSON.string(row["caption"]),
            productName: AdminJSON.string(row["product_name"]),
            status: AdminJSON.string(row["status"]).isEmpty ? "active" : AdminJSON.string(row["status"])
        )
    }
}

struct AdminCampaign: Identifiable, Hashable {
    var id: String
    var title: String
    var body: String
    var audience: String
    var status: String
    var recipients: Int
    var sent: Int
    var failed: Int
    var delivered: Int

    static func parse(_ row: [String: Any]) -> AdminCampaign {
        AdminCampaign(
            id: AdminJSON.string(row["id"]),
            title: AdminJSON.string(row["title"]),
            body: AdminJSON.string(row["body_en"]),
            audience: AdminJSON.string(row["audience"]),
            status: AdminJSON.string(row["status"]),
            recipients: AdminJSON.int(row["recipient_count"]),
            sent: AdminJSON.int(row["sent"]),
            failed: AdminJSON.int(row["failed"]),
            delivered: AdminJSON.int(row["delivered"])
        )
    }
}

struct AdminInvoice: Identifiable, Hashable {
    var id: Int
    var number: String
    var vendorName: String
    var amount: String

    static func parse(_ row: [String: Any]) -> AdminInvoice {
        AdminInvoice(
            id: AdminJSON.int(row["id"]),
            number: AdminJSON.string(row["invoice_number"]),
            vendorName: AdminJSON.string(row["vendor_name"]),
            amount: AdminJSON.string(row["amount"])
        )
    }
}

struct AdminInquiry: Identifiable, Hashable {
    var id: Int
    var name: String
    var subject: String
    var message: String
    var status: String

    static func parse(_ row: [String: Any]) -> AdminInquiry {
        AdminInquiry(
            id: AdminJSON.int(row["id"]),
            name: AdminJSON.string(row["name"]),
            subject: AdminJSON.string(row["subject"]),
            message: AdminJSON.string(row["message"]),
            status: AdminJSON.string(row["status"])
        )
    }
}

struct AdminChartPoint: Identifiable, Hashable {
    var id: String { date }
    var date: String
    var count: Int
}

struct AdminAnalytics {
    var loaded = false
    var updatedAt = ""
    var totalDealers: Int?
    var pendingApprovals: Int?
    var recentlyActive: Int?
    var newRegistrationsToday: Int?
    var activeStock: Int?
    var activeRequirements: Int?
    var unreadSupport: Int?
    var newStockPeriod: Int?
    var newRequirementsPeriod: Int?
    var newRegistrationsPeriod: Int?
    var pendingDealers: [AdminDealer] = []
    var recentlyActiveDealers: [AdminDealer] = []
    var registrationPoints: [AdminChartPoint] = []
    var stockPoints: [AdminChartPoint] = []
    var requirementPoints: [AdminChartPoint] = []

    static func parse(_ root: [String: Any]) -> AdminAnalytics {
        let cards = AdminJSON.dictionary(root["cards"])
        let overall = AdminJSON.dictionary(root["overall"])
        let period = AdminJSON.dictionary(root["period"])
        let charts = AdminJSON.dictionary(root["charts"])
        func points(_ key: String) -> [AdminChartPoint] {
            let series = AdminJSON.dictionary(charts[key])
            return AdminJSON.array(series["points"]).map {
                AdminChartPoint(date: AdminJSON.string($0["date"]), count: AdminJSON.int($0["count"]))
            }
        }
        return AdminAnalytics(
            loaded: true,
            updatedAt: AdminJSON.string(root["updated_at"]),
            totalDealers: AdminJSON.intOptional(overall["total_dealers"]) ?? AdminJSON.intOptional(cards["total_dealers"]),
            pendingApprovals: AdminJSON.intOptional(overall["pending_approvals"]) ?? AdminJSON.intOptional(cards["pending_approvals"]),
            recentlyActive: AdminJSON.intOptional(cards["recently_active_7d"]),
            newRegistrationsToday: AdminJSON.intOptional(cards["new_registrations_today"]),
            activeStock: AdminJSON.intOptional(overall["active_stock"]) ?? AdminJSON.intOptional(cards["active_stock"]),
            activeRequirements: AdminJSON.intOptional(cards["active_requirements"]),
            unreadSupport: AdminJSON.intOptional(cards["unread_support"]),
            newStockPeriod: AdminJSON.intOptional(period["new_stock"]),
            newRequirementsPeriod: AdminJSON.intOptional(period["new_requirements"]),
            newRegistrationsPeriod: AdminJSON.intOptional(period["new_registrations"]),
            pendingDealers: AdminJSON.array(root["pending_dealers"]).map(AdminDealer.parse),
            recentlyActiveDealers: AdminJSON.array(root["recently_active_dealers"]).map(AdminDealer.parse),
            registrationPoints: points("registrations"),
            stockPoints: points("stock"),
            requirementPoints: points("requirements")
        )
    }
}

struct AdminUpdateConfig {
    var androidLatest = ""
    var androidMinimum = ""
    var iosLatest = ""
    var iosMinimum = ""
    var androidForce = false
    var iosForce = false
    var popupEnabled = true
    var notificationEnabled = false
    var title = ""
    var message = ""
    var androidStore = ""
    var iosStore = ""

    static func parse(_ row: [String: Any]) -> AdminUpdateConfig {
        AdminUpdateConfig(
            androidLatest: AdminJSON.string(row["android_latest_version"]),
            androidMinimum: AdminJSON.string(row["android_minimum_version"]),
            iosLatest: AdminJSON.string(row["ios_latest_version"]),
            iosMinimum: AdminJSON.string(row["ios_minimum_version"]),
            androidForce: AdminJSON.bool(row["android_force_update"]),
            iosForce: AdminJSON.bool(row["ios_force_update"]),
            popupEnabled: row["update_popup_enabled"] == nil ? true : AdminJSON.bool(row["update_popup_enabled"]),
            notificationEnabled: AdminJSON.bool(row["update_notification_enabled"]),
            title: AdminJSON.string(row["update_title"]),
            message: AdminJSON.string(row["update_message"]),
            androidStore: AdminJSON.string(row["android_store_url"]),
            iosStore: AdminJSON.string(row["ios_store_url"])
        )
    }

    var payload: [String: Any] {
        [
            "android_latest_version": androidLatest,
            "android_minimum_version": androidMinimum,
            "ios_latest_version": iosLatest,
            "ios_minimum_version": iosMinimum,
            "android_force_update": androidForce,
            "ios_force_update": iosForce,
            "update_popup_enabled": popupEnabled,
            "update_notification_enabled": notificationEnabled,
            "update_title": title,
            "update_message": message,
            "android_store_url": androidStore,
            "ios_store_url": iosStore,
        ]
    }
}

enum AdminRoute: Hashable {
    case dealer(Int)
    case approvals
    case chat(Int)
    case campaignComposer
    case campaigns
    case stock
    case requirements
    case shorts
    case corrections
    case reports
    case warnings
    case invoices
    case inquiries
    case gst
    case audit
    case notify
    case engagement
    case appUpdate
    case security
}

enum AdminTab: Hashable {
    case home, dealers, marketplace, messages, more
}

struct AdminSuccessNotice: Equatable {
    var title: String
    var detail: String
}

extension AdminCampaign {
    var statusLabel: String {
        switch status.lowercased() {
        case "queued": return "Queued"
        case "sending": return "Sending"
        case "sent": return "Sent"
        case "partial": return "Partially failed"
        case "failed": return "Failed"
        case "scheduled": return "Scheduled"
        case "draft": return "Draft"
        case "cancelled": return "Cancelled"
        default: return status.capitalized
        }
    }
}
