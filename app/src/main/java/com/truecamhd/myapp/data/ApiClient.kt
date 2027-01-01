package com.truecamhd.myapp.data

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.Strictness
import com.truecamhd.myapp.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Thread-safe OkHttp + Gson client for all My truecamhd backend API contracts.
 * All network operations run strictly on Dispatchers.IO.
 */
object ApiClient {

    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    val gson: Gson = GsonBuilder()
        .setStrictness(Strictness.LENIENT)
        .create()

    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    /**
     * Short-timeout client sharing the main connection pool for startup gate checks,
     * maintenance polling, and update checks so offline/slow users never hang.
     */
    val quickCheckHttpClient: OkHttpClient = httpClient.newBuilder()
        .connectTimeout(4500, TimeUnit.MILLISECONDS)
        .readTimeout(4500, TimeUnit.MILLISECONDS)
        .writeTimeout(4500, TimeUnit.MILLISECONDS)
        .callTimeout(5000, TimeUnit.MILLISECONDS)
        .retryOnConnectionFailure(false)
        .build()

    private val noCacheControl: CacheControl = CacheControl.Builder()
        .noCache()
        .noStore()
        .build()

    /**
     * POST login.php — authenticates user and returns Bearer token.
     */
    suspend fun login(
        username: String,
        password: String,
        deviceName: String
    ): LoginResponse = withContext(Dispatchers.IO) {
        val payload = LoginRequest(
            username = username.trim(),
            password = password,
            deviceName = deviceName.ifBlank { "Android Device" }
        )
        val request = Request.Builder()
            .url("${BuildConfig.API_BASE_URL}login.php")
            .post(gson.toJson(payload).toRequestBody(JSON_MEDIA_TYPE))
            .header("Accept", "application/json")
            .build()

        executeAndParse(request, LoginResponse::class.java, allowUnauthorizedAsError = true)
    }

    /**
     * GET dashboard.php — optionally scoped to ?account=<id>.
     * Throws UnauthorizedException on HTTP 401.
     */
    suspend fun getDashboard(
        token: String,
        account: String? = null
    ): DashboardResponse = withContext(Dispatchers.IO) {
        val base = "${BuildConfig.API_BASE_URL}dashboard.php".toHttpUrlOrNull()
            ?: throw ApiException("Invalid dashboard URL configuration.")
        val urlBuilder = base.newBuilder()
        if (!account.isNullOrBlank()) {
            urlBuilder.addQueryParameter("account", account.trim())
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .get()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .cacheControl(noCacheControl)
            .build()

        val raw = executeRaw(request, allowUnauthorizedAsError = false)
        return@withContext try {
            val parsed = parseDashboardResponse(raw)
            if (parsed.status.equals("error", ignoreCase = true)) {
                throw ApiException(parsed.message ?: "Dashboard returned an error.")
            }
            parsed
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(
                message = "Dashboard parse error (${e.javaClass.simpleName}): ${e.message ?: e.toString()}",
                cause = e
            )
        }
    }

    /**
     * GET channels.php — returns channel lineup list.
     * Supports both `{ channels: [...] }` wrapper and raw JSON array `[...]` defensively.
     */
    suspend fun getChannels(token: String): ChannelsResponse = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("${BuildConfig.API_BASE_URL}channels.php")
            .get()
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        val bodyString = executeRaw(request, allowUnauthorizedAsError = false)
        val parsedElement: JsonElement = runCatching { JsonParser.parseString(bodyString) }
            .getOrElse { throw ApiException("Unable to parse channel lineup response.", cause = it) }

        if (parsedElement.isJsonArray) {
            val items = gson.fromJson(parsedElement, Array<ChannelItem>::class.java)?.toList().orEmpty()
            ChannelsResponse(status = "success", success = true, channels = items, total = items.size)
        } else {
            gson.fromJson(parsedElement, ChannelsResponse::class.java)
                ?: ChannelsResponse(status = "success", channels = emptyList())
        }
    }

