package com.truecamhd.myapp.data

import com.google.gson.annotations.SerializedName

/**
 * Thrown when an authenticated API endpoint responds with HTTP 401 Unauthorized.
 */
class UnauthorizedException(message: String = "Session expired. Please sign in again.") : Exception(message)

/**
 * Generic API failure exception carrying an optional HTTP status code.
 */
class ApiException(
    message: String,
    val statusCode: Int? = null,
    cause: Throwable? = null
) : Exception(message, cause)

data class LoginRequest(
    @SerializedName("username") val username: String,
    @SerializedName("password") val password: String,
    @SerializedName("device_name") val deviceName: String
)

data class LoginResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("token") val token: String? = null,
    @SerializedName("user") val user: UserSummary? = null
) {
    val isSuccess: Boolean
        get() = success == true || status.equals("success", ignoreCase = true) || !token.isNullOrBlank()
}

data class UserSummary(
    @SerializedName("id") val id: String? = null,
    @SerializedName("username") val username: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("phone_verified") val phoneVerified: Boolean? = null,
    @SerializedName("phone_locked") val phoneLocked: Boolean? = null,
    @SerializedName("active_account") val activeAccount: String? = null
) {
    val displayName: String
        get() = listOfNotNull(fullName, name, username)
            .firstOrNull { it.isNotBlank() }
            ?: "Customer"
}

data class DashboardProfile(
    @SerializedName("username") val username: String = "",
    @SerializedName("name") val name: String = "Not Set",
    @SerializedName("email") val email: String = "Not Set",
    @SerializedName("phone") val phone: String = "Not Set",
    @SerializedName("note") val note: String = ""
) {
    val displayName: String
        get() = name.takeIf { it.isNotBlank() && !it.equals("Not Set", ignoreCase = true) }
            ?: username.takeIf { it.isNotBlank() }
            ?: "Customer"

    val resolvedEmail: String?
        get() = email.takeIf { it.isNotBlank() && !it.equals("Not Set", ignoreCase = true) }

    val resolvedPhone: String?
        get() = phone.takeIf { it.isNotBlank() && !it.equals("Not Set", ignoreCase = true) }
}

data class ActivePlan(
    @SerializedName("package_name") val packageName: String = "Unknown",
    @SerializedName("plan_amount") val planAmount: String = "0.00",
    @SerializedName("expired_date_full") val expiredDateFull: String = "N/A",
    @SerializedName("progress") val progress: Int = 0,
    @SerializedName("remaining_balance") val remainingBalance: Double = 0.0,
    @SerializedName("average_daily_cost") val averageDailyCost: Double = 0.0,
    @SerializedName("days_left") val daysLeft: Int = 0,
    @SerializedName("latest_note") val latestNote: String = "",
    @SerializedName("next_billing_date") val nextBillingDate: String = "N/A",
    @SerializedName("remaining_seconds") val remainingSeconds: Long = 0L
)

data class LastExpiredPlan(
    @SerializedName("package_name") val packageName: String = "Unknown",
    @SerializedName("expired_date_full") val expiredDateFull: String = "N/A"
)

data class DashboardNotifications(
    @SerializedName("global") val global: String? = null,
    @SerializedName("personal") val personal: String? = null
)

data class TPointsInfo(
    @SerializedName("balance") val balance: Double = 0.0,
    @SerializedName("point_value_lkr") val pointValueLkr: Double = 1.0,
    @SerializedName("min_redeem_points") val minRedeemPoints: Double = 5.0,
    @SerializedName("is_enabled") val isEnabled: Boolean = true
) {
    val valueLkr: Double
        get() = balance * pointValueLkr

    val canRedeem: Boolean
        get() = isEnabled && balance >= minRedeemPoints && balance > 0.0
}

data class StreakInfo(
    @SerializedName("current_streak") val currentStreak: Int = 0,
    @SerializedName("claimed_today") val claimedToday: Boolean = false,
    @SerializedName("next_streak_day") val nextStreakDay: Int = 1
)

data class StreakSettings(
    @SerializedName("is_enabled") val isEnabled: Int = 1,
    @SerializedName("rewards") val rewards: List<Double> = listOf(0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40)
) {
    val enabled: Boolean
        get() = isEnabled == 1
}

