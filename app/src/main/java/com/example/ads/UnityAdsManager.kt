package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.ads.metadata.MetaData
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Official Unity Ads SDK (com.unity3d.ads:unity-ads:4.14.0) integration.
 *
 * Strictly adheres to:
 * - UNITY_TEST_MODE = false
 * - UNITY_GAME_ID_ANDROID = 800111836
 * - Uses standard standalone UnityAds.load(placementId, listener) without empty bidding options
 * - Child & teen privacy metadata committed BEFORE UnityAds.initialize()
 * - No eager interstitial/rewarded load on cold launch (loads on-demand for exams & voluntary rewards)
 * - Circuit-breaker when Unity Dashboard ad units are set to Header Bidding/Mediation (missing adMarkup/objectId)
 * - Interstitial frequency limits (min 3 min cooldown, max 4/hour), never during exams/launch/page flips
 * - Rewarded ads are strictly voluntary and ONLY grant reward on UnityAdsShowCompletionState.COMPLETED
 * - Zero fake ads and zero fake reward confirmations
 */
object UnityAdsManager {
    private const val TAG = "UnityAdsManager"

    const val UNITY_GAME_ID_ANDROID = "800111836"
    const val UNITY_TEST_MODE = false
    const val BANNER_AD_UNIT = "Banner_Android"
    const val INTERSTITIAL_AD_UNIT = "Interstitial_Android"
    const val REWARDED_AD_UNIT = "Rewarded_Android"

    private const val PREFS_NAME = "unity_ads_frequency_prefs"
    private const val KEY_LAST_INTERSTITIAL_MS = "last_interstitial_ms"
    private const val KEY_HOUR_WINDOW_START_MS = "hour_window_start_ms"
    private const val KEY_HOUR_COUNT = "hour_interstitial_count"

    // Frequency cap: at least 3 minutes between interstitials, max 4 per hour
    private const val INTERSTITIAL_COOLDOWN_MS = 3L * 60L * 1000L
    private const val MAX_INTERSTITIALS_PER_HOUR = 4
    private const val ONE_HOUR_MS = 60L * 60L * 1000L

    private const val BIDDING_HELP_MESSAGE =
        "Unity Dashboard Game ID $UNITY_GAME_ID_ANDROID ad units are set to Header Bidding/Mediation. Switch Mediation Partner to standalone Unity Ads (waterfall) to serve direct ads."

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    private val _interstitialReady = MutableStateFlow(false)
    val interstitialReady: StateFlow<Boolean> = _interstitialReady.asStateFlow()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private val _headerBiddingRequired = MutableStateFlow(false)
    val headerBiddingRequired: StateFlow<Boolean> = _headerBiddingRequired.asStateFlow()

    private val _statusMessage = MutableStateFlow("Initializing Unity Ads SDK…")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private var initAttempted = false
    private val interstitialLoading = AtomicBoolean(false)
    private val rewardedLoading = AtomicBoolean(false)

    private fun isHeaderBiddingError(message: String?): Boolean {
        val m = message?.lowercase() ?: return false
        return m.contains("admarkup") || m.contains("objectid") || m.contains("header bidding")
    }

    internal fun onBannerLoadError(message: String?) {
        if (isHeaderBiddingError(message)) {
            _headerBiddingRequired.value = true
            _statusMessage.value = BIDDING_HELP_MESSAGE
        }
    }

    fun applyPrivacyMetadata(context: Context, nonBehavioral: Boolean) {
        try {
            val appCtx = context.applicationContext
            // Mark traffic non-behavioral by default for Class 10 student / teen privacy compliance
            val userMeta = MetaData(appCtx)
            userMeta.set("user.nonbehavioral", nonBehavioral)
            userMeta.commit()

            val privacyMeta = MetaData(appCtx)
            privacyMeta.set("privacy.consent", !nonBehavioral)
            privacyMeta.commit()

            val gdprMeta = MetaData(appCtx)
            gdprMeta.set("gdpr.consent", !nonBehavioral)
            gdprMeta.commit()
        } catch (e: Exception) {
            Log.w(TAG, "Unable to commit Unity Ads privacy metadata: ${e.message}")
        }
    }