    /**
     * POST actions.php — submits issue reports, TPoints redeem requests, email updates, and account actions.
     */
    suspend fun performAction(
        token: String,
        action: String,
        account: String? = null,
        extra: Map<String, Any?> = emptyMap()
    ): ActionResponse = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            addProperty("action", action)
            if (!account.isNullOrBlank()) {
                addProperty("account", account.trim())
            }
            extra.forEach { (key, value) ->
                addDynamicProperty(this, key, value)
            }
        }

        val request = Request.Builder()
            .url("${BuildConfig.API_BASE_URL}actions.php")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .build()

        executeAndParse(request, ActionResponse::class.java)
    }

    /**
     * Exact actions.php contract: action = "submit_report", channels = comma-separated exact names, error_type <= 200 chars.
     */
    suspend fun submitReport(
        token: String,
        account: String?,
        channels: List<String>,
        errorType: String
    ): ActionResponse = performAction(
        token = token,
        action = "submit_report",
        account = account,
        extra = mapOf(
            "channels" to channels.map { it.trim() }.filter { it.isNotBlank() }.distinct().joinToString(", "),
            "error_type" to errorType.trim().take(200)
        )
    )

    /**
     * Exact actions.php contract: action = "redeem_tpoints", points = Double.
     */
    suspend fun redeemTPoints(
        token: String,
        account: String?,
        points: Double
    ): ActionResponse = performAction(
        token = token,
        action = "redeem_tpoints",
        account = account,
        extra = mapOf("points" to points)
    )

    /**
     * Exact actions.php contract: action = "claim_streak".
     */
    suspend fun claimStreak(
        token: String,
        account: String?
    ): ActionResponse = performAction(
        token = token,
        action = "claim_streak",
        account = account
    )

    /**
     * Exact actions.php contract: action = "claim_flash_offer", offer_id = Int.
     */
    suspend fun claimFlashOffer(
        token: String,
        account: String?,
        offerId: Int
    ): ActionResponse = performAction(
        token = token,
        action = "claim_flash_offer",
        account = account,
        extra = mapOf("offer_id" to offerId)
    )

    /**
     * Exact actions.php contract: action = "update_profile", full_name = String, email = String.
     */
    suspend fun updateProfile(
        token: String,
        account: String?,
        fullName: String,
        email: String
    ): ActionResponse = performAction(
        token = token,
        action = "update_profile",
        account = account,
        extra = mapOf(
            "full_name" to fullName.trim().take(100),
            "email" to email.trim()
        )
    )

    /**
     * Customer follow-up reply on an active support ticket: action = "reply_ticket".
     * Gracefully surfaces server errors if the backend endpoint is not yet deployed.
     */
    suspend fun replyTicket(
        token: String,
        account: String?,
        ticketId: String,
        message: String
    ): ActionResponse = performAction(
        token = token,
        action = "reply_ticket",
        account = account,
        extra = mapOf(
            "ticket_id" to ticketId.trim(),
            "message" to message.trim()
        )
    )

    /**
     * POST sms_verify.php — handles the multi-step eSMS OTP verification / phone change flow.
     */
    suspend fun smsVerify(
        token: String,
        account: String? = null,
        extra: Map<String, Any?> = emptyMap()
    ): SmsVerifyResponse = withContext(Dispatchers.IO) {
        val body = JsonObject().apply {
            if (!account.isNullOrBlank()) {
                addProperty("account", account.trim())
            }
            extra.forEach { (key, value) ->
                addDynamicProperty(this, key, value)
            }
        }

        val request = Request.Builder()
            .url("${BuildConfig.API_BASE_URL}sms_verify.php")
            .post(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .header("Authorization", "Bearer $token")
            .header("Accept", "application/json")
            .cacheControl(noCacheControl)
            .build()

        executeAndParse(request, SmsVerifyResponse::class.java)
    }

    /**
     * GET {WEB_BASE_URL}track_api.php?tracking_number=<CODE>&_=<timestamp>
     */
    suspend fun trackOrder(trackingNumber: String): TrackApiResponse = withContext(Dispatchers.IO) {
        val cleaned = trackingNumber.trim().uppercase()
        val url = "${BuildConfig.WEB_BASE_URL}track_api.php".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("tracking_number", cleaned)
            ?.addQueryParameter("_", System.currentTimeMillis().toString())
            ?.build()
            ?: throw ApiException("Invalid tracking URL configuration.")

        val request = Request.Builder()
            .url(url)
            .get()
            .header("Accept", "application/json")
            .cacheControl(noCacheControl)
            .build()

        val rawBody = executeRaw(request, allowUnauthorizedAsError = true)
        parseTrackApiResponse(rawBody)
    }

    /**
     * GET maintenance.php?_=<timestamp> — unauthenticated, no-cache.
     * Safely defaults to enabled = false on any network or HTTP error.
     */
    suspend fun checkMaintenance(): MaintenanceStatus = withContext(Dispatchers.IO) {
        try {
            val url = "${BuildConfig.API_BASE_URL}maintenance.php?_=${System.currentTimeMillis()}"
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .cacheControl(noCacheControl)
                .build()

            quickCheckHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext MaintenanceStatus(enabled = false)
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@withContext MaintenanceStatus(enabled = false)
                }
                val parsed = gson.fromJson(body, MaintenanceStatus::class.java)
                parsed ?: MaintenanceStatus(enabled = false)
            }
        } catch (_: Exception) {
            MaintenanceStatus(enabled = false)
        }
    }

    /**
     * GET update.php?_=<timestamp> — unauthenticated, no-cache.
     * Returns null on network/HTTP/parse failure so AppUpdater can fall back to GitHub Releases.
     */
    suspend fun checkServerUpdate(): ServerUpdateResponse? = withContext(Dispatchers.IO) {
        try {
            val url = "${BuildConfig.API_BASE_URL}update.php?_=${System.currentTimeMillis()}"
            val request = Request.Builder()
                .url(url)
                .get()
                .header("Accept", "application/json")
                .header("Cache-Control", "no-cache, no-store, must-revalidate")
                .header("Pragma", "no-cache")
                .cacheControl(noCacheControl)
                .build()

            quickCheckHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) return@withContext null
                gson.fromJson(body, ServerUpdateResponse::class.java)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun <T> executeAndParse(
        request: Request,
        clazz: Class<T>,
        allowUnauthorizedAsError: Boolean = false
    ): T {
        val raw = executeRaw(request, allowUnauthorizedAsError)
        return try {
            gson.fromJson(raw, clazz)
                ?: throw ApiException("Empty response from server.")
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(
                message = "Parse error (${e.javaClass.simpleName}): ${e.message ?: e.toString()}",
                cause = e
            )
        }
    }

    private fun parseDashboardResponse(raw: String): DashboardResponse {
        val rootEl = JsonParser.parseString(raw)
        if (!rootEl.isJsonObject) {
            throw ApiException("Expected JSON object from dashboard.php, got ${rootEl.javaClass.simpleName}")
        }
        val root = rootEl.asJsonObject

        val status = root.optString("status")
        val message = root.optNullableString("message")
        val primaryUsername = root.optString("primary_username")
        val activeUsername = root.optString("active_username")

        val linkedAccounts = root.optArray("linked_accounts")
            ?.mapNotNull { el -> el.asSafeString()?.takeIf { it.isNotBlank() } }
            .orEmpty()

        val profileObj = root.optObject("profile")
        val profile = DashboardProfile(
            username = profileObj?.optString("username").orEmpty().ifBlank { activeUsername },
            name = profileObj?.optString("name").orEmpty().ifBlank { "Not Set" },
            email = profileObj?.optString("email").orEmpty().ifBlank { "Not Set" },
            phone = profileObj?.optString("phone").orEmpty().ifBlank { "Not Set" },
            note = profileObj?.optString("note").orEmpty()
        )

        val activePlan = root.optObject("active_plan")?.let { ap ->
            ActivePlan(
                packageName = ap.optString("package_name", "Unknown"),
                planAmount = ap.optString("plan_amount", "0.00"),
                expiredDateFull = ap.optString("expired_date_full", "N/A"),
                progress = ap.optInt("progress", 0),
                remainingBalance = ap.optDouble("remaining_balance", 0.0),
                averageDailyCost = ap.optDouble("average_daily_cost", 0.0),
                daysLeft = ap.optInt("days_left", 0),
                latestNote = ap.optString("latest_note", ""),
                nextBillingDate = ap.optString("next_billing_date", "N/A"),
                remainingSeconds = ap.optLong("remaining_seconds", 0L)
            )
        }

        val lastExpiredPlan = root.optObject("last_expired_plan")?.let { lp ->
            LastExpiredPlan(
                packageName = lp.optString("package_name", "Unknown"),
                expiredDateFull = lp.optString("expired_date_full", "N/A")
            )
        }

        val notifObj = root.optObject("notifications")
        val notifications = DashboardNotifications(
            global = notifObj?.optNullableString("global"),
            personal = notifObj?.optNullableString("personal")
        )

        val tpObj = root.optObject("tpoints")
        val tpoints = TPointsInfo(
            balance = tpObj?.optDouble("balance", 0.0) ?: 0.0,
            pointValueLkr = tpObj?.optDouble("point_value_lkr", 1.0) ?: 1.0,
            minRedeemPoints = tpObj?.optDouble("min_redeem_points", 5.0) ?: 5.0,
            isEnabled = tpObj?.optBoolean("is_enabled", true) ?: true
        )

        val streakObj = root.optObject("streak")
        val streakInfoObj = streakObj?.optObject("info")
        val streakInfo = StreakInfo(
            currentStreak = streakInfoObj?.optInt("current_streak", 0) ?: 0,
            claimedToday = streakInfoObj?.optBoolean("claimed_today", false) ?: false,
            nextStreakDay = streakInfoObj?.optInt("next_streak_day", 1) ?: 1
        )
        val streakSettingsObj = streakObj?.optObject("settings")
        val defaultRewards = listOf(0.10, 0.15, 0.20, 0.25, 0.30, 0.35, 0.40)
        val parsedRewards = streakSettingsObj?.optArray("rewards")
            ?.mapNotNull { it.asSafeDouble() }
            ?.takeIf { it.isNotEmpty() }
            ?: defaultRewards
        val streakSettings = StreakSettings(
            isEnabled = streakSettingsObj?.optInt("is_enabled", 1) ?: 1,
            rewards = parsedRewards
        )
        val streak = DailyStreak(info = streakInfo, settings = streakSettings)

        val flashOffer = root.optObject("flash_offer")?.let { parseFlashOffer(it) }
        val flashOffers = root.optArray("flash_offers")
            ?.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                parseFlashOffer(el.asJsonObject)
            }
            .orEmpty()

        val latestTicket = root.optObject("latest_ticket")?.let { tk ->
            val replyArray = tk.optArray("ticket_replies")
                ?: tk.optArray("messages")
                ?: tk.optArray("replies")
                ?: root.optArray("ticket_replies")
                ?: root.optArray("replies")
                ?: root.optArray("messages")

            val adminTokens = setOf("admin", "support", "staff", "agent", "truecamhd support")
            val customerTypes = setOf("customer", "user", "client", "member")

            val parsedMessages = replyArray
                ?.mapNotNull { el ->
                    if (!el.isJsonObject) return@mapNotNull null
                    val m = el.asJsonObject
                    val text = m.optString("message", "").ifBlank {
                        m.optString("text", "").ifBlank {
                            m.optString("body", "").ifBlank {
                                m.optString("reply", "").ifBlank {
                                    m.optString("content", "")
                                }
                            }
                        }
                    }.trim()
                    if (text.isBlank()) return@mapNotNull null

                    val senderTypeRaw = m.optString("sender_type", "").ifBlank {
                        m.optString("role", "")
                    }.trim()
                    val senderTypeLower = senderTypeRaw.lowercase()
                    val senderNameRaw = m.optString("sender_name", "").ifBlank {
                        m.optString("sender", "")
                    }.trim()
                    val senderNameLower = senderNameRaw.lowercase()

                    val isExplicitAdmin = m.optBoolean("is_admin", false)
                    val isCustomerType = senderTypeLower in customerTypes
                    val isAdminType = senderTypeLower in adminTokens ||
                        senderTypeLower.contains("admin") ||
                        senderTypeLower.contains("support") ||
                        senderTypeLower.contains("staff")
                    val isAdminName = senderNameLower in adminTokens ||
                        senderNameLower == "truecamhd"
                    val isAdminFlag = isExplicitAdmin || isAdminType || (!isCustomerType && isAdminName)

                    val created = m.optString("created_at", "").ifBlank {
                        m.optString("timestamp", "")
                    }
                    val displaySender = if (isAdminFlag) {
                        val label = senderNameRaw.ifBlank {
                            if (senderTypeLower == "admin") "Admin" else "Support"
                        }
                        when {
                            label.equals("admin", ignoreCase = true) -> "Admin"
                            label.equals("support", ignoreCase = true) -> "Support"
                            else -> label.replaceFirstChar { ch ->
                                if (ch.isLowerCase()) ch.titlecase() else ch.toString()
                            }
                        }
                    } else {
                        "You"
                    }

                    TicketMessage(
                        sender = displaySender,
                        senderType = senderTypeRaw.takeIf { it.isNotBlank() },
                        senderName = senderNameRaw.takeIf { it.isNotBlank() },
                        message = text,
                        isAdmin = isAdminFlag,
                        createdAt = created
                    )
                }
                .orEmpty()

            LatestTicket(
                formattedId = tk.optString("formatted_id", ""),
                channels = tk.optString("channels", ""),
                errorType = tk.optString("error_type", ""),
                status = tk.optString("status", "Pending"),
                adminReply = tk.optNullableString("admin_reply"),
                createdAt = tk.optString("created_at", ""),
                messages = parsedMessages
            )
        }

        val recentPayments = root.optArray("recent_payments")
            ?.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                val p = el.asJsonObject
                RecentPayment(
                    packageName = p.optString("package_name", "Plan"),
                    amount = p.optDouble("amount", 0.0),
                    method = p.optString("method", ""),
                    entryDate = p.optString("entry_date", ""),
                    expiredDate = p.optString("expired_date", ""),
                    note = p.optString("note", "")
                )
            }
            .orEmpty()

        val promoBanner = root.optObject("promo_banner")?.let { pb ->
            PromoBanner(
                enabled = pb.optBoolean("enabled", true),
                badge = pb.optNullableString("badge"),
                title = pb.optString("title", ""),
                subtitle = pb.optNullableString("subtitle"),
                message = pb.optNullableString("message"),
                ctaText = pb.optNullableString("cta_text"),
                ctaUrl = pb.optNullableString("cta_url"),
                imageUrl = pb.optNullableString("image_url")
            )
        }

        val supportPhone = root.optString("support_phone", "")

        return DashboardResponse(
            status = status,
            message = message,
            primaryUsername = primaryUsername,
            activeUsername = activeUsername,
            linkedAccounts = linkedAccounts,
            profile = profile,
            activePlan = activePlan,
            lastExpiredPlan = lastExpiredPlan,
            notifications = notifications,
            promoBanner = promoBanner,
            tpoints = tpoints,
            streak = streak,
            flashOffer = flashOffer,
            flashOffers = flashOffers,
            latestTicket = latestTicket,
            recentPayments = recentPayments,
            supportPhone = supportPhone
        )
    }

    private fun parseFlashOffer(fo: JsonObject): FlashOffer {
        return FlashOffer(
            id = fo.optInt("id", 0),
            title = fo.optString("title", "Flash Offer"),
            description = fo.optString("description", ""),
            expiresAt = fo.optString("expires_at", ""),
            remainingSeconds = fo.optLong("remaining_seconds", 0L),
            isClaimed = fo.optBoolean("is_claimed", false),
            claimCode = fo.optNullableString("claim_code"),
            claimStatus = fo.optNullableString("claim_status")
        )
    }

    /**
     * Defensively parses track_api.php responses across common PHP JSON shapes:
     * { order: {...}, history: [...] }, { data: {...} }, { data: { order: {...}, history: [...] } },
     * { result/shipment: {...} }, { orders: [{...}] }, or order fields directly at root level.
     */
    private fun parseTrackApiResponse(rawBody: String): TrackApiResponse {
        val rootElement = try {
            JsonParser.parseString(rawBody)
        } catch (e: Exception) {
            throw ApiException("Invalid tracking response: ${e.message ?: "malformed JSON"}", cause = e)
        }
        if (!rootElement.isJsonObject) {
            throw ApiException("Unexpected tracking response format from server.")
        }

        val root = rootElement.asJsonObject
        val status = root.optNullableString("status")
        val success = if (root.has("success")) root.get("success")?.asSafeBoolean() else null
        val found = if (root.has("found")) root.get("found")?.asSafeBoolean() else null
        val message = root.optNullableString("message")
        val error = root.optNullableString("error")

        val hasPositiveFlag = success == true ||
            found == true ||
            status.equals("success", ignoreCase = true) ||
            status.equals("ok", ignoreCase = true) ||
            status.equals("found", ignoreCase = true)

        val dataObj = root.optObject("data")
        val orderObj = root.optObject("order")
            ?: dataObj?.optObject("order")
            ?: root.optObject("result")
            ?: root.optObject("shipment")
            ?: root.optArray("order")?.firstOrNull { it.isJsonObject }?.asJsonObject
            ?: root.optArray("orders")?.firstOrNull { it.isJsonObject }?.asJsonObject
            ?: root.optArray("data")?.firstOrNull { it.isJsonObject }?.asJsonObject
            ?: dataObj?.takeIf { obj -> looksLikeOrderObject(obj) || (hasPositiveFlag && obj.size() > 0) }
            ?: root.takeIf { obj -> looksLikeOrderObject(obj) }

        val parsedOrder = orderObj?.let { parseTrackOrder(it) }

        val historyKeys = listOf("history", "tracking_history", "events", "updates", "logs", "timeline")
        val historyArray = historyKeys.firstNotNullOfOrNull { key -> root.optArray(key) }
            ?: historyKeys.firstNotNullOfOrNull { key -> dataObj?.optArray(key) }
            ?: historyKeys.firstNotNullOfOrNull { key -> orderObj?.optArray(key) }

        val parsedHistory = historyArray
            ?.mapNotNull { el ->
                if (!el.isJsonObject) return@mapNotNull null
                parseTrackHistoryItem(el.asJsonObject)
            }
            .orEmpty()

        val resolvedError = if (parsedOrder == null && message != null && message.contains("found", ignoreCase = true) && !message.contains("not found", ignoreCase = true)) {
            "Order details format wasn't recognized (keys: ${root.keySet().joinToString(", ")})."
        } else {
            error
        }

        return TrackApiResponse(
            status = status,
            success = success,
            found = found,
            message = message,
            error = resolvedError,
            order = parsedOrder,
            history = parsedHistory
        )
    }

    private fun looksLikeOrderObject(obj: JsonObject): Boolean {
        val indicatorKeys = listOf(
            "tracking_number", "tracking_code", "order_code", "order_number", "order_no", "order_id",
            "status_label", "current_status", "order_status",
            "customer_name", "full_name", "product", "product_name", "item", "item_name",
            "package_name", "courier", "courier_name", "estimated_delivery", "delivery_address", "shipping_address"
        )
        return indicatorKeys.any { key ->
            val el = obj.get(key)
            el != null && !el.isJsonNull && el.isJsonPrimitive && el.asString.isNotBlank()
        }
    }

    private fun parseTrackOrder(o: JsonObject): TrackOrder {
        return TrackOrder(
            trackingNumber = o.optFirstString("tracking_number", "tracking_code", "order_code", "order_number", "order_no", "order_id", "code", "id"),
            status = o.optFirstString("current_status", "order_status", "status", "state"),
            statusLabel = o.optFirstString("status_label", "current_status_label"),
            customerName = o.optFirstString("customer_name", "full_name", "customer", "receiver_name"),
            name = o.optFirstString("name"),
            item = o.optFirstString("item", "item_name", "device", "title"),
            product = o.optFirstString("product", "product_name"),
            packageName = o.optFirstString("package_name", "package"),
            description = o.optFirstString("description", "details", "summary"),
            phone = o.optFirstString("phone", "mobile", "contact", "customer_phone"),
            address = o.optFirstString("address", "delivery_address", "shipping_address", "location"),
            city = o.optFirstString("city", "district", "town"),
            courier = o.optFirstString("courier", "courier_name", "carrier", "shipping_method", "team", "assigned_to"),
            amount = o.optFirstString("amount", "total_amount", "cod_amount", "price"),
            total = o.optFirstString("total"),
            notes = o.optFirstString("notes", "note", "remarks", "comment"),
            createdAt = o.optFirstString("created_at", "order_date", "date"),
            updatedAt = o.optFirstString("updated_at", "last_updated", "modified_at"),
            estimatedDelivery = o.optFirstString("estimated_delivery", "eta", "delivery_date", "expected_delivery")
        )
    }

    private fun parseTrackHistoryItem(h: JsonObject): TrackHistoryItem {
        return TrackHistoryItem(
            status = h.optFirstString("status", "state", "stage"),
            title = h.optFirstString("title", "label", "event", "status_label"),
            note = h.optFirstString("note", "description", "details"),
            notes = h.optFirstString("notes", "remarks", "comment"),
            message = h.optFirstString("message"),
            location = h.optFirstString("location", "branch", "city", "hub"),
            createdAt = h.optFirstString("created_at", "updated_at"),
            timestamp = h.optFirstString("timestamp", "time"),
            date = h.optFirstString("date")
        )
    }

    private fun JsonObject.optFirstString(vararg keys: String): String? {
        return keys.firstNotNullOfOrNull { key ->
            optNullableString(key)?.trim()?.takeIf { it.isNotBlank() }
        }
    }

    private fun JsonObject.optObject(key: String): JsonObject? {
        val el = get(key) ?: return null
        return if (el.isJsonObject) el.asJsonObject else null
    }

    private fun JsonObject.optArray(key: String): com.google.gson.JsonArray? {
        val el = get(key) ?: return null
        return if (el.isJsonArray) el.asJsonArray else null
    }

    private fun JsonObject.optNullableString(key: String): String? {
        val el = get(key) ?: return null
        return el.asSafeString()
    }

    private fun JsonObject.optString(key: String, default: String = ""): String {
        return optNullableString(key) ?: default
    }

    private fun JsonObject.optDouble(key: String, default: Double = 0.0): Double {
        val el = get(key) ?: return default
        return el.asSafeDouble() ?: default
    }

    private fun JsonObject.optInt(key: String, default: Int = 0): Int {
        val el = get(key) ?: return default
        return el.asSafeInt() ?: default
    }

    private fun JsonObject.optLong(key: String, default: Long = 0L): Long {
        val el = get(key) ?: return default
        return el.asSafeLong() ?: default
    }

    private fun JsonObject.optBoolean(key: String, default: Boolean = false): Boolean {
        val el = get(key) ?: return default
        return el.asSafeBoolean() ?: default
    }

    private fun JsonElement.asSafeString(): String? {
        if (isJsonNull) return null
        return if (isJsonPrimitive) asJsonPrimitive.asString else null
    }

    private fun JsonElement.asSafeDouble(): Double? {
        if (isJsonNull || !isJsonPrimitive) return null
        val p = asJsonPrimitive
        return when {
            p.isNumber -> runCatching { p.asDouble }.getOrNull()
            p.isBoolean -> if (p.asBoolean) 1.0 else 0.0
            p.isString -> p.asString.replace(",", "").trim().toDoubleOrNull()
            else -> null
        }
    }

    private fun JsonElement.asSafeLong(): Long? {
        if (isJsonNull || !isJsonPrimitive) return null
        val p = asJsonPrimitive
        return when {
            p.isNumber -> runCatching { p.asLong }.getOrNull()
            p.isBoolean -> if (p.asBoolean) 1L else 0L
            p.isString -> {
                val cleaned = p.asString.replace(",", "").trim()
                cleaned.toLongOrNull() ?: cleaned.toDoubleOrNull()?.toLong()
            }
            else -> null
        }
    }

    private fun JsonElement.asSafeInt(): Int? {
        return asSafeLong()?.toInt()
    }

    private fun JsonElement.asSafeBoolean(): Boolean? {
        if (isJsonNull || !isJsonPrimitive) return null
        val p = asJsonPrimitive
        return when {
            p.isBoolean -> p.asBoolean
            p.isNumber -> runCatching { p.asDouble != 0.0 }.getOrNull()
            p.isString -> when (p.asString.trim().lowercase()) {
                "1", "true", "yes", "on" -> true
                "0", "false", "no", "off", "" -> false
                else -> p.asString.trim().toDoubleOrNull()?.let { it != 0.0 }
            }
            else -> null
        }
    }

    private fun executeRaw(
        request: Request,
        allowUnauthorizedAsError: Boolean
    ): String {
        val response = try {
            httpClient.newCall(request).execute()
        } catch (e: IOException) {
            throw ApiException("Network error. Please check your internet connection.", cause = e)
        }

        response.use { res ->
            val rawBody = res.body?.string().orEmpty()

            if (res.code == 401 && !allowUnauthorizedAsError) {
                throw UnauthorizedException(extractServerMessage(rawBody) ?: "Session expired. Please sign in again.")
            }

            if (!res.isSuccessful) {
                val serverMsg = extractServerMessage(rawBody)
                throw ApiException(
                    message = serverMsg ?: "Request failed (HTTP ${res.code}). Please try again.",
                    statusCode = res.code
                )
            }

            if (rawBody.isBlank()) {
                throw ApiException("Empty response received from server.", statusCode = res.code)
            }

            return rawBody
        }
    }

    private fun extractServerMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return runCatching {
            val obj = JsonParser.parseString(rawBody).asJsonObject
            listOf("message", "error", "detail")
                .mapNotNull { key ->
                    obj.get(key)?.takeIf { !it.isJsonNull && it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
                }
                .firstOrNull()
        }.getOrNull()
    }

    private fun addDynamicProperty(target: JsonObject, key: String, value: Any?) {
        when (value) {
            null -> Unit
            is String -> target.addProperty(key, value)
            is Number -> target.addProperty(key, value)
            is Boolean -> target.addProperty(key, value)
            is Char -> target.addProperty(key, value)
            else -> target.add(key, gson.toJsonTree(value))
        }
    }
}