data class DailyStreak(
    @SerializedName("info") val info: StreakInfo = StreakInfo(),
    @SerializedName("settings") val settings: StreakSettings = StreakSettings()
)

data class FlashOffer(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("title") val title: String = "Flash Offer",
    @SerializedName("description") val description: String = "",
    @SerializedName("expires_at") val expiresAt: String = "",
    @SerializedName("remaining_seconds") val remainingSeconds: Long = 0L,
    @SerializedName("is_claimed") val isClaimed: Boolean = false,
    @SerializedName("claim_code") val claimCode: String? = null,
    @SerializedName("claim_status") val claimStatus: String? = null
)

data class TicketMessage(
    @SerializedName("sender") val sender: String = "",
    @SerializedName("sender_type") val senderType: String? = null,
    @SerializedName("sender_name") val senderName: String? = null,
    @SerializedName("message") val message: String = "",
    @SerializedName("is_admin") val isAdmin: Boolean = false,
    @SerializedName("created_at") val createdAt: String = ""
) {
    val resolvedIsAdmin: Boolean
        get() {
            if (isAdmin) return true
            val typeLower = senderType?.trim()?.lowercase().orEmpty()
            val nameLower = senderName?.trim()?.lowercase()
                ?.ifBlank { null }
                ?: sender.trim().lowercase()
            val adminTokens = setOf("admin", "support", "staff", "agent", "truecamhd support")
            val isCustomerType = typeLower in setOf("customer", "user", "client", "member")
            val isAdminType = typeLower in adminTokens ||
                typeLower.contains("admin") ||
                typeLower.contains("support") ||
                typeLower.contains("staff")
            val isAdminName = nameLower in adminTokens || nameLower == "truecamhd"
            return isAdminType || (!isCustomerType && isAdminName)
        }

    val resolvedSenderLabel: String
        get() {
            if (!resolvedIsAdmin) return "You"
            val raw = senderName?.trim()?.takeIf { it.isNotBlank() }
                ?: sender.trim().takeIf { it.isNotBlank() }
                ?: senderType?.trim()?.takeIf { it.isNotBlank() }
                ?: return "Support"
            return if (raw.equals("admin", ignoreCase = true)) {
                "Admin"
            } else if (raw.equals("support", ignoreCase = true)) {
                "Support"
            } else {
                raw.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase() else ch.toString() }
            }
        }
}

data class LatestTicket(
    @SerializedName("formatted_id") val formattedId: String = "",
    @SerializedName("channels") val channels: String = "",
    @SerializedName("error_type") val errorType: String = "",
    @SerializedName("status") val status: String = "Pending",
    @SerializedName("admin_reply") val adminReply: String? = null,
    @SerializedName("created_at") val createdAt: String = "",
    @SerializedName("messages") val messages: List<TicketMessage> = emptyList()
) {
    val isClosed: Boolean
        get() {
            val s = status.lowercase()
            return s.contains("resolve") ||
                s.contains("close") ||
                s.contains("done") ||
                s.contains("cancel")
        }

    val isOpen: Boolean
        get() = !isClosed

    val channelList: List<String>
        get() = channels
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
}

data class RecentPayment(
    @SerializedName("package_name") val packageName: String = "Plan",
    @SerializedName("amount") val amount: Double = 0.0,
    @SerializedName("method") val method: String = "",
    @SerializedName("entry_date") val entryDate: String = "",
    @SerializedName("expired_date") val expiredDate: String = "",
    @SerializedName("note") val note: String = ""
)

data class PromoBanner(
    @SerializedName("enabled") val enabled: Boolean = true,
    @SerializedName("badge") val badge: String? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("subtitle") val subtitle: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("cta_text") val ctaText: String? = null,
    @SerializedName("cta_url") val ctaUrl: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null
)