    fun initialize(context: Context, nonBehavioral: Boolean = true) {
        if (initAttempted || UnityAds.isInitialized) {
            if (UnityAds.isInitialized) {
                _isInitialized.value = true
                if (!_headerBiddingRequired.value) {
                    _statusMessage.value = "Unity Ads SDK ready (loads on demand)"
                }
            }
            return
        }
        initAttempted = true
        val appCtx = context.applicationContext

        // Commit teen/student privacy preferences BEFORE UnityAds.initialize()
        applyPrivacyMetadata(appCtx, nonBehavioral)

        try {
            UnityAds.initialize(
                appCtx,
                UNITY_GAME_ID_ANDROID,
                UNITY_TEST_MODE,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        Log.i(TAG, "Unity Ads initialized (Game ID $UNITY_GAME_ID_ANDROID, testMode=$UNITY_TEST_MODE)")
                        _isInitialized.value = true
                        _statusMessage.value = "Unity Ads SDK ready (loads on demand)"
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError,
                        message: String
                    ) {
                        Log.w(TAG, "Unity Ads init failed [$error]: $message")
                        _isInitialized.value = false
                        initAttempted = false
                        _statusMessage.value = "Ad service unavailable ($error)"
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Exception initializing Unity Ads: ${e.message}")
            initAttempted = false
            _statusMessage.value = "Ad service initialization error"
        }
    }

    /**
     * Preloads a standalone interstitial ad (invoked only when entering a mock/practice/LBA test,
     * never on app launch). Skips immediately if Unity Dashboard requires Header Bidding markup.
     */
    fun preloadInterstitial() {
        if (!UnityAds.isInitialized || _headerBiddingRequired.value || _interstitialReady.value) return
        if (!interstitialLoading.compareAndSet(false, true)) return
        try {
            UnityAds.load(
                INTERSTITIAL_AD_UNIT,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String) {
                        interstitialLoading.set(false)
                        Log.d(TAG, "Interstitial loaded: $placementId")
                        _interstitialReady.value = true
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String,
                        error: UnityAds.UnityAdsLoadError,
                        message: String
                    ) {
                        interstitialLoading.set(false)
                        _interstitialReady.value = false
                        if (error == UnityAds.UnityAdsLoadError.INVALID_ARGUMENT && isHeaderBiddingError(message)) {
                            _headerBiddingRequired.value = true
                            _statusMessage.value = BIDDING_HELP_MESSAGE
                            Log.i(TAG, "Interstitial skipped: placement requires Header Bidding markup on Unity Dashboard.")
                        } else {
                            Log.w(TAG, "Interstitial failed to load [$error]: $message")
                        }
                    }
                }
            )
        } catch (e: Exception) {
            interstitialLoading.set(false)
            Log.w(TAG, "Interstitial load error: ${e.message}")
            _interstitialReady.value = false
        }
    }

    fun preloadRewarded(
        onLoaded: (() -> Unit)? = null,
        onFailed: ((String) -> Unit)? = null
    ) {
        if (!UnityAds.isInitialized) {
            onFailed?.invoke("Ad service is still initializing. Please try again shortly.")
            return
        }
        if (_headerBiddingRequired.value) {
            onFailed?.invoke(BIDDING_HELP_MESSAGE)
            return
        }
        if (_rewardedReady.value) {
            onLoaded?.invoke()
            return
        }
        if (!rewardedLoading.compareAndSet(false, true)) {
            onFailed?.invoke("Loading rewarded advertisement… please wait a moment and try again.")
            return
        }
        try {
            UnityAds.load(
                REWARDED_AD_UNIT,
                object : IUnityAdsLoadListener {
                    override fun onUnityAdsAdLoaded(placementId: String) {
                        rewardedLoading.set(false)
                        Log.d(TAG, "Rewarded ad loaded: $placementId")
                        _rewardedReady.value = true
                        onLoaded?.invoke()
                    }

                    override fun onUnityAdsFailedToLoad(
                        placementId: String,
                        error: UnityAds.UnityAdsLoadError,
                        message: String
                    ) {
                        rewardedLoading.set(false)
                        _rewardedReady.value = false
                        if (error == UnityAds.UnityAdsLoadError.INVALID_ARGUMENT && isHeaderBiddingError(message)) {
                            _headerBiddingRequired.value = true
                            _statusMessage.value = BIDDING_HELP_MESSAGE
                            Log.i(TAG, "Rewarded ad skipped: placement requires Header Bidding markup on Unity Dashboard.")
                            onFailed?.invoke(BIDDING_HELP_MESSAGE)
                        } else {
                            Log.w(TAG, "Rewarded ad failed to load [$error]: $message")
                            onFailed?.invoke("No rewarded advertisement is currently available from Unity Ads ($error). Please try again shortly.")
                        }
                    }
                }
            )
        } catch (e: Exception) {
            rewardedLoading.set(false)
            Log.w(TAG, "Rewarded load error: ${e.message}")
            _rewardedReady.value = false
            onFailed?.invoke("Could not load rewarded advertisement right now. Please try again later.")
        }
    }

    private fun canShowInterstitialNow(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val lastShown = prefs.getLong(KEY_LAST_INTERSTITIAL_MS, 0L)
        if (now - lastShown < INTERSTITIAL_COOLDOWN_MS) return false

        val windowStart = prefs.getLong(KEY_HOUR_WINDOW_START_MS, 0L)
        val count = if (now - windowStart >= ONE_HOUR_MS) 0 else prefs.getInt(KEY_HOUR_COUNT, 0)
        return count < MAX_INTERSTITIALS_PER_HOUR
    }

    private fun recordInterstitialShown(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val windowStart = prefs.getLong(KEY_HOUR_WINDOW_START_MS, 0L)
        val editor = prefs.edit().putLong(KEY_LAST_INTERSTITIAL_MS, now)
        if (now - windowStart >= ONE_HOUR_MS) {
            editor.putLong(KEY_HOUR_WINDOW_START_MS, now).putInt(KEY_HOUR_COUNT, 1)
        } else {
            val prev = prefs.getInt(KEY_HOUR_COUNT, 0)
            editor.putInt(KEY_HOUR_COUNT, prev + 1)
        }
        editor.apply()
    }

    /**
     * Shows an interstitial ONLY after completing a full mock test, full practice/LBA test,
     * or completed study session — subject to strict frequency limits.
     * Never blocks user flow if ad is not loaded, capped, or unavailable.
     */
    fun showInterstitialAfterCompletion(
        activity: Activity?,
        onDismissed: () -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onDismissed()
            return
        }
        if (!UnityAds.isInitialized || _headerBiddingRequired.value || !_interstitialReady.value || !canShowInterstitialNow(activity)) {
            onDismissed()
            return
        }
        _interstitialReady.value = false
        try {
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    onDismissed()
                    return@runOnUiThread
                }
                UnityAds.show(
                    activity,
                    INTERSTITIAL_AD_UNIT,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowFailure(
                            placementId: String,
                            error: UnityAds.UnityAdsShowError,
                            message: String
                        ) {
                            Log.w(TAG, "Interstitial show failed [$error]: $message")
                            activity.runOnUiThread { onDismissed() }
                        }

                        override fun onUnityAdsShowStart(placementId: String) {
                            recordInterstitialShown(activity)
                        }

                        override fun onUnityAdsShowClick(placementId: String) {
                            Log.d(TAG, "Interstitial clicked")
                        }

                        override fun onUnityAdsShowComplete(
                            placementId: String,
                            state: UnityAds.UnityAdsShowCompletionState
                        ) {
                            activity.runOnUiThread { onDismissed() }
                        }
                    }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Exception showing interstitial: ${e.message}")
            onDismissed()
        }
    }

    /**
     * Shows a strictly voluntary rewarded ad (loads on-demand if not yet cached).
     * Grants reward ONLY when UnityAds reports UnityAdsShowCompletionState.COMPLETED.
     * Never grants a fake reward when skipped, unavailable, misconfigured, or offline.
     */
    fun showRewardedAdForBonusSet(
        activity: Activity?,
        onRewardGranted: () -> Unit,
        onNotCompleted: (String) -> Unit
    ) {
        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onNotCompleted("Unable to launch ad right now. Please try again.")
            return
        }
        if (!UnityAds.isInitialized) {
            initialize(activity)
            onNotCompleted("Ad service is still initializing. Please try again shortly.")
            return
        }
        if (_headerBiddingRequired.value) {
            onNotCompleted(BIDDING_HELP_MESSAGE)
            return
        }
        if (!_rewardedReady.value) {
            preloadRewarded(
                onLoaded = {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        presentLoadedRewardedAd(activity, onRewardGranted, onNotCompleted)
                    }
                },
                onFailed = { reason ->
                    activity.runOnUiThread { onNotCompleted(reason) }
                }
            )
            return
        }
        presentLoadedRewardedAd(activity, onRewardGranted, onNotCompleted)
    }

    private fun presentLoadedRewardedAd(
        activity: Activity,
        onRewardGranted: () -> Unit,
        onNotCompleted: (String) -> Unit
    ) {
        _rewardedReady.value = false
        try {
            activity.runOnUiThread {
                if (activity.isFinishing || activity.isDestroyed) {
                    onNotCompleted("Unable to launch ad right now. Please try again.")
                    return@runOnUiThread
                }
                UnityAds.show(
                    activity,
                    REWARDED_AD_UNIT,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowFailure(
                            placementId: String,
                            error: UnityAds.UnityAdsShowError,
                            message: String
                        ) {
                            Log.w(TAG, "Rewarded show failed [$error]: $message")
                            activity.runOnUiThread {
                                onNotCompleted("Advertisement could not be shown right now ($error). No reward was granted.")
                            }
                        }

                        override fun onUnityAdsShowStart(placementId: String) {
                            Log.d(TAG, "Rewarded ad started: $placementId")
                        }

                        override fun onUnityAdsShowClick(placementId: String) {
                            Log.d(TAG, "Rewarded ad clicked")
                        }

                        override fun onUnityAdsShowComplete(
                            placementId: String,
                            state: UnityAds.UnityAdsShowCompletionState
                        ) {
                            activity.runOnUiThread {
                                if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                    onRewardGranted()
                                } else {
                                    onNotCompleted("Ad was skipped before completion. Complete the full video to unlock the bonus practice set.")
                                }
                            }
                        }
                    }
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Exception showing rewarded ad: ${e.message}")
            onNotCompleted("Ad display error. Please try again later.")
        }
    }
}

