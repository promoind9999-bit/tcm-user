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

data class AccountSummary(
    @SerializedName("id") val id: String? = null,
    @SerializedName("account") val account: String? = null,
    @SerializedName("account_no") val accountNo: String? = null,
    @SerializedName("account_id") val accountId: String? = null,
    @SerializedName("label") val label: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("plan") val plan: String? = null,
    @SerializedName("package_name") val packageName: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("expiry_date") val expiryDate: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("balance") val balance: String? = null,
    @SerializedName("monthly_fee") val monthlyFee: String? = null,
    @SerializedName("days_left") val daysLeft: Int? = null,
    @SerializedName("decoder_no") val decoderNo: String? = null,
    @SerializedName("is_active") val isActive: Boolean? = null
) {
    val resolvedId: String
        get() = listOfNotNull(id, account, accountNo, accountId)
            .firstOrNull { it.isNotBlank() }
            ?: ""

    val resolvedTitle: String
        get() = listOfNotNull(label, packageName, plan, name, resolvedId.takeIf { it.isNotBlank() })
            .firstOrNull { it.isNotBlank() }
            ?: "Connection"

    val resolvedExpiry: String
        get() = listOfNotNull(expiryDate, expiresAt)
            .firstOrNull { it.isNotBlank() }
            ?: "—"
}

data class PromoBanner(
    @SerializedName("enabled") val enabled: Boolean? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("subtitle") val subtitle: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("badge") val badge: String? = null,
    @SerializedName("cta_text") val ctaText: String? = null,
    @SerializedName("cta_url") val ctaUrl: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("bg_color") val bgColor: String? = null
)

data class FlashOffer(
    @SerializedName("enabled") val enabled: Boolean? = null,
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("description") val description: String? = null,
    @SerializedName("price") val price: String? = null,
    @SerializedName("original_price") val originalPrice: String? = null,
    @SerializedName("discount") val discount: String? = null,
    @SerializedName("discount_label") val discountLabel: String? = null,
    @SerializedName("ends_at") val endsAt: String? = null,
    @SerializedName("expires_in_seconds") val expiresInSeconds: Long? = null,
    @SerializedName("whatsapp") val whatsapp: String? = null,
    @SerializedName("whatsapp_message") val whatsappMessage: String? = null,
    @SerializedName("share_text") val shareText: String? = null,
    @SerializedName("cta_url") val ctaUrl: String? = null
)

data class RechargeInfo(
    @SerializedName("qr_base64") val qrBase64: String? = null,
    @SerializedName("qr_url") val qrUrl: String? = null,
    @SerializedName("reference") val reference: String? = null,
    @SerializedName("bank_name") val bankName: String? = null,
    @SerializedName("account_name") val accountName: String? = null,
    @SerializedName("bank_account_no") val bankAccountNo: String? = null,
    @SerializedName("branch") val branch: String? = null,
    @SerializedName("whatsapp") val whatsapp: String? = null,
    @SerializedName("instructions") val instructions: String? = null,
    @SerializedName("suggested_amounts") val suggestedAmounts: List<Int>? = null
)

data class LoyaltyInfo(
    @SerializedName("points") val points: Int? = null,
    @SerializedName("tpoints") val tpoints: Int? = null,
    @SerializedName("tier") val tier: String? = null,
    @SerializedName("value_lkr") val valueLkr: String? = null,
    @SerializedName("min_redeem") val minRedeem: Int? = null,
    @SerializedName("can_redeem") val canRedeem: Boolean? = null
) {
    val resolvedPoints: Int
        get() = points ?: tpoints ?: 0
}

data class AnnouncementItem(
    @SerializedName("id") val id: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("type") val type: String? = null
)

data class DashboardResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("user") val user: UserSummary? = null,
    @SerializedName("account") val account: AccountSummary? = null,
    @SerializedName("active_account") val activeAccountId: String? = null,
    @SerializedName("accounts") val accounts: List<AccountSummary>? = null,
    @SerializedName("loyalty") val loyalty: LoyaltyInfo? = null,
    @SerializedName("tpoints") val tpoints: Int? = null,
    @SerializedName("points") val points: Int? = null,
    @SerializedName("promo_banner") val promoBanner: PromoBanner? = null,
    @SerializedName("flash_offer") val flashOffer: FlashOffer? = null,
    @SerializedName("recharge") val recharge: RechargeInfo? = null,
    @SerializedName("announcements") val announcements: List<AnnouncementItem>? = null,
    @SerializedName("support_whatsapp") val supportWhatsapp: String? = null,
    @SerializedName("whatsapp") val whatsapp: String? = null,
    @SerializedName("phone_verified") val phoneVerified: Boolean? = null,
    @SerializedName("phone_locked") val phoneLocked: Boolean? = null
) {
    val isSuccess: Boolean
        get() = success == true || status.equals("success", ignoreCase = true) || account != null || !accounts.isNullOrEmpty()

    val resolvedAccounts: List<AccountSummary>
        get() = accounts?.filter { it.resolvedId.isNotBlank() }.orEmpty()

    val resolvedActiveAccount: AccountSummary?
        get() = account ?: resolvedAccounts.firstOrNull { it.resolvedId == activeAccountId } ?: resolvedAccounts.firstOrNull()

    val resolvedPoints: Int
        get() = loyalty?.resolvedPoints ?: tpoints ?: points ?: 0

    val resolvedSupportWhatsapp: String?
        get() = listOfNotNull(supportWhatsapp, whatsapp, recharge?.whatsapp, flashOffer?.whatsapp)
            .firstOrNull { it.isNotBlank() }

    val resolvedPhoneVerified: Boolean
        get() = phoneVerified ?: user?.phoneVerified ?: false

    val resolvedPhoneLocked: Boolean
        get() = phoneLocked ?: user?.phoneLocked ?: true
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
    @SerializedName("points") val points: Int? = null,
    @SerializedName("tpoints") val tpoints: Int? = null,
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
    @SerializedName("message") val message: String? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("order") val order: TrackOrder? = null,
    @SerializedName("history") val history: List<TrackHistoryItem>? = null
) {
    val isSuccess: Boolean
        get() = order != null && (success != false && !status.equals("error", ignoreCase = true))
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
    val source: String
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