data class DashboardResponse(
    @SerializedName("status") val status: String = "",
    @SerializedName("message") val message: String? = null,
    @SerializedName("primary_username") val primaryUsername: String = "",
    @SerializedName("active_username") val activeUsername: String = "",
    @SerializedName("linked_accounts") val linkedAccounts: List<String> = emptyList(),
    @SerializedName("profile") val profile: DashboardProfile = DashboardProfile(),
    @SerializedName("active_plan") val activePlan: ActivePlan? = null,
    @SerializedName("last_expired_plan") val lastExpiredPlan: LastExpiredPlan? = null,
    @SerializedName("notifications") val notifications: DashboardNotifications = DashboardNotifications(),
    @SerializedName("promo_banner") val promoBanner: PromoBanner? = null,
    @SerializedName("tpoints") val tpoints: TPointsInfo = TPointsInfo(),
    @SerializedName("streak") val streak: DailyStreak = DailyStreak(),
    @SerializedName("flash_offer") val flashOffer: FlashOffer? = null,
    @SerializedName("flash_offers") val flashOffers: List<FlashOffer> = emptyList(),
    @SerializedName("latest_ticket") val latestTicket: LatestTicket? = null,
    @SerializedName("recent_payments") val recentPayments: List<RecentPayment> = emptyList(),
    @SerializedName("support_phone") val supportPhone: String = ""
) {
    val isSuccess: Boolean
        get() = status.equals("success", ignoreCase = true)

    val resolvedSupportWhatsapp: String?
        get() = supportPhone.takeIf { it.isNotBlank() }

    val resolvedFlashOffers: List<FlashOffer>
        get() = flashOffers.ifEmpty { listOfNotNull(flashOffer) }

    val resolvedLinkedAccounts: List<String>
        get() = linkedAccounts.filter { it.isNotBlank() }.ifEmpty {
            listOfNotNull(activeUsername.takeIf { it.isNotBlank() }, primaryUsername.takeIf { it.isNotBlank() }).distinct()
        }
}

data class ChannelItem(
    @SerializedName("id") val id: String? = null,
    @SerializedName("number") val number: String? = null,
    @SerializedName("channel_no") val channelNo: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("genre") val genre: String? = null,
    @SerializedName("language") val language: String? = null,
    @SerializedName("quality") val quality: String? = null,
    @SerializedName("is_hd") val isHd: Boolean? = null,
    @SerializedName("package") val packageName: String? = null,
    @SerializedName("packages") val packages: List<String>? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("status") val status: String? = null
) {
    val resolvedNumber: String
        get() = listOfNotNull(number, channelNo, id).firstOrNull { it.isNotBlank() } ?: "—"

    val resolvedName: String
        get() = name?.takeIf { it.isNotBlank() } ?: "Unnamed Channel"

    val resolvedCategory: String
        get() = listOfNotNull(category, genre).firstOrNull { it.isNotBlank() } ?: "General"

    val isHdChannel: Boolean
        get() = isHd == true || quality.equals("HD", ignoreCase = true) || quality.equals("FHD", ignoreCase = true) || quality.equals("4K", ignoreCase = true) || resolvedName.contains(" HD", ignoreCase = true)
}

data class ChannelsResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("channels") val channels: List<ChannelItem>? = null,
    @SerializedName("data") val data: List<ChannelItem>? = null,
    @SerializedName("total") val total: Int? = null
) {
    val resolvedChannels: List<ChannelItem>
        get() = channels ?: data ?: emptyList()
}

data class ActionResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("ticket_id") val ticketId: String? = null,
    @SerializedName("reference") val reference: String? = null,
    @SerializedName("claim_code") val claimCode: String? = null,
    @SerializedName("awarded_points") val awardedPoints: Double? = null,
    @SerializedName("current_streak") val currentStreak: Int? = null,
    @SerializedName("days_added") val daysAdded: Int? = null,
    @SerializedName("points") val points: Double? = null,
    @SerializedName("tpoints") val tpoints: Double? = null,
    @SerializedName("balance") val balance: String? = null,
    @SerializedName("email") val email: String? = null
) {
    val isSuccess: Boolean
        get() = success == true || status.equals("success", ignoreCase = true)
}