/**
 * Non-intrusive Unity Banner Ad slot. Collapses to 0.dp whenever no real ad is loaded
 * (never renders fake ad placeholders or obscures app content).
 */
@Composable
fun UnityBannerAdSlot(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity ?: return
    val initialized by UnityAdsManager.isInitialized.collectAsStateWithLifecycle()
    val headerBiddingRequired by UnityAdsManager.headerBiddingRequired.collectAsStateWithLifecycle()
    var bannerLoaded by remember { mutableStateOf(false) }

    if (!initialized || headerBiddingRequired) return

    val bannerView = remember(activity) {
        BannerView(activity, UnityAdsManager.BANNER_AD_UNIT, UnityBannerSize(320, 50)).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            listener = object : BannerView.Listener() {
                override fun onBannerLoaded(bannerAdView: BannerView?) {
                    bannerLoaded = true
                }

                override fun onBannerFailedToLoad(bannerAdView: BannerView?, errorInfo: BannerErrorInfo?) {
                    val msg = errorInfo?.errorMessage
                    UnityAdsManager.onBannerLoadError(msg)
                    Log.w("UnityBanner", "Banner failed to load: $msg")
                    bannerLoaded = false
                }

                override fun onBannerClick(bannerAdView: BannerView?) {
                    Log.d("UnityBanner", "Banner clicked")
                }

                override fun onBannerLeftApplication(bannerAdView: BannerView?) {
                    Log.d("UnityBanner", "Banner left app")
                }
            }
            load()
        }
    }

    DisposableEffect(bannerView) {
        onDispose {
            try {
                bannerView.destroy()
            } catch (_: Exception) {
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(if (bannerLoaded) 52.dp else 0.dp)
            .testTag("unity_banner_slot"),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = { ctx ->
                FrameLayout(ctx).apply {
                    (bannerView.parent as? ViewGroup)?.removeView(bannerView)
                    addView(bannerView)
                }
            }
        )
    }
}