data class SmsVerifyResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("step") val step: String? = null,
    @SerializedName("masked_old_phone") val maskedOldPhone: String? = null,
    @SerializedName("masked_phone") val maskedPhone: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("verified_phone") val verifiedPhone: String? = null,
    @SerializedName("attempts_left") val attemptsLeft: Int? = null,
    @SerializedName("resend_after") val resendAfter: Int? = null,
    @SerializedName("cooldown") val cooldown: Int? = null,
    @SerializedName("verification_token") val verificationToken: String? = null,
    @SerializedName("verified") val verified: Boolean? = null,
    @SerializedName("locked") val locked: Boolean? = null
) {
    val isSuccess: Boolean
        get() = success == true || status.equals("success", ignoreCase = true) || status.equals("ok", ignoreCase = true)

    val resolvedMaskedOldPhone: String?
        get() = listOfNotNull(maskedOldPhone, maskedPhone).firstOrNull { it.isNotBlank() }

    val resolvedCooldownSeconds: Int
        get() = (resendAfter ?: cooldown ?: 60).coerceIn(10, 300)
}

data class TrackOrder(
    @SerializedName("tracking_number") val trackingNumber: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("status_label") val statusLabel: String? = null,
    @SerializedName("customer_name") val customerName: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("item") val item: String? = null,
    @SerializedName("product") val product: String? = null,
    @SerializedName("package_name") val packageName: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("city") val city: String? = null,
    @SerializedName("courier") val courier: String? = null,
    @SerializedName("amount") val amount: String? = null,
    @SerializedName("total") val total: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null,
    @SerializedName("estimated_delivery") val estimatedDelivery: String? = null
) {
    val resolvedStatus: String
        get() = listOfNotNull(statusLabel, status).firstOrNull { it.isNotBlank() } ?: "Processing"

    val resolvedItem: String
        get() = listOfNotNull(item, product, packageName, description).firstOrNull { it.isNotBlank() } ?: "Order Item"

    val resolvedCustomer: String?
        get() = listOfNotNull(customerName, name).firstOrNull { it.isNotBlank() }

    val resolvedAmount: String?
        get() = listOfNotNull(amount, total).firstOrNull { it.isNotBlank() }
}

data class TrackHistoryItem(
    @SerializedName("status") val status: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("note") val note: String? = null,
    @SerializedName("notes") val notes: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("location") val location: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("timestamp") val timestamp: String? = null,
    @SerializedName("date") val date: String? = null
) {
    val resolvedTitle: String
        get() = listOfNotNull(title, status).firstOrNull { it.isNotBlank() } ?: "Update"

    val resolvedNote: String?
        get() = listOfNotNull(note, notes, message).firstOrNull { it.isNotBlank() }

    val resolvedTime: String
        get() = listOfNotNull(timestamp, createdAt, date).firstOrNull { it.isNotBlank() } ?: ""
}

data class TrackApiResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("found") val found: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("order") val order: TrackOrder? = null,
    @SerializedName("history") val history: List<TrackHistoryItem>? = null
) {
    val isSuccess: Boolean
        get() {
            val statusLower = status?.trim()?.lowercase().orEmpty()
            val explicitFailure = success == false ||
                found == false ||
                statusLower == "error" ||
                statusLower == "fail" ||
                statusLower == "failed" ||
                statusLower == "not_found"
            return order != null && !explicitFailure
        }
}

data class MaintenanceStatus(
    @SerializedName("enabled") val enabled: Boolean = false,
    @SerializedName("title") val title: String = "Scheduled Maintenance",
    @SerializedName("message") val message: String = "We are upgrading our systems to serve you better. Please check back shortly.",
    @SerializedName("estimated_time") val estimatedTime: String? = null,
    @SerializedName("whatsapp") val whatsapp: String? = null
)

data class ServerUpdateResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("version") val version: String? = null,
    @SerializedName("apk_url") val apkUrl: String? = null,
    @SerializedName("apk_size") val apkSize: String? = null,
    @SerializedName("release_notes") val releaseNotes: String? = null
)

data class UpdateInfo(
    val version: String,
    val apkUrl: String,
    val apkSize: String?,
    val releaseNotes: String?,
    val source: String,
    val apkSizeBytes: Long? = null
)

data class GitHubAsset(
    @SerializedName("name") val name: String? = null,
    @SerializedName("browser_download_url") val browserDownloadUrl: String? = null,
    @SerializedName("size") val size: Long? = null
)

data class GitHubRelease(
    @SerializedName("tag_name") val tagName: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("assets") val assets: List<GitHubAsset>? = null
)
