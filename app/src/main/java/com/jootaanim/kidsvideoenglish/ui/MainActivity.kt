package com.jootaanim.kidsvideoenglish.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextUtils
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.doOnNextLayout
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.jootaanim.kidsvideoenglish.KidsVideoEnglishApp
import com.jootaanim.kidsvideoenglish.R
import com.jootaanim.kidsvideoenglish.ai.AiEngineFactory
import com.jootaanim.kidsvideoenglish.ai.AiProvider
import com.jootaanim.kidsvideoenglish.ai.AiSettings
import com.jootaanim.kidsvideoenglish.ai.ApiTranscriber
import com.jootaanim.kidsvideoenglish.ai.CallContext
import com.jootaanim.kidsvideoenglish.ai.ChatTurn
import com.jootaanim.kidsvideoenglish.ai.ConversationOrchestrator
import com.jootaanim.kidsvideoenglish.ai.GeminiModelPresets
import com.jootaanim.kidsvideoenglish.ai.ModelNames
import com.jootaanim.kidsvideoenglish.ai.OpenAiModelPresets
import com.jootaanim.kidsvideoenglish.ai.TurnOutcome
import com.jootaanim.kidsvideoenglish.data.AppPrefs
import com.jootaanim.kidsvideoenglish.data.ReviewSentence
import com.jootaanim.kidsvideoenglish.data.ReviewSummaryBuilder
import com.jootaanim.kidsvideoenglish.data.SessionRecord
import com.jootaanim.kidsvideoenglish.data.SessionStore
import com.jootaanim.kidsvideoenglish.databinding.ActivityMainBinding
import com.jootaanim.kidsvideoenglish.databinding.DialogContactBinding
import com.jootaanim.kidsvideoenglish.databinding.DialogFriendPickerBinding
import com.jootaanim.kidsvideoenglish.databinding.DialogTopicPickerBinding
import com.jootaanim.kidsvideoenglish.databinding.ItemChatChildBinding
import com.jootaanim.kidsvideoenglish.databinding.ItemChatCorrectionBinding
import com.jootaanim.kidsvideoenglish.databinding.ItemChatEndBinding
import com.jootaanim.kidsvideoenglish.databinding.ItemChatNoticeBinding
import com.jootaanim.kidsvideoenglish.databinding.ItemChatTutorBinding
import com.jootaanim.kidsvideoenglish.engine.AgeGroup
import com.jootaanim.kidsvideoenglish.engine.CorrectionEngine
import com.jootaanim.kidsvideoenglish.engine.EnglishLevel
import com.jootaanim.kidsvideoenglish.engine.FarewellPolicy
import com.jootaanim.kidsvideoenglish.engine.RepeatPracticeTracker
import com.jootaanim.kidsvideoenglish.engine.SmartConversationEngine
import com.jootaanim.kidsvideoenglish.engine.TopicCatalog
import com.jootaanim.kidsvideoenglish.engine.TopicId
import com.jootaanim.kidsvideoenglish.engine.TopicTranslator
import com.jootaanim.kidsvideoenglish.engine.TutorId
import com.jootaanim.kidsvideoenglish.reminder.ReminderSchedule
import com.jootaanim.kidsvideoenglish.reminder.ReminderScheduler
import com.jootaanim.kidsvideoenglish.reminder.ReminderSettings
import com.jootaanim.kidsvideoenglish.reminder.ReminderSettingsRepository
import com.jootaanim.kidsvideoenglish.reminder.ReminderNotifier
import com.jootaanim.kidsvideoenglish.security.Secrets
import com.jootaanim.kidsvideoenglish.security.SettingsRepository
import com.jootaanim.kidsvideoenglish.speech.AudioClipRecorder
import com.jootaanim.kidsvideoenglish.speech.SpeechController
import com.jootaanim.kidsvideoenglish.speech.TutorVoiceGender
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private enum class Screen { HOME, CALL, REVIEW_LIST, REVIEW_DETAIL, SETTINGS }

    private lateinit var binding: ActivityMainBinding
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var sessionStore: SessionStore
    private lateinit var speech: SpeechController
    private lateinit var callAnimator: CallAnimator
    private lateinit var micController: MicStateController
    private lateinit var reminderRepo: ReminderSettingsRepository
    private var adView: AdView? = null

    private var currentScreen = Screen.HOME
    private var selectedTutor = TutorId.EMMA
    private var selectedTopic = TopicId.SELF_INTRO
    private var selectedAgeGroup = AgeGroup.DEFAULT
    private var selectedLevel = EnglishLevel.DEFAULT
    // v1.2.2: one-screen picker of basic topics (no sub-topic step any more).
    private val topicChipIds = mutableMapOf<Int, TopicId>()
    private var updatingTopicChips = false
    // v1.2.1: the friend picker and the topic picker are one-screen popups. Their content views are
    // built once and reused, so selections survive every open/close and tests can drive the chips.
    private var friendPickerBinding: DialogFriendPickerBinding? = null
    private var topicPickerBinding: DialogTopicPickerBinding? = null
    private var friendPickerDialog: AlertDialog? = null
    private var topicPickerDialog: AlertDialog? = null
    private val dayChipIds = mutableMapOf<Int, Int>()
    private val speedChipIds = mutableMapOf<Int, Float>()
    private var updatingSpeedChips = false
    // v1.2.3: the age and level chips became two dropdown boxes (Spinners).
    private var updatingProfilePickers = false
    private var updatingReminderChips = false
    private var updatingReminderSwitch = false
    private var updatingSettings = false
    private var updatingModelPicker = false
    private var updatingChildName = false
    private var updatingCustomTopic = false
    private var userStoppedMicForTurn = false
    internal var autoMicStartAttempts: Int = 0
        private set

    private var reminderSettings = ReminderSettings()

    private var orchestrator: ConversationOrchestrator? = null
    private var callContext: CallContext? = null
    private val callSentences = mutableListOf<ReviewSentence>()
    private val callHistory = mutableListOf<ChatTurn>()
    private var callTurnIndex = 0
    /** v1.2.2: how many farewell exchanges happened in this call (capped at 2). */
    private var callFarewellCount = 0
    /** v1.2.2: true once the second (last) goodbye ended the conversation. */
    private var callConversationOver = false
    /** v1.2.2: the review saved when the conversation ended by itself. */
    private var endedSessionRecord: SessionRecord? = null
    private var callStartMillis = 0L
    private var callEnded = false
    private var callSaving = false
    private var callProcessing = false
    private var callSessionId = ""
    private var lastCorrected = ""
    private var lastPartialText = ""

    /** v1.2.1: consecutive empty/silent recognition attempts inside one turn. */
    private var speechRetryCount = 0
    private var micRetryRunnable: Runnable? = null
    /** Test hook: how many times the mic re-armed itself after a silent turn. */
    internal var micRetryArms: Int = 0
        private set

    /** v1.2.1: the accumulating call history (tutor lines, the child's words, corrections, notes). */
    private sealed interface ChatItem {
        data class Tutor(val en: String, val ko: String, val forceEnglish: Boolean) : ChatItem
        data class Child(val text: String) : ChatItem
        data class Correction(
            val original: String,
            val corrected: String,
            val tip: String,
            val repeatText: String
        ) : ChatItem

        data class Notice(val text: String) : ChatItem

        /** v1.2.2: end-of-conversation card with "start a new chat" / "see my review". */
        data object End : ChatItem
    }

    private class TutorBubbleRef(
        val en: TextView,
        val ko: TextView,
        val data: ChatItem.Tutor
    )

    private val chatItems = mutableListOf<ChatItem>()
    private val tutorBubbleRefs = mutableListOf<TutorBubbleRef>()
    private data class LiveCorrection(val original: String, val corrected: String, val tip: String)
    private var liveCorrection: LiveCorrection? = null
    private var lastRepeatProgress: String = ""

    /** v1.1.1: confirmed speech chunks collected until the child presses Send. */
    private var accumulatedTranscript = ""

    private lateinit var appPrefs: AppPrefs
    private val repeatTracker = RepeatPracticeTracker()
    /** Test hook: when set, startCall uses this orchestrator instead of building one from settings. */
    internal var orchestratorOverrideForTest: ConversationOrchestrator? = null
    private var lastTutorKo = ""
    private var lastTipKo = ""
    // v1.1.2: the raw English line currently in the tutor bubble and whether it is a correction
    // guide that must stay in English even when showEnglishText is OFF.
    private var lastTutorEnglish = ""
    private var lastTutorLineForceEnglish = false

    // v1.1.2: API high-precision speech recognition (OpenAI Whisper / Gemini) recording state.
    private var audioRecorder: AudioClipRecorder? = null

    private var currentDetail: SessionRecord? = null
    private lateinit var sessionAdapter: SessionListAdapter
    private lateinit var sentenceAdapter: SentenceAdapter

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startListening()
            } else {
                if (::micController.isInitialized) {
                    micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))
                }
                showMessage(getString(R.string.call_perm_needed))
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                updateReminderEnabled(true)
            } else {
                updatingReminderSwitch = true
                binding.screenSettings.switchReminder.isChecked = false
                updatingReminderSwitch = false
                showMessage(getString(R.string.reminder_perm_denied))
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        InsetsHelper.apply(binding.root)
        InsetsHelper.applySystemBarIcons(window, light = !isNightMode())

        settingsRepo = SettingsRepository(this)
        appPrefs = AppPrefs(this)
        sessionStore = SessionStore(this)
        reminderRepo = ReminderSettingsRepository(this)
        speech = SpeechController(applicationContext)
        selectedTutor = settingsRepo.selectedTutor()
        selectedTopic = settingsRepo.selectedTopic()
        selectedAgeGroup = settingsRepo.selectedAgeGroup()
        selectedLevel = settingsRepo.selectedLevel()
        reminderSettings = reminderRepo.load()
        callAnimator = CallAnimator(
            binding.screenCall.ivTutor,
            binding.screenCall.ringView,
            binding.screenCall.eqRow
        )

        setupBottomNav()
        setupCall()
        setupSettings()
        setupHome()
        setupReview()
        setupBanner()
        setupBackHandling()

        showScreen(Screen.HOME)
        refreshHome()
    }

    override fun onDestroy() {
        if (::micController.isInitialized) micController.stop()
        audioRecorder?.release()
        audioRecorder = null
        callAnimator.stop()
        speech.destroy()
        try {
            adView?.destroy()
        } catch (_: Throwable) {
        }
        super.onDestroy()
    }

    private fun isNightMode(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showMessage(message: String) {
        if (isFinishing || isDestroyed) return
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    // ---------------------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------------------

    private fun setupBottomNav() {
        binding.tabHome.setOnClickListener { onTabClick(Screen.HOME) }
        binding.tabReview.setOnClickListener { onTabClick(Screen.REVIEW_LIST) }
        binding.tabSettings.setOnClickListener { onTabClick(Screen.SETTINGS) }
    }

    private fun onTabClick(target: Screen) {
        if (callSaving) return
        if (isInCall()) {
            showMessage(getString(R.string.call_nav_locked))
            return
        }
        when (target) {
            Screen.HOME -> {
                showScreen(Screen.HOME)
                refreshHome()
            }
            Screen.REVIEW_LIST -> {
                showScreen(Screen.REVIEW_LIST)
                loadSessions()
            }
            Screen.SETTINGS -> {
                showScreen(Screen.SETTINGS)
                populateSettings()
            }
            else -> Unit
        }
    }

    private fun showScreen(screen: Screen) {
        currentScreen = screen
        binding.screenHome.root.visibility = if (screen == Screen.HOME) View.VISIBLE else View.GONE
        binding.screenCall.root.visibility = if (screen == Screen.CALL) View.VISIBLE else View.GONE
        binding.screenReviewList.root.visibility = if (screen == Screen.REVIEW_LIST) View.VISIBLE else View.GONE
        binding.screenReviewDetail.root.visibility = if (screen == Screen.REVIEW_DETAIL) View.VISIBLE else View.GONE
        binding.screenSettings.root.visibility = if (screen == Screen.SETTINGS) View.VISIBLE else View.GONE
        updateNavHighlight(screen)
    }

    private fun updateNavHighlight(screen: Screen) {
        val activeTab = when (screen) {
            Screen.HOME -> 0
            Screen.REVIEW_LIST, Screen.REVIEW_DETAIL -> 1
            Screen.SETTINGS -> 2
            Screen.CALL -> -1
        }
        val colors = ContextCompat.getColorStateList(this, R.color.primary)
        val secondary = ContextCompat.getColor(this, R.color.text_secondary)
        val primary = ContextCompat.getColor(this, R.color.primary)
        val locked = screen == Screen.CALL
        val alpha = if (locked) 0.35f else 1f
        binding.tabHome.alpha = alpha
        binding.tabReview.alpha = alpha
        binding.tabSettings.alpha = alpha
        tintTab(binding.ivTabHome, binding.tvTabHome, activeTab == 0, primary, secondary, colors)
        tintTab(binding.ivTabReview, binding.tvTabReview, activeTab == 1, primary, secondary, colors)
        tintTab(binding.ivTabSettings, binding.tvTabSettings, activeTab == 2, primary, secondary, colors)
    }

    private fun tintTab(
        icon: android.widget.ImageView,
        label: android.widget.TextView,
        selected: Boolean,
        primary: Int,
        secondary: Int,
        @Suppress("UNUSED_PARAMETER") unused: ColorStateList?
    ) {
        val color = if (selected) primary else secondary
        icon.setColorFilter(color)
        label.setTextColor(color)
    }

    private fun setupBackHandling() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    currentScreen == Screen.CALL -> endCall()
                    currentScreen != Screen.HOME -> {
                        if (!callSaving) {
                            showScreen(Screen.HOME)
                            refreshHome()
                        }
                    }
                    else -> {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })
    }

    private fun isInCall(): Boolean = currentScreen == Screen.CALL && !callEnded && callContext != null

    // ---------------------------------------------------------------------
    // Banner (free + AdMob only)
    // ---------------------------------------------------------------------

    private fun setupBanner() {
        if (KidsVideoEnglishApp.isRobolectric()) {
            binding.bannerSlot.visibility = View.GONE
            return
        }
        try {
            val view = AdView(this)
            view.setAdSize(AdSize.BANNER)
            view.adUnitId = Ads.BANNER_UNIT_ID
            view.adListener = object : AdListener() {
                override fun onAdLoaded() {
                    binding.bannerSlot.visibility = View.VISIBLE
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    binding.bannerSlot.visibility = View.GONE
                }
            }
            binding.bannerSlot.addView(view)
            adView = view
            view.loadAd(AdRequest.Builder().build())
        } catch (t: Throwable) {
            binding.bannerSlot.visibility = View.GONE
        }
    }

    // ---------------------------------------------------------------------
    // Home: pastel hero, 8 tutor cards, custom topic → categories → situations
    // ---------------------------------------------------------------------

    private fun setupHome() {
        val home = binding.screenHome
        home.btnStart.setOnClickListener { startCall() }
        home.cardFriendPicker.setOnClickListener { showFriendPicker() }
        home.cardTopicPicker.setOnClickListener { showTopicPicker() }
        ensureFriendPicker()
        setupHomeTopicSelector()
        applyProfileSelection()
        applyTutorSelection()
        refreshKidPill()
    }

    private data class TutorCardRef(val card: MaterialCardView, val name: TextView)

    private val tutorCards = mutableMapOf<TutorId, TutorCardRef>()

    /** Pastel card background for each of the 8 3D friends. */
    private fun tutorPastelColor(tutor: TutorId): Int = ContextCompat.getColor(
        this,
        when (tutor) {
            TutorId.EMMA -> R.color.pastel_pink
            TutorId.LEO -> R.color.pastel_sky
            TutorId.MIA -> R.color.pastel_yellow
            TutorId.MAX -> R.color.pastel_mint
            TutorId.COCO -> R.color.pastel_cream
            TutorId.BORI -> R.color.pastel_lime
            TutorId.RUBY -> R.color.pastel_peach
            TutorId.MOMO -> R.color.pastel_lilac
        }
    )

    // ---------------------------------------------------------------------
    // v1.2.1 friend picker: one popup, all 8 friends, no horizontal scrolling
    // ---------------------------------------------------------------------

    private fun ensureFriendPicker(): DialogFriendPickerBinding {
        friendPickerBinding?.let { return it }
        val dialogBinding = DialogFriendPickerBinding.inflate(layoutInflater)
        friendPickerBinding = dialogBinding
        buildFriendGrid(dialogBinding)
        return dialogBinding
    }

    /**
     * Lays the 8 friends out as a 2-column × 4-row grid so every friend is visible at once and the
     * child never has to swipe sideways to discover more.
     */
    private fun buildFriendGrid(dialogBinding: DialogFriendPickerBinding) {
        val grid = dialogBinding.friendGrid
        grid.removeAllViews()
        tutorCards.clear()
        val gap = dp(8)
        val rowParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        for (pair in TutorId.entries.chunked(2)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(rowParams).apply { topMargin = gap }
            }
            pair.forEachIndexed { index, tutor ->
                val card = buildTutorCard(tutor)
                row.addView(
                    card,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                        if (index == 0) marginEnd = gap
                    }
                )
            }
            if (pair.size == 1) {
                // Keep the single card at half width instead of stretching it.
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                )
            }
            grid.addView(row)
        }
        applyTutorSelection()
    }

    private fun buildTutorCard(tutor: TutorId): MaterialCardView {
        val navy = ContextCompat.getColor(this, R.color.navy)
        val unselectedStroke = ContextCompat.getColor(this, R.color.pastel_card_stroke)
        val card = MaterialCardView(this).apply {
            radius = dp(20).toFloat()
            cardElevation = 0f
            setCardBackgroundColor(tutorPastelColor(tutor))
            strokeColor = unselectedStroke
            strokeWidth = dp(1)
            isClickable = true
            isFocusable = true
            contentDescription = tutorName(tutor)
            setOnClickListener {
                selectTutor(tutor)
                friendPickerDialog?.dismiss()
            }
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(6), dp(8), dp(6), dp(8))
        }
        val image = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(62), dp(62))
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(tutorImage(tutor))
            contentDescription = tutorName(tutor)
        }
        val name = TextView(this).apply {
            text = tutorName(tutor)
            textSize = 13f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(navy)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            gravity = Gravity.CENTER_HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(5) }
        }
        content.addView(image)
        content.addView(name)
        card.addView(content)
        tutorCards[tutor] = TutorCardRef(card, name)
        return card
    }

    /** Opens the one-screen friend popup (all 8 friends in a 2×4 grid). */
    private fun showFriendPicker() {
        val dialogBinding = ensureFriendPicker()
        applyTutorSelection()
        detachFromParent(dialogBinding.root)
        friendPickerDialog?.dismiss()
        friendPickerDialog = MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Kids_PastelDialog)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.picker_close, null)
            .create()
            .also { it.show() }
    }

    /** The picker content views are reused, so they must leave their old dialog window first. */
    private fun detachFromParent(view: View) {
        (view.parent as? ViewGroup)?.removeView(view)
    }

    internal fun closePickersForTest() {
        friendPickerDialog?.dismiss()
        topicPickerDialog?.dismiss()
    }

    internal val friendPickerContentForTest: View
        get() = ensureFriendPicker().root

    internal fun isFriendPickerShowing(): Boolean = friendPickerDialog?.isShowing == true

    /**
     * v1.2.2: home topic selector — no sub-topic step any more. The custom input stays on the
     * home screen and the popup shows the full list of basic topics on one screen, so the child
     * can tap any everyday topic right away.
     */
    private fun setupHomeTopicSelector() {
        val home = binding.screenHome
        updatingCustomTopic = true
        home.etCustomTopic.setText(appPrefs.customTopic)
        updatingCustomTopic = false
        home.etCustomTopic.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updatingCustomTopic) return
                val topic = s?.toString()?.trim().orEmpty()
                appPrefs.customTopic = topic
                updateTopicPreview()
                applyTopicSelection()
            }
        })
        selectedTopic = settingsRepo.selectedTopic()
        ensureTopicPicker()
        applyTopicSelection()
        updateTopicPreview()
        updateTopicPickerLabels()
    }

    private fun isKoreanLocale(): Boolean =
        resources.configuration.locales[0].language.equals("ko", ignoreCase = true)

    /** Text shown on a topic chip: emoji + localized topic title ("🦕 공룡"). */
    private fun topicChipText(topic: TopicId): String =
        "${TopicCatalog.emoji(topic)} ${getString(topicTitleRes(topic))}"

    private fun styleTopicChip(chip: Chip) {
        val surface = ContextCompat.getColor(this, R.color.pastel_cream)
        val outline = ContextCompat.getColor(this, R.color.pastel_card_stroke)
        val selectedStroke = ContextCompat.getColor(this, R.color.chip_selected_stroke)
        val navy = ContextCompat.getColor(this, R.color.navy)
        chip.isCheckable = true
        chip.isCheckedIconVisible = false
        chip.chipBackgroundColor = ColorStateList.valueOf(surface)
        chip.chipStrokeColor = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(selectedStroke, outline)
        )
        chip.chipStrokeWidth = 1.2f * resources.displayMetrics.density
        chip.rippleColor = ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
        chip.setTextColor(navy)
        chip.chipCornerRadius = dp(14).toFloat()
        chip.textSize = 13.5f
        chip.chipStartPadding = dp(10).toFloat()
        chip.chipEndPadding = dp(10).toFloat()
        chip.chipMinHeight = dp(40).toFloat()
        chip.setTextStartPadding(0f)
        chip.setTextEndPadding(0f)
        chip.setEnsureMinTouchTargetSize(false)
        chip.typeface = Typeface.DEFAULT_BOLD
    }

    /** v1.2.2: the one-screen basic topic picker content (built once, reused by every open). */
    private fun ensureTopicPicker(): DialogTopicPickerBinding {
        topicPickerBinding?.let { return it }
        val dialogBinding = DialogTopicPickerBinding.inflate(layoutInflater)
        topicPickerBinding = dialogBinding
        buildTopicChips(dialogBinding)
        applyTopicSelection()
        updateTopicPickerLabels()
        return dialogBinding
    }

    /** Opens the one-screen topic popup: every basic topic of [TopicCatalog] at once. */
    private fun showTopicPicker() {
        val dialogBinding = ensureTopicPicker()
        applyTopicSelection()
        updateTopicPickerLabels()
        detachFromParent(dialogBinding.root)
        topicPickerDialog?.dismiss()
        topicPickerDialog = MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_Kids_PastelDialog)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.picker_close, null)
            .create()
            .also { it.show() }
    }

    internal val topicPickerContentForTest: View
        get() = ensureTopicPicker().root

    internal fun isTopicPickerShowing(): Boolean = topicPickerDialog?.isShowing == true

    private fun buildTopicChips(dialogBinding: DialogTopicPickerBinding) {
        val group = dialogBinding.chipGroupTopics
        group.removeAllViews()
        topicChipIds.clear()
        updatingTopicChips = true
        for (meta in TopicCatalog.all) {
            val chip = Chip(this).apply { id = View.generateViewId() }
            styleTopicChip(chip)
            chip.text = topicChipText(meta.id)
            chip.contentDescription = getString(topicTitleRes(meta.id))
            chip.isChecked = meta.id == selectedTopic && appPrefs.customTopic.isBlank()
            topicChipIds[chip.id] = meta.id
            group.addView(chip)
        }
        applyTopicChipFills(group)
        updatingTopicChips = false
        group.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingTopicChips) return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val topic = topicChipIds[id] ?: return@setOnCheckedStateChangeListener
            applyTopicChipFills(group)
            selectTopic(topic)
        }
    }

    /** Picks a basic topic, saves it and clears any custom topic typed on Home. */
    private fun selectTopic(topic: TopicId) {
        selectedTopic = topic
        settingsRepo.saveSelectedTopic(topic)
        if (appPrefs.customTopic.isNotBlank()) {
            appPrefs.customTopic = ""
            updatingCustomTopic = true
            binding.screenHome.etCustomTopic.setText("")
            updatingCustomTopic = false
            updateTopicPreview()
        }
        updateTopicPickerLabels()
        topicPickerDialog?.dismiss()
    }

    /** Repaints the topic chips after a selection (single-colour fill per chip). */
    private fun applyTopicChipFills(group: com.google.android.material.chip.ChipGroup) {
        val surface = ContextCompat.getColor(this, R.color.pastel_cream)
        val checkedBg = ContextCompat.getColor(this, R.color.pastel_sky)
        for (index in 0 until group.childCount) {
            val chip = group.getChildAt(index) as? Chip ?: continue
            chip.chipBackgroundColor = ColorStateList.valueOf(
                if (chip.isChecked) checkedBg else surface
            )
        }
    }

    private fun applyTopicSelection() {
        updatingTopicChips = true
        val group = topicPickerBinding?.chipGroupTopics ?: return
        val target = if (appPrefs.customTopic.isBlank()) {
            topicChipIds.entries.firstOrNull { it.value == selectedTopic }?.key
        } else {
            null
        }
        if (target != null) group.check(target) else group.clearCheck()
        applyTopicChipFills(group)
        updatingTopicChips = false
    }

    /** The selected topic label shown on the home picker row and inside the popup. */
    private fun currentTopicLabel(): String {
        val custom = appPrefs.customTopic
        if (custom.isNotBlank()) {
            val translation = TopicTranslator.translate(custom)
            return if (TopicTranslator.containsHangul(custom)) {
                "${custom} → ${translation.english}"
            } else {
                translation.english
            }
        }
        return topicChipText(selectedTopic)
    }

    /** Mirrors the current friend/topic choice onto the home rows and the popup headings. */
    private fun updateTopicPickerLabels() {
        val home = binding.screenHome
        val label = currentTopicLabel()
        home.tvTopicPickerValue.text = if (label.isBlank()) {
            getString(R.string.home_topic_picker_none)
        } else {
            getString(R.string.home_topic_picker_value, label)
        }
        topicPickerBinding?.tvTopicPickerSelected?.text = if (label.isBlank()) {
            getString(R.string.home_topic_picker_none)
        } else {
            getString(R.string.home_topic_picker_value, label)
        }
    }

    /** Tiny English preview badge under the custom input when Korean is typed (e.g. "→ sledding"). */
    private fun updateTopicPreview() {
        val home = binding.screenHome
        val raw = appPrefs.customTopic
        if (raw.isBlank() || !TopicTranslator.containsHangul(raw)) {
            home.tvTopicPreview.visibility = View.GONE
            home.tvTopicPreview.text = ""
            updateTopicPickerLabels()
            return
        }
        val translation = TopicTranslator.translate(raw)
        home.tvTopicPreview.visibility = View.VISIBLE
        home.tvTopicPreview.text = if (translation.matched) {
            getString(R.string.home_topic_preview, translation.english)
        } else {
            getString(R.string.home_topic_preview_fallback, translation.english)
        }
        updateTopicPickerLabels()
    }

    internal val topicPreviewTextForTest: String
        get() = binding.screenHome.tvTopicPreview.text?.toString().orEmpty()

    internal fun topicChipForTest(topic: TopicId): Chip? {
        val target = topicChipIds.entries.firstOrNull { it.value == topic }?.key ?: return null
        return topicPickerBinding?.chipGroupTopics?.findViewById(target)
    }

    internal fun topicChipTextsForTest(): List<String> =
        topicPickerBinding?.chipGroupTopics?.let { group ->
            (0 until group.childCount).map { (group.getChildAt(it) as Chip).text.toString() }
        } ?: emptyList()


    /**
     * v1.2.1: every selectable chip in Settings follows the pastel language of the home screen -
     * soft sky when checked, white with a warm stroke when not.
     */
    private fun styleChoiceChip(chip: Chip) {
        val checked = intArrayOf(android.R.attr.state_checked)
        val normal = intArrayOf()
        val bg = ColorStateList(
            arrayOf(checked, normal),
            intArrayOf(
                ContextCompat.getColor(this, R.color.pastel_sky),
                ContextCompat.getColor(this, R.color.surface)
            )
        )
        val text = ColorStateList(
            arrayOf(checked, normal),
            intArrayOf(
                ContextCompat.getColor(this, R.color.navy),
                ContextCompat.getColor(this, R.color.text_primary)
            )
        )
        val outline = ColorStateList(
            arrayOf(checked, normal),
            intArrayOf(
                ContextCompat.getColor(this, R.color.chip_selected_stroke),
                ContextCompat.getColor(this, R.color.outline)
            )
        )
        chip.isCheckable = true
        chip.isCheckedIconVisible = false
        chip.chipBackgroundColor = bg
        chip.setTextColor(text)
        chip.chipStrokeColor = outline
        chip.chipStrokeWidth = 1.5f * resources.displayMetrics.density
        chip.chipCornerRadius = dp(16).toFloat()
        chip.textSize = 12.5f
        chip.chipStartPadding = dp(6).toFloat()
        chip.chipEndPadding = dp(6).toFloat()
        chip.chipMinHeight = dp(32).toFloat()
        chip.setTextStartPadding(0f)
        chip.setTextEndPadding(0f)
        chip.setEnsureMinTouchTargetSize(false)
    }

    /**
     * v1.2.3: the child's age and English level are two tidy dropdown boxes (Spinners) side by
     * side in the Settings child-info card. Same SettingsRepository keys and same selection state
     * as the old chips — only the look changed.
     */
    private fun buildProfilePickers() {
        val s = binding.screenSettings
        updatingProfilePickers = true

        val ageLabels = AgeGroup.entries.map { ageShortLabel(it) }
        s.spAgePicker.adapter = ArrayAdapter(this, R.layout.item_profile_spinner, ageLabels).also {
            it.setDropDownViewResource(R.layout.item_profile_spinner_dropdown)
        }
        val levelLabels = EnglishLevel.entries.map { levelLabel(it) }
        s.spLevelPicker.adapter = ArrayAdapter(this, R.layout.item_profile_spinner, levelLabels).also {
            it.setDropDownViewResource(R.layout.item_profile_spinner_dropdown)
        }

        s.spAgePicker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (updatingProfilePickers) return
                if (s.spAgePicker.selectedItemPosition != position) return
                val age = AgeGroup.entries.getOrNull(position) ?: return
                if (age == selectedAgeGroup) return
                selectedAgeGroup = age
                settingsRepo.saveSelectedAgeGroup(age)
                applyProfileSelection()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        s.spLevelPicker.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (updatingProfilePickers) return
                if (s.spLevelPicker.selectedItemPosition != position) return
                val level = EnglishLevel.entries.getOrNull(position) ?: return
                if (level == selectedLevel) return
                selectedLevel = level
                settingsRepo.saveSelectedLevel(level)
                applyProfileSelection()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        updatingProfilePickers = false
    }

    /**
     * Reflects [selectedAgeGroup] / [selectedLevel] in the dropdown boxes and in the soft box that
     * explains what the chosen level and age change. v1.2.3: the old repeated summary line is gone
     * — only the real difference text stays.
     */
    private fun applyProfileSelection() {
        updatingProfilePickers = true
        val s = binding.screenSettings
        val agePosition = AgeGroup.entries.indexOf(selectedAgeGroup)
        if (s.spAgePicker.selectedItemPosition != agePosition) {
            s.spAgePicker.setSelection(agePosition, false)
        }
        val levelPosition = EnglishLevel.entries.indexOf(selectedLevel)
        if (s.spLevelPicker.selectedItemPosition != levelPosition) {
            s.spLevelPicker.setSelection(levelPosition, false)
        }
        updatingProfilePickers = false
        s.tvLevelMeaning.text = levelDiffLabel(selectedLevel)
    }

    private fun refreshKidPill() {
        val name = appPrefs.childName.trim()
        binding.screenHome.tvKidPill.text = if (name.isNotEmpty()) {
            name
        } else {
            getString(R.string.home_kid_pill_default)
        }
    }

    private fun selectTutor(tutor: TutorId) {
        selectedTutor = tutor
        settingsRepo.saveSelectedTutor(tutor)
        applyTutorSelection()
    }

    private fun applyTutorSelection() {
        val selectedStroke = ContextCompat.getColor(this, R.color.pastel_border)
        val unselectedStroke = ContextCompat.getColor(this, R.color.pastel_card_stroke)
        for ((tutor, ref) in tutorCards) {
            val isSelected = tutor == selectedTutor
            ref.card.strokeColor = if (isSelected) selectedStroke else unselectedStroke
            ref.card.strokeWidth = dp(if (isSelected) 2 else 1)
        }

        val home = binding.screenHome
        home.tvHeroFriend.text = getString(R.string.home_today_friend, tutorName(selectedTutor))
        home.tvHeroSubtitle.text = getString(R.string.home_hero_subtitle, tutorName(selectedTutor))
        home.ivHeroTutor.setImageResource(tutorImage(selectedTutor))
        home.ivHeroTutor.contentDescription = tutorName(selectedTutor)
        home.ivPickerAvatar.setImageResource(tutorImage(selectedTutor))
        home.tvFriendPickerValue.text = getString(
            R.string.home_friend_picker_value,
            tutorName(selectedTutor)
        )

        val call = binding.screenCall
        call.ivTutor.setImageResource(tutorImage(selectedTutor))
        call.ivTutor.contentDescription = tutorName(selectedTutor)
    }

    /** Test hook: the card for each tutor inside the one-screen friend popup. */
    internal fun tutorCardForTest(tutor: TutorId): View? = tutorCards[tutor]?.card

    internal fun tutorGridForTest(): ViewGroup? = friendPickerBinding?.friendGrid

    private fun refreshHome() {
        val home = binding.screenHome
        val settings = settingsRepo.load()
        home.tvEngineStatus.text = if (settings.provider != AiProvider.BUILT_IN && settings.apiKey.isNotBlank()) {
            getString(R.string.home_engine_ai, settings.provider.displayName, settings.resolvedModel)
        } else {
            getString(R.string.home_engine_builtin)
        }
        refreshKidPill()
        applyProfileSelection()
        applyTutorSelection()
        applyTopicSelection()
        updateTopicPreview()
        updateTopicPickerLabels()
    }

    private fun sessionMeta(session: SessionRecord): String {
        val sentences = getString(R.string.review_sentence_count, session.sentences.size)
        val corrected = getString(R.string.review_corrected_count, session.correctedCount)
        val extra = mutableListOf<String>()
        if (session.ageGroup.isNotBlank()) extra += ageShortLabel(AgeGroup.fromKey(session.ageGroup))
        if (session.level.isNotBlank()) extra += levelLabel(EnglishLevel.fromKey(session.level))
        return if (extra.isEmpty()) {
            "$sentences · $corrected"
        } else {
            "$sentences · $corrected · ${extra.joinToString(" · ")}"
        }
    }

    private fun ageShortLabel(age: AgeGroup): String = getString(
        when (age) {
            AgeGroup.AGE_6_7 -> R.string.age_6_7
            AgeGroup.AGE_8_9 -> R.string.age_8_9
            AgeGroup.AGE_10_11 -> R.string.age_10_11
            AgeGroup.AGE_12_13 -> R.string.age_12_13
        }
    )

    private fun levelLabel(level: EnglishLevel): String = getString(
        when (level) {
            EnglishLevel.STARTER -> R.string.level_starter
            EnglishLevel.BEGINNER -> R.string.level_beginner
            EnglishLevel.INTERMEDIATE -> R.string.level_intermediate
        }
    )

    /**
     * v1.2.3: what the currently chosen level really changes in the conversation (basic and AI
     * mode), shown inside the Settings child-info explanation box.
     */
    private fun levelDiffLabel(level: EnglishLevel): String = getString(
        when (level) {
            EnglishLevel.STARTER -> R.string.level_diff_starter
            EnglishLevel.BEGINNER -> R.string.level_diff_beginner
            EnglishLevel.INTERMEDIATE -> R.string.level_diff_intermediate
        }
    )

    private fun topicTitleRes(topic: TopicId): Int = when (topic) {
        TopicId.SELF_INTRO -> R.string.topic_self_intro
        TopicId.COLORS_NUMBERS -> R.string.topic_colors_numbers
        TopicId.ANIMALS -> R.string.topic_animals
        TopicId.TOYS_PLAY -> R.string.topic_toys_play
        TopicId.WEATHER_SEASONS -> R.string.topic_weather_seasons
        TopicId.FEELINGS -> R.string.topic_feelings
        TopicId.MY_HOME -> R.string.topic_my_home
        TopicId.FAVORITES -> R.string.topic_favorites
        TopicId.FAMILY -> R.string.topic_family
        TopicId.BIRTHDAY_PARTY -> R.string.topic_birthday_party
        TopicId.SCHOOL -> R.string.topic_school
        TopicId.FRIENDS -> R.string.topic_friends
        TopicId.FOOD -> R.string.topic_food
        TopicId.HOBBIES -> R.string.topic_hobbies
        TopicId.WEEKEND_PLANS -> R.string.topic_weekend_plans
        TopicId.TRAVEL -> R.string.topic_travel
        TopicId.DREAMS -> R.string.topic_dreams
        TopicId.BOOKS_MOVIES -> R.string.topic_books_movies
        TopicId.GAMES_CODING -> R.string.topic_games_coding
        TopicId.ENVIRONMENT -> R.string.topic_environment
        TopicId.WORLD_CULTURE -> R.string.topic_world_culture
        TopicId.SPACE_SCIENCE -> R.string.topic_space_science
        TopicId.MINI_DEBATE -> R.string.topic_mini_debate
        TopicId.WINTER_PLAY -> R.string.topic_winter_play
        TopicId.SUMMER_BEACH -> R.string.topic_summer_beach
        TopicId.DINOSAURS -> R.string.topic_dinosaurs
        TopicId.MUSIC_DANCE -> R.string.topic_music_dance
        TopicId.SHOPPING -> R.string.topic_shopping
        TopicId.HEALTH_BODY -> R.string.topic_health_body
        TopicId.TRANSPORT -> R.string.topic_transport
        TopicId.COOKING_BAKING -> R.string.topic_cooking_baking
        TopicId.ROBOTS_SCIENCE -> R.string.topic_robots_science
        TopicId.ART_CRAFT -> R.string.topic_art_craft
        TopicId.NATURE_INSECTS -> R.string.topic_nature_insects
        TopicId.FREE_TALK -> R.string.topic_free_talk
    }

    private fun tutorImage(tutor: TutorId): Int = when (tutor) {
        TutorId.EMMA -> R.drawable.tutor_emma
        TutorId.LEO -> R.drawable.tutor_leo
        TutorId.MIA -> R.drawable.tutor_mia
        TutorId.MAX -> R.drawable.tutor_max
        TutorId.COCO -> R.drawable.tutor_coco
        TutorId.BORI -> R.drawable.tutor_bori
        TutorId.RUBY -> R.drawable.tutor_ruby
        TutorId.MOMO -> R.drawable.tutor_momo
    }

    private fun tutorNameRes(tutor: TutorId): Int = when (tutor) {
        TutorId.EMMA -> R.string.tutor_emma_name
        TutorId.LEO -> R.string.tutor_leo_name
        TutorId.MIA -> R.string.tutor_mia_name
        TutorId.MAX -> R.string.tutor_max_name
        TutorId.COCO -> R.string.tutor_coco_name
        TutorId.BORI -> R.string.tutor_bori_name
        TutorId.RUBY -> R.string.tutor_ruby_name
        TutorId.MOMO -> R.string.tutor_momo_name
    }

    private fun tutorShortRes(tutor: TutorId): Int = when (tutor) {
        TutorId.EMMA -> R.string.tutor_emma_short
        TutorId.LEO -> R.string.tutor_leo_short
        TutorId.MIA -> R.string.tutor_mia_short
        TutorId.MAX -> R.string.tutor_max_short
        TutorId.COCO -> R.string.tutor_coco_short
        TutorId.BORI -> R.string.tutor_bori_short
        TutorId.RUBY -> R.string.tutor_ruby_short
        TutorId.MOMO -> R.string.tutor_momo_short
    }

    private fun tutorVoiceGender(tutor: TutorId): TutorVoiceGender =
        if (tutor.isMaleVoice) TutorVoiceGender.MALE else TutorVoiceGender.FEMALE

    private fun tutorName(tutor: TutorId): String = getString(tutorNameRes(tutor))

    // ---------------------------------------------------------------------
    // Video call
    // ---------------------------------------------------------------------

    private fun setupCall() {
        val call = binding.screenCall
        micController = MicStateController(
            context = this,
            btnMic = call.btnMic,
            micPulse = call.micPulse,
            micLevelRow = call.micLevelRow,
            badgeWrap = call.micBadgeWrap,
            badgeDot = call.micBadgeDot,
            badgeText = call.tvCallStatus
        )
        micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))

        call.btnEndCall.setOnClickListener { endCall() }
        call.btnMic.setOnClickListener { onMicClick() }
        call.btnSend.setOnClickListener { onSendClick() }
        call.btnClear.setOnClickListener { onClearClick() }
        call.etInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                refreshSendButton()
            }
        })
        call.etInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND || actionId == EditorInfo.IME_ACTION_DONE) {
                onSendClick()
                true
            } else {
                false
            }
        }
        call.btnReplay.setOnClickListener {
            if (repeatTracker.isActive) {
                speakRepeatTarget()
            } else if (lastCorrected.isNotBlank() && !callEnded) {
                speakTutor(lastCorrected)
            }
        }
        call.btnSkipRepeat.setOnClickListener { onSkipRepeat() }
        call.btnCloseCorrection.setOnClickListener { onSkipRepeat() }
    }

    internal val currentMicState: MicState
        get() = micController.state

    internal val micControllerForTest: MicStateController
        get() = micController

    internal val isMicPulseAnimating: Boolean
        get() = micController.isListeningAnimationRunning

    private fun startCall() {
        if (isInCall() || callSaving) return
        val topic = selectedTopic
        val tutor = selectedTutor
        val childName = appPrefs.childName
        // v1.2.2: the session topic comes from the custom input (Korean is translated to English)
        // or from the chosen basic topic. Raw Hangul never reaches the tutor line.
        val rawCustom = appPrefs.customTopic.trim()
        val translation = if (rawCustom.isNotBlank()) TopicTranslator.translate(rawCustom) else null
        val topicTitle: String
        val callHeaderTitle: String
        val customEnglish: String
        val customRaw: String
        val customKorean: String
        when {
            translation != null -> {
                topicTitle = translation.display
                callHeaderTitle = translation.display
                customEnglish = translation.english
                customRaw = rawCustom
                customKorean = rawCustom
            }
            else -> {
                topicTitle = getString(topicTitleRes(topic))
                callHeaderTitle = topicChipText(topic)
                customEnglish = ""
                customRaw = ""
                customKorean = ""
            }
        }
        val ctx = CallContext(
            tutorId = tutor,
            topicId = topic,
            topicTitle = topicTitle,
            ageGroup = selectedAgeGroup,
            level = selectedLevel,
            customTopic = customEnglish,
            childName = childName,
            customTopicRaw = customRaw,
            customTopicKo = customKorean
        )
        val settings = settingsRepo.load()
        val builtOrchestrator = orchestratorOverrideForTest ?: ConversationOrchestrator(
            corrector = CorrectionEngine(),
            smart = SmartConversationEngine(),
            ai = AiEngineFactory.create(settings)
        )
        orchestrator = builtOrchestrator
        callContext = ctx
        callSentences.clear()
        callHistory.clear()
        callTurnIndex = 0
        callStartMillis = System.currentTimeMillis()
        callSessionId = "session_$callStartMillis"
        callEnded = false
        callSaving = false
        callProcessing = false
        callFarewellCount = 0
        callConversationOver = false
        endedSessionRecord = null
        lastCorrected = ""
        lastPartialText = ""
        accumulatedTranscript = ""
        userStoppedMicForTurn = false
        speechRetryCount = 0
        repeatTracker.skip()
        lastTutorKo = ""
        lastTipKo = ""
        lastTutorEnglish = ""
        lastTutorLineForceEnglish = false
        liveCorrection = null

        val call = binding.screenCall
        clearChatHistory()
        call.cardCorrection.visibility = View.GONE
        call.cardLiveCaption.visibility = View.GONE
        call.etInput.setText("")
        updateRepeatUi()
        refreshSendButton()
        call.tvCallTopic.text = callHeaderTitle
        call.tvTutorBadge.text = getString(
            R.string.call_tutor_meta,
            tutorName(tutor),
            ageShortLabel(selectedAgeGroup),
            levelLabel(selectedLevel)
        )
        call.ivTutor.setImageResource(tutorImage(tutor))
        call.btnEndCall.isEnabled = true
        call.btnMic.isEnabled = true
        call.btnMic.alpha = 1f
        call.etInput.isEnabled = true
        micController.render(MicState.IDLE, tutorName = tutorName(tutor))
        applyTutorSelection()

        val opening = builtOrchestrator.opening(ctx)
        renderTutorLine(opening.en, opening.ko)
        showScreen(Screen.CALL)
        refreshSendButton()
        callAnimator.startBreathing()
        speakTutor(opening.en)
    }

    /** Korean tokens allowed inside English lines: only the child's own name (e.g. "Hi, 은성!"). */
    private fun englishKeepTokens(): List<String> {
        val name = appPrefs.childName.trim()
        return if (name.isEmpty()) emptyList() else listOf(name)
    }

    // ---------------------------------------------------------------------
    // v1.2.1: the call screen keeps every line. Tutor lines, the child's own words, correction
    // cards and little notes stack up in one scrollable history instead of replacing each other.
    // ---------------------------------------------------------------------

    private fun clearChatHistory() {
        chatItems.clear()
        tutorBubbleRefs.clear()
        binding.screenCall.chatList.removeAllViews()
        binding.screenCall.chatList.addView(binding.screenCall.cardCorrection)
        binding.screenCall.cardCorrection.visibility = View.GONE
    }

    /**
     * Appends one history entry. The newest tutor line owns the `tvTutorLine` ids (so the current
     * line is always the one the UI reads) and older ones keep their text without ids.
     */
    private fun appendChatItem(item: ChatItem) {
        val list = binding.screenCall.chatList
        val inflater = LayoutInflater.from(this)
        when (item) {
            is ChatItem.Tutor -> {
                val itemBinding = ItemChatTutorBinding.inflate(inflater, list, false)
                // Only the newest tutor line carries the canonical ids.
                tutorBubbleRefs.lastOrNull()?.let { previous ->
                    previous.en.id = View.NO_ID
                    previous.ko.id = View.NO_ID
                }
                itemBinding.tvChatTutorLine.id = R.id.tvTutorLine
                itemBinding.tvChatTutorLineKo.id = R.id.tvTutorLineKo
                list.addView(itemBinding.root)
                val ref = TutorBubbleRef(itemBinding.tvChatTutorLine, itemBinding.tvChatTutorLineKo, item)
                tutorBubbleRefs += ref
                renderTutorBubble(ref)
                itemBinding.root.setOnClickListener {
                    if (isInCall() && !callEnded && item.en.isNotBlank() && !repeatTracker.isActive) {
                        speakTutor(item.en)
                    }
                }
            }
            is ChatItem.Child -> {
                val itemBinding = ItemChatChildBinding.inflate(inflater, list, false)
                itemBinding.tvChatChildText.text = item.text
                list.addView(itemBinding.root)
            }
            is ChatItem.Correction -> {
                val itemBinding = ItemChatCorrectionBinding.inflate(inflater, list, false)
                itemBinding.tvChatCorrectionOriginal.text = item.original
                itemBinding.tvChatCorrectionCorrected.text = item.corrected
                if (item.tip.isBlank()) {
                    itemBinding.tvChatCorrectionTip.visibility = View.GONE
                } else {
                    itemBinding.tvChatCorrectionTip.visibility = View.VISIBLE
                    itemBinding.tvChatCorrectionTip.text = item.tip
                }
                if (item.repeatText.isBlank()) {
                    itemBinding.tvChatCorrectionRepeat.visibility = View.GONE
                } else {
                    itemBinding.tvChatCorrectionRepeat.visibility = View.VISIBLE
                    itemBinding.tvChatCorrectionRepeat.text = item.repeatText
                }
                list.addView(itemBinding.root)
            }
            is ChatItem.Notice -> {
                val itemBinding = ItemChatNoticeBinding.inflate(inflater, list, false)
                itemBinding.root.text = item.text
                list.addView(itemBinding.root)
            }
            is ChatItem.End -> {
                // v1.2.2: the chat ended after the last goodbye — offer a fresh chat or the review.
                val itemBinding = ItemChatEndBinding.inflate(inflater, list, false)
                itemBinding.btnNewConversation.setOnClickListener {
                    if (!callSaving) startCall()
                }
                itemBinding.btnViewReview.setOnClickListener { endCall() }
                list.addView(itemBinding.root)
            }
        }
        scrollCallToBottom()
    }

    /** Applies the Korean / English-text preferences to one tutor bubble. */
    private fun renderTutorBubble(ref: TutorBubbleRef) {
        val data = ref.data
        if (data.en.isBlank()) {
            ref.en.visibility = View.GONE
        } else {
            ref.en.visibility = View.VISIBLE
            if (appPrefs.showEnglishText || data.forceEnglish) {
                ref.en.text = data.en
                ref.en.setTextColor(ContextCompat.getColor(this, R.color.navy))
            } else {
                ref.en.text = getString(R.string.call_listen_only_hint)
                ref.en.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            }
        }
        if (data.ko.isBlank() || !appPrefs.showKoreanTranslation) {
            ref.ko.visibility = View.GONE
        } else {
            ref.ko.visibility = View.VISIBLE
            ref.ko.text = data.ko
        }
    }

    /**
     * v1.1.2: [forceEnglish] marks correction guidance (the "Almost! Try saying …" line and repeat
     * feedback) which must always be shown in English even when the English-text setting is OFF.
     * v1.2.0: the English line is sanitised so Korean topic words never appear inside it.
     * v1.2.1: the line is appended to the call history instead of replacing the previous bubble.
     */
    private fun renderTutorLine(english: String, korean: String, forceEnglish: Boolean = false) {
        val safeEnglish = TopicTranslator.ensureEnglishOnly(english, englishKeepTokens())
        lastTutorEnglish = safeEnglish
        lastTutorKo = korean
        lastTutorLineForceEnglish = forceEnglish
        appendChatItem(ChatItem.Tutor(safeEnglish, korean, forceEnglish))
    }

    /** Re-applies the language toggles to everything already said in this call. */
    private fun applyTranslationVisibility() {
        tutorBubbleRefs.forEach { renderTutorBubble(it) }
        applyCorrectionTipVisibility()
    }

    private fun applyCorrectionTipVisibility() {
        val call = binding.screenCall
        val tip = liveCorrection?.tip.orEmpty()
        if (tip.isBlank() || !appPrefs.showKoreanTranslation) {
            call.tvTip.visibility = View.GONE
        } else {
            call.tvTip.visibility = View.VISIBLE
            call.tvTip.text = tip
        }
    }
    private fun speakTutor(text: String, slowdown: Float = 1f) {
        val safeText = TopicTranslator.ensureEnglishOnly(text, englishKeepTokens())
        if (safeText.isBlank()) return
        val tutor = selectedTutor
        if (micController.state != MicState.LISTENING) {
            micController.render(MicState.SPEAKING, tutorName = tutorName(tutor))
        }
        callAnimator.setSpeaking(true)
        speech.speak(
            text = safeText,
            gender = tutorVoiceGender(tutor),
            preferredPitch = tutor.pitch,
            preferredRate = effectiveRateFor(tutor, slowdown),
            onStart = {
                if (!callEnded) {
                    callAnimator.setSpeaking(true)
                    if (micController.state != MicState.LISTENING) {
                        micController.render(MicState.SPEAKING, tutorName = tutorName(tutor))
                    }
                }
            },
            onDone = {
                if (!callEnded) {
                    callAnimator.setSpeaking(false)
                    if (micController.state == MicState.SPEAKING) {
                        micController.render(MicState.IDLE, tutorName = tutorName(tutor))
                    }
                    autoStartMicIfEnabled()
                }
            },
            onUnavailable = {
                if (!callEnded) {
                    callAnimator.setSpeaking(false)
                    if (micController.state != MicState.LISTENING) {
                        micController.render(
                            MicState.IDLE,
                            statusOverride = getString(R.string.call_tts_unavailable),
                            tutorName = tutorName(tutor)
                        )
                    }
                    autoStartMicIfEnabled()
                }
            }
        )
    }

    /**
     * v1.1.1: with autoMicOnStart ON (default) the mic comes back on after the tutor finishes
     * speaking so the child never has to tap the mic every turn. Sending still requires Send.
     */
    private fun autoStartMicIfEnabled() {
        if (!appPrefs.autoMicOnStart) return
        if (!isInCall() || callEnded || callSaving || isFinishing || isDestroyed) return
        if (userStoppedMicForTurn) return
        if (callProcessing) return
        if (micController.state == MicState.LISTENING || micController.state == MicState.THINKING) return
        autoMicStartAttempts++
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    /** Test hook: runs the same auto-start check the tutor's TTS completion triggers. */
    internal fun onTutorSpeechFinishedForTest() {
        autoStartMicIfEnabled()
    }

    private fun onMicClick() {
        if (!isInCall()) return
        if (micController.state == MicState.LISTENING) {
            // Manual pause: stop the recognizer but keep what was said in the buffer so the child can
            // continue talking or press Send. Never auto-send.
            userStoppedMicForTurn = true
            val recorder = audioRecorder
            if (appPrefs.useApiStt && recorder != null && recorder.isRecording) {
                // API STT mode: stop the clip, transcribe it into the send buffer (no auto-send).
                val audio = recorder.stop()
                transcribeRecordingToBuffer(audio)
                return
            }
            speech.stopListening()
            foldPartialIntoAccumulated()
            if (accumulatedTranscript.isNotBlank()) {
                showBufferedCaption()
                renderIdleWithBuffer()
            } else {
                hideLiveCaption()
                micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))
                binding.screenCall.btnMic.text = getString(R.string.call_mic)
            }
            refreshSendButton()
            return
        }
        if (callProcessing || micController.state == MicState.THINKING) return
        userStoppedMicForTurn = false
        speechRetryCount = 0
        cancelMicRetry()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (!isInCall() || callProcessing) return
        cancelMicRetry()
        speech.stopSpeaking()
        callAnimator.setSpeaking(false)
        lastPartialText = ""
        // v1.1.2: API high-precision STT when enabled and an OpenAI/Gemini key is connected;
        // otherwise (or if recording cannot start) use the device SpeechRecognizer.
        if (appPrefs.useApiStt && ApiTranscriber.create(settingsRepo.load()) != null) {
            if (startApiRecording()) return
        }
        startDeviceListening()
    }

    /** Records a clip for OpenAI Whisper / Gemini transcription, keeping the mic UI alive. */
    private fun startApiRecording(): Boolean {
        val recorder = audioRecorder ?: AudioClipRecorder(applicationContext).also { audioRecorder = it }
        micController.render(MicState.LISTENING, tutorName = tutorName(selectedTutor))
        val call = binding.screenCall
        call.cardLiveCaption.visibility = View.VISIBLE
        call.tvLiveCaptionLabel.text = getString(R.string.call_live_caption_label)
        call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        call.tvLiveCaption.text = getString(R.string.call_stt_recording_hint)
        refreshSendButton()
        val started = recorder.start(
            onAmplitude = { rmsDb ->
                if (!callEnded && micController.state == MicState.LISTENING) micController.onRmsChanged(rmsDb)
            },
            onMaxDuration = {
                // 20 s recording guard: stop, transcribe into the buffer and let the child continue.
                if (!callEnded && recorder.isRecording) {
                    val audio = recorder.stop()
                    transcribeRecordingToBuffer(audio)
                }
            }
        )
        if (!started) {
            hideLiveCaption()
            micController.render(
                MicState.IDLE,
                statusOverride = getString(R.string.call_listen_error),
                tutorName = tutorName(selectedTutor)
            )
            binding.screenCall.btnMic.text = getString(R.string.call_mic)
            return false
        }
        return true
    }

    private fun startDeviceListening() {
        micController.render(MicState.LISTENING, tutorName = tutorName(selectedTutor))
        showLiveCaptionListening()
        refreshSendButton()
        speech.listen(
            // v1.1.2: during Repeat After Me practice, pass the corrected sentence as a hint so the
            // recognizer picks the candidate closest to it instead of a random misheard word.
            targetHint = repeatTracker.target.takeIf { it.isNotBlank() },
            onResult = { text -> if (!callEnded) onFinalSpeechResult(text) },
            onError = { if (!callEnded) onSpeechError() },
            onReadyForSpeech = {
                if (!callEnded && micController.state == MicState.LISTENING) {
                    micController.render(MicState.LISTENING, tutorName = tutorName(selectedTutor))
                }
            },
            onBeginningOfSpeech = {
                if (!callEnded && micController.state == MicState.LISTENING) {
                    micController.render(MicState.LISTENING, tutorName = tutorName(selectedTutor))
                }
            },
            onRmsChanged = { rms ->
                if (!callEnded && micController.state == MicState.LISTENING) {
                    micController.onRmsChanged(rms)
                }
            },
            onEndOfSpeech = {
                // Keep listening until the final result (or pause) arrives; a short pause while the
                // child is thinking must not look like the tutor is already answering.
            },
            onPartialResult = { partial ->
                if (!callEnded) handlePartialTranscript(partial)
            }
        )
    }

    /**
     * v1.1.2: sends the recorded clip to the configured AI provider (OpenAI Whisper or Gemini),
     * then sends the transcribed English text straight into the conversation.
     */
    private fun transcribeRecordingAndSend(audio: ByteArray?, typed: String) {
        val transcriber = ApiTranscriber.create(settingsRepo.load())
        if (audio == null || audio.isEmpty() || transcriber == null) {
            if (typed.isNotBlank()) submitUtterance(typed) else onApiTranscriptionFailed()
            return
        }
        if (callEnded || callProcessing) return
        callProcessing = true
        micController.render(
            MicState.THINKING,
            statusOverride = getString(R.string.call_stt_recognizing),
            tutorName = tutorName(selectedTutor)
        )
        refreshSendButton()
        lifecycleScope.launch {
            val text = try {
                transcriber.transcribe(audio)
            } catch (e: CancellationException) {
                callProcessing = false
                throw e
            } catch (e: Exception) {
                null
            }?.trim().orEmpty()
            if (callEnded) {
                callProcessing = false
                refreshSendButton()
                return@launch
            }
            val message = when {
                text.isNotBlank() && typed.isNotBlank() -> "$text $typed"
                text.isNotBlank() -> text
                else -> typed
            }
            callProcessing = false
            if (message.isBlank()) {
                onApiTranscriptionFailed()
            } else {
                submitUtterance(message)
            }
        }
    }

    /** Mic-tap pause in API STT mode: transcribe the clip into the send buffer without sending. */
    private fun transcribeRecordingToBuffer(audio: ByteArray?) {
        val transcriber = ApiTranscriber.create(settingsRepo.load())
        if (audio == null || audio.isEmpty() || transcriber == null) {
            onApiTranscriptionFailed()
            return
        }
        if (callEnded || callProcessing) return
        callProcessing = true
        micController.render(
            MicState.THINKING,
            statusOverride = getString(R.string.call_stt_recognizing),
            tutorName = tutorName(selectedTutor)
        )
        refreshSendButton()
        lifecycleScope.launch {
            val text = try {
                transcriber.transcribe(audio)
            } catch (e: CancellationException) {
                callProcessing = false
                throw e
            } catch (e: Exception) {
                null
            }?.trim().orEmpty()
            callProcessing = false
            if (callEnded) {
                refreshSendButton()
                return@launch
            }
            if (text.isBlank()) {
                onApiTranscriptionFailed()
            } else {
                appendAccumulated(text)
                showBufferedCaption()
                renderIdleWithBuffer()
                refreshSendButton()
            }
        }
    }

    /** API transcription returned nothing: tell the child briefly and let the mic start again. */
    private fun onApiTranscriptionFailed() {
        callProcessing = false
        micController.render(
            MicState.IDLE,
            statusOverride = getString(R.string.call_stt_failed),
            tutorName = tutorName(selectedTutor)
        )
        binding.screenCall.btnMic.text = getString(R.string.call_mic)
        showMessage(getString(R.string.call_stt_failed))
        refreshSendButton()
    }

    private fun showLiveCaptionListening() {
        val call = binding.screenCall
        call.cardLiveCaption.visibility = View.VISIBLE
        call.tvLiveCaptionLabel.text = getString(R.string.call_live_caption_label)
        val buffered = joinedSpeechBuffer()
        if (buffered.isNotBlank()) {
            call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
            call.tvLiveCaption.text = buffered
        } else {
            call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
            call.tvLiveCaption.text = getString(R.string.call_live_caption_hint)
        }
    }

    private fun hideLiveCaption() {
        binding.screenCall.cardLiveCaption.visibility = View.GONE
    }

    /** Accumulated confirmed chunks plus the current partial, joined with single spaces. */
    private fun joinedSpeechBuffer(): String =
        listOf(accumulatedTranscript.trim(), lastPartialText.trim())
            .filter { it.isNotEmpty() }
            .joinToString(" ")

    private fun foldPartialIntoAccumulated() {
        val partial = lastPartialText.trim()
        if (partial.isNotEmpty()) {
            appendAccumulated(partial)
        }
        lastPartialText = ""
    }

    private fun appendAccumulated(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        accumulatedTranscript = if (accumulatedTranscript.isBlank()) {
            trimmed
        } else {
            accumulatedTranscript.trim() + " " + trimmed
        }
    }

    /** Shows the whole buffered sentence in the caption card while waiting for Send. */
    private fun showBufferedCaption() {
        val call = binding.screenCall
        val buffered = joinedSpeechBuffer()
        if (buffered.isBlank()) {
            hideLiveCaption()
            return
        }
        call.cardLiveCaption.visibility = View.VISIBLE
        call.tvLiveCaptionLabel.text = getString(R.string.call_live_caption_final_label)
        call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        call.tvLiveCaption.text = buffered
    }

    /**
     * Live partial recognition result: shows accumulated text + the current partial immediately in
     * the "what I'm saying" caption card. A blank partial is ignored so the text never flickers.
     */
    internal fun handlePartialTranscript(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        lastPartialText = trimmed
        val call = binding.screenCall
        call.cardLiveCaption.visibility = View.VISIBLE
        call.tvLiveCaptionLabel.text = getString(R.string.call_live_caption_label)
        call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        call.tvLiveCaption.text = joinedSpeechBuffer()
        refreshSendButton()
    }

    /**
     * Final recognized chunk: appended to the send buffer (never auto-sent). The child decides when
     * to press Send, and can keep talking to append more.
     */
    internal fun handleFinalTranscript(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        appendAccumulated(trimmed)
        lastPartialText = ""
        val call = binding.screenCall
        call.cardLiveCaption.visibility = View.VISIBLE
        call.tvLiveCaptionLabel.text = getString(R.string.call_live_caption_final_label)
        call.tvLiveCaption.setTextColor(ContextCompat.getColor(this, R.color.text_primary))
        call.tvLiveCaption.text = accumulatedTranscript
        refreshSendButton()
    }

    private fun onFinalSpeechResult(text: String) {
        if (text.isNotBlank()) {
            speechRetryCount = 0
            cancelMicRetry()
        }
        handleFinalTranscript(text)
        if (accumulatedTranscript.isNotBlank()) {
            renderIdleWithBuffer()
        } else {
            micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))
        }
        refreshSendButton()
    }

    /**
     * v1.2.1: a silent / failed recognition never moves the conversation on. Everything the child
     * already said stays in the send buffer, and when nothing was heard the tutor asks them to try
     * again, the mic button turns into "Say again" and the mic re-arms itself (at most twice) so a
     * child who does not know to tap anything is still heard on the same turn.
     */
    private fun onSpeechError() {
        val wasListening = micController.state == MicState.LISTENING || speech.isListening
        foldPartialIntoAccumulated()
        if (accumulatedTranscript.isNotBlank()) {
            showBufferedCaption()
            renderIdleWithBuffer()
            refreshSendButton()
            return
        }
        hideLiveCaption()
        micController.render(
            MicState.IDLE,
            statusOverride = getString(R.string.call_listen_error),
            tutorName = tutorName(selectedTutor)
        )
        binding.screenCall.btnMic.text = getString(R.string.call_mic_retry)
        if (speechRetryCount == 0 && isInCall()) {
            appendChatItem(ChatItem.Notice(getString(R.string.call_retry_prompt)))
        }
        refreshSendButton()
        if (wasListening && speechRetryCount < MAX_SPEECH_RETRIES) {
            speechRetryCount++
            scheduleMicRetry(900L * speechRetryCount)
        }
    }

    /** Re-arms the microphone after a silent turn, keeping the same conversation turn. */
    private fun scheduleMicRetry(delayMs: Long) {
        cancelMicRetry()
        if (!isInCall() || callEnded || userStoppedMicForTurn) return
        val runnable = Runnable {
            micRetryRunnable = null
            if (!isInCall() || callEnded || callProcessing || callSaving) return@Runnable
            if (userStoppedMicForTurn) return@Runnable
            if (micController.state == MicState.LISTENING || micController.state == MicState.THINKING) return@Runnable
            micRetryArms++
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                startListening()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
        micRetryRunnable = runnable
        binding.screenCall.root.postDelayed(runnable, delayMs)
    }

    private fun cancelMicRetry() {
        micRetryRunnable?.let { binding.screenCall.root.removeCallbacks(it) }
        micRetryRunnable = null
    }

    /** IDLE mic state that keeps the buffered sentence and offers "Keep talking" on the mic button. */
    private fun renderIdleWithBuffer() {
        val hasBuffer = accumulatedTranscript.isNotBlank()
        micController.render(
            MicState.IDLE,
            statusOverride = if (hasBuffer) getString(R.string.call_speech_buffered_hint) else null,
            tutorName = tutorName(selectedTutor)
        )
        binding.screenCall.btnMic.text = getString(
            if (hasBuffer) R.string.call_continue_speaking else R.string.call_mic
        )
    }

    /** Test hook: drives the mic state UI exactly as the recognizer callbacks do. */
    internal fun applyMicStateForTest(state: MicState, statusOverride: String? = null) {
        micController.render(state, statusOverride, tutorName = tutorName(selectedTutor))
    }

    internal val accumulatedTranscriptForTest: String
        get() = accumulatedTranscript

    internal val callTurnIndexForTest: Int
        get() = callTurnIndex

    internal fun onFinalSpeechResultForTest(text: String) {
        onFinalSpeechResult(text)
    }

    internal val lastTutorEnglishForTest: String
        get() = lastTutorEnglish

    /** v1.2.2: how many goodbye exchanges happened and whether the chat already ended. */
    internal val callFarewellCountForTest: Int
        get() = callFarewellCount

    internal val isConversationOverForTest: Boolean
        get() = callConversationOver

    internal val endedSessionForTest: SessionRecord?
        get() = endedSessionRecord

    internal val lastTutorLineForceEnglishForTest: Boolean
        get() = lastTutorLineForceEnglish

    internal fun onSpeechErrorForTest() {
        onSpeechError()
    }

    internal val chatItemCountForTest: Int
        get() = chatItemsRenderedCount()

    private fun chatItemsRenderedCount(): Int = binding.screenCall.chatList.childCount

    internal fun tutorBubbleTextsForTest(): List<String> = tutorBubbleRefs.map { it.en.text?.toString().orEmpty() }

    internal fun childBubbleTextsForTest(): List<String> {
        val list = binding.screenCall.chatList
        val out = mutableListOf<String>()
        for (index in 0 until list.childCount) {
            val child = list.getChildAt(index)
            val text = child.findViewById<TextView>(R.id.tvChatChildText) ?: continue
            out += text.text?.toString().orEmpty()
        }
        return out
    }

    /** Send is enabled only when there is buffered speech or typed text, and no turn is in flight. */
    private fun refreshSendButton() {
        val call = binding.screenCall
        val hasText = joinedSpeechBuffer().isNotBlank() || call.etInput.text?.toString()?.isNotBlank() == true
        val canSend = hasText && isInCall() && !callProcessing && !callConversationOver && micController.state != MicState.THINKING
        call.btnSend.isEnabled = canSend
        call.btnSend.alpha = if (canSend) 1f else 0.45f
        val canClear = hasText && isInCall() && !callProcessing && !callConversationOver
        call.btnClear.isEnabled = canClear
        call.btnClear.alpha = if (canClear) 1f else 0.45f
    }

    /**
     * The ONLY place a child's utterance is sent. Stops the recognizer if it is still on, combines
     * buffered speech (accumulated + partial) with any typed text, clears the buffers and sends once.
     */
    private fun onSendClick() {
        if (!isInCall() || callEnded || callProcessing) return
        if (micController.state == MicState.THINKING) return
        userStoppedMicForTurn = false
        cancelMicRetry()
        // v1.1.2: in API STT mode Send stops the recording, transcribes it and sends right away.
        val recorder = audioRecorder
        if (appPrefs.useApiStt && recorder != null && recorder.isRecording) {
            val typed = binding.screenCall.etInput.text?.toString()?.trim().orEmpty()
            val audio = recorder.stop()
            accumulatedTranscript = ""
            lastPartialText = ""
            binding.screenCall.etInput.setText("")
            hideLiveCaption()
            transcribeRecordingAndSend(audio, typed)
            return
        }
        if (micController.state == MicState.LISTENING) {
            speech.stopListening()
        }
        // Always include the in-progress partial chunk with the confirmed ones.
        foldPartialIntoAccumulated()
        val spoken = joinedSpeechBuffer()
        val typed = binding.screenCall.etInput.text?.toString()?.trim().orEmpty()
        val message = when {
            spoken.isNotBlank() && typed.isNotBlank() -> "$spoken $typed"
            spoken.isNotBlank() -> spoken
            else -> typed
        }
        if (message.isBlank()) {
            refreshSendButton()
            return
        }
        accumulatedTranscript = ""
        lastPartialText = ""
        binding.screenCall.etInput.setText("")
        hideLiveCaption()
        submitUtterance(message)
    }

    private fun onClearClick() {
        if (!isInCall() || callProcessing) return
        // API STT mode: cancel the recording and delete its temporary clip.
        if (audioRecorder?.isRecording == true) {
            audioRecorder?.cancel()
        }
        if (micController.state == MicState.LISTENING) {
            userStoppedMicForTurn = true
            speech.stopListening()
            renderIdleWithBuffer()
        }
        cancelMicRetry()
        accumulatedTranscript = ""
        lastPartialText = ""
        binding.screenCall.etInput.setText("")
        hideLiveCaption()
        refreshSendButton()
    }

    private fun submitUtterance(text: String) {
        val ctx = callContext ?: return
        val active = orchestrator ?: return
        val message = text.trim()
        if (message.isEmpty()) return
        if (callEnded || callProcessing || callConversationOver) return
        callProcessing = true
        speechRetryCount = 0
        cancelMicRetry()
        micController.render(MicState.THINKING, tutorName = tutorName(selectedTutor))
        refreshSendButton()
        // v1.1.1: while "Repeat After Me" practice is active, the child's Send is scored against
        // the corrected sentence instead of going to the conversation engine.
        if (repeatTracker.isActive) {
            handleRepeatAttempt(message)
            return
        }
        val childFarewell = FarewellPolicy.isFarewell(message)
        // v1.2.2: the goodbye exchange is capped at two. Once the tutor has already said goodbye,
        // the child's next goodbye gets one short final line and the conversation ends cleanly —
        // no AI call and no farewell loop.
        if (childFarewell && callFarewellCount >= 1) {
            callProcessing = false
            finishWithLastFarewell(message, ctx, active)
            return
        }
        appendChatItem(ChatItem.Child(message))
        lifecycleScope.launch {
            try {
                // v1.2.2: the first goodbye gets one fixed, short goodbye back in both offline and
                // AI mode, so the model can never start a goodbye chain.
                val outcome: TurnOutcome = if (childFarewell) {
                    val first = FarewellPolicy.firstFarewell(ctx.childName)
                    TurnOutcome(
                        tutorReply = first.en,
                        tutorReplyKo = first.ko,
                        original = message,
                        corrected = message,
                        needsCorrection = false,
                        meaningKo = "",
                        tipKo = "",
                        tipEn = "",
                        engine = active.activeEngineName(),
                        fallbackNotice = false
                    )
                } else {
                    active.respond(message, ctx, callHistory.toList(), callTurnIndex)
                }
                if (callEnded) return@launch
                // v1.2.1: a turn always ends with something the tutor says. If the engine hands
                // back an empty line, the offline script's next question is used instead.
                var reply = outcome.tutorReply.trim()
                if (reply.isBlank()) reply = active.nextOfflineQuestion(ctx, callTurnIndex).en
                if (reply.isBlank()) reply = getString(R.string.call_no_answer)
                var replyKo = outcome.tutorReplyKo

                // v1.2.2: count every goodbye exchange (child or tutor). The second one is the last.
                val tutorFarewell = FarewellPolicy.isFarewell(reply)
                if (childFarewell || tutorFarewell) {
                    if (callFarewellCount >= 1) {
                        val last = FarewellPolicy.lastFarewell(ctx.childName)
                        reply = last.en
                        replyKo = last.ko
                        recordFarewellTurn(message, outcome, reply, replyKo, ctx)
                        renderLastFarewell(reply, replyKo)
                        enterConversationOver()
                        return@launch
                    }
                    callFarewellCount = FarewellPolicy.nextFarewellCount(
                        callFarewellCount,
                        childFarewell,
                        tutorFarewell
                    )
                }
                callHistory += ChatTurn(ChatTurn.CHILD, message)
                callHistory += ChatTurn(ChatTurn.TUTOR, reply)
                callSentences += ReviewSentence(
                    original = outcome.original.ifBlank { message },
                    corrected = outcome.corrected.ifBlank { outcome.original.ifBlank { message } },
                    meaningKo = outcome.meaningKo,
                    tipKo = outcome.tipKo,
                    changed = outcome.needsCorrection,
                    tutorLine = reply,
                    tutorLineKo = replyKo,
                    atMillis = System.currentTimeMillis()
                )
                callTurnIndex++
                hideLiveCaption()
                if (outcome.needsCorrection && outcome.corrected.isNotBlank()) {
                    beginCorrectionTurn(outcome, reply)
                } else {
                    repeatTracker.skip()
                    updateRepeatUi()
                    freezeLiveCorrection()
                    renderTutorLine(reply, replyKo)
                    if (outcome.fallbackNotice) showMessage(getString(R.string.call_ai_fallback))
                    speakTutor(reply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!callEnded) {
                    hideLiveCaption()
                    micController.render(
                        MicState.IDLE,
                        statusOverride = getString(R.string.call_listen_error),
                        tutorName = tutorName(selectedTutor)
                    )
                    // The turn must not silently disappear: the child is asked to try again.
                    appendChatItem(ChatItem.Notice(getString(R.string.call_retry_prompt)))
                }
            } finally {
                callProcessing = false
                refreshSendButton()
            }
        }
    }

    /** v1.2.2: the child said goodbye again after one goodbye — answer with the last farewell. */
    private fun finishWithLastFarewell(message: String, ctx: CallContext, active: ConversationOrchestrator) {
        val last = FarewellPolicy.lastFarewell(ctx.childName)
        val outcome = TurnOutcome(
            tutorReply = last.en,
            tutorReplyKo = last.ko,
            original = message,
            corrected = message,
            needsCorrection = false,
            meaningKo = "",
            tipKo = "",
            tipEn = "",
            engine = active.activeEngineName(),
            fallbackNotice = false
        )
        callProcessing = true
        appendChatItem(ChatItem.Child(message))
        recordFarewellTurn(message, outcome, last.en, last.ko, ctx)
        renderLastFarewell(last.en, last.ko)
        enterConversationOver()
    }

    private fun recordFarewellTurn(
        message: String,
        outcome: TurnOutcome,
        reply: String,
        replyKo: String,
        ctx: CallContext
    ) {
        callHistory += ChatTurn(ChatTurn.CHILD, message)
        callHistory += ChatTurn(ChatTurn.TUTOR, reply)
        callSentences += ReviewSentence(
            original = outcome.original.ifBlank { message },
            corrected = outcome.corrected.ifBlank { outcome.original.ifBlank { message } },
            meaningKo = outcome.meaningKo,
            tipKo = outcome.tipKo,
            changed = false,
            tutorLine = reply,
            tutorLineKo = replyKo,
            atMillis = System.currentTimeMillis()
        )
        callTurnIndex++
        callFarewellCount = FarewellPolicy.nextFarewellCount(callFarewellCount, true, true)
        callProcessing = false
        hideLiveCaption()
        repeatTracker.skip()
        updateRepeatUi()
        freezeLiveCorrection()
    }

    private fun renderLastFarewell(reply: String, replyKo: String) {
        renderTutorLine(reply, replyKo)
        speakTutor(reply)
    }

    /**
     * v1.2.2: after the last goodbye the conversation is over. The call stays on screen with a
     * "start a new chat / see my review" card, input and mic are disabled, and the session is
     * saved quietly so the review note is never lost.
     */
    private fun enterConversationOver() {
        if (callEnded || callSaving) return
        callConversationOver = true
        callEnded = true
        callSaving = true
        cancelMicRetry()
        speech.stopListening()
        hideLiveCaption()
        val call = binding.screenCall
        call.cardCorrection.visibility = View.GONE
        micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))
        call.btnEndCall.isEnabled = false
        // MicStateController.render re-enables btnMic, so lock the controls after rendering.
        call.btnMic.isEnabled = false
        call.btnMic.alpha = 0.45f
        call.etInput.isEnabled = false
        call.btnClear.isEnabled = false
        call.btnClear.alpha = 0.45f
        call.btnSend.isEnabled = false
        call.btnSend.alpha = 0.45f
        appendChatItem(ChatItem.End)

        val ctx = callContext
        val active = orchestrator
        val sentences = callSentences.toList()
        val base = SessionRecord(
            id = callSessionId,
            tutorId = selectedTutor.key,
            topicId = selectedTopic.key,
            startedAt = callStartMillis,
            endedAt = System.currentTimeMillis(),
            sentences = sentences,
            overview = "",
            engine = active?.activeEngineName() ?: AiProvider.BUILT_IN.key,
            ageGroup = ctx?.ageGroup?.key ?: selectedAgeGroup.key,
            level = ctx?.level?.key ?: selectedLevel.key
        )
        if (sentences.isEmpty() || active == null) {
            callSaving = false
            return
        }
        lifecycleScope.launch {
            try {
                val summary = active.summarize(sentences, ctx)
                val overview = summary.overview ?: ReviewSummaryBuilder.buildOverview(
                    summary.sentences,
                    getString(R.string.review_overview_format),
                    getString(R.string.review_overview_none)
                )
                val finished = base.copy(
                    sentences = summary.sentences,
                    overview = overview,
                    engine = summary.engine
                )
                withContext(Dispatchers.IO) { sessionStore.save(finished) }
                endedSessionRecord = finished
                callSaving = false
                callContext = null
                orchestrator = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                callSaving = false
            }
        }
    }

    /**
     * v1.2.1: shows the corrected sentence, then "Repeat After Me" twice. The tutor's reply and the
     * guide line land in the history, and the correction card stays live (badge + replay) until the
     * practice finishes or is skipped.
     */
    private fun beginCorrectionTurn(outcome: TurnOutcome, reply: String) {
        val natural = outcome.corrected.trim()
        lastCorrected = natural
        repeatTracker.start(natural)
        updateRepeatUi()
        // v1.2.2: the offline reply already quotes the corrected sentence, so the guide line is
        // not repeated a second time ("Good try…" overlap fix).
        val fullLine = RepeatPracticeTracker.correctionLine(reply, natural)
        // Correction guidance always stays in English, even when showEnglishText is OFF.
        renderTutorLine(fullLine, outcome.tutorReplyKo, forceEnglish = true)
        showCorrectionCard(outcome)
        if (outcome.fallbackNotice) showMessage(getString(R.string.call_ai_fallback))
        speakTutor(fullLine)
    }

    /** One scored repeat attempt; runs synchronously for success/retry, then continues the conversation on completion. */
    private fun handleRepeatAttempt(text: String) {
        val result = repeatTracker.submit(text)
        val message = result.message
        updateRepeatUi()
        appendChatItem(ChatItem.Child(text))
        if (result.outcome == RepeatPracticeTracker.Outcome.COMPLETED) {
            val praise = message?.takeIf { it.isNotBlank() } ?: RepeatPracticeTracker.completedMessage()
            callHistory += ChatTurn(ChatTurn.CHILD, text)
            continueConversationAfterRepeat(praise)
            return
        }
        try {
            if (message != null) {
                callHistory += ChatTurn(ChatTurn.CHILD, text)
                callHistory += ChatTurn(ChatTurn.TUTOR, message)
                // Repeat feedback quotes the corrected sentence, so it always shows in English.
                renderTutorLine(message, "", forceEnglish = true)
                speakTutor(message)
            }
        } finally {
            callProcessing = false
            refreshSendButton()
        }
    }

    /**
     * v1.1.3: after the child finishes repeating the corrected sentence twice, the tutor praises
     * them and immediately continues the conversation with the next question/turn. The child does
     * not have to start again; auto-mic (when enabled) returns after the tutor finishes speaking,
     * and manual Send still requires a tap.
     */
    private fun continueConversationAfterRepeat(praise: String) {
        val ctx = callContext
        val active = orchestrator
        // The practiced correction now belongs to the history, not to the live card.
        freezeLiveCorrection()
        if (ctx == null || active == null || callEnded) {
            renderTutorLine(praise, "", forceEnglish = true)
            speakTutor(praise)
            callProcessing = false
            refreshSendButton()
            return
        }
        val repeated = lastCorrected
        val history = callHistory.toList()
        val turnIndex = callTurnIndex
        lifecycleScope.launch {
            try {
                var next = active.continueAfterRepeat(ctx, history, repeated, turnIndex)
                if (next.en.isBlank()) next = active.nextOfflineQuestion(ctx, turnIndex)
                if (callEnded) return@launch
                val fullLine = listOf(praise, next.en.trim())
                    .filter { it.isNotBlank() }
                    .joinToString(" ")
                callHistory += ChatTurn(ChatTurn.TUTOR, fullLine)
                // The continuation is a regular tutor turn again, so the English-text toggle applies.
                renderTutorLine(fullLine, next.ko, forceEnglish = false)
                speakTutor(fullLine)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!callEnded) {
                    val fallback = listOf(praise, active.nextOfflineQuestion(ctx, callTurnIndex).en)
                        .filter { it.isNotBlank() }
                        .joinToString(" ")
                    callHistory += ChatTurn(ChatTurn.TUTOR, fallback)
                    renderTutorLine(fallback, "", forceEnglish = false)
                    speakTutor(fallback)
                }
            } finally {
                callProcessing = false
                refreshSendButton()
            }
        }
    }

    private fun updateRepeatUi() {
        val call = binding.screenCall
        if (repeatTracker.isActive) {
            call.tvRepeatBadge.visibility = View.VISIBLE
            call.tvRepeatBadge.text = getString(
                R.string.call_repeat_badge,
                repeatTracker.successes,
                repeatTracker.total
            )
            call.btnSkipRepeat.visibility = View.VISIBLE
            lastRepeatProgress = call.tvRepeatBadge.text?.toString().orEmpty()
        } else {
            call.tvRepeatBadge.visibility = View.GONE
            call.btnSkipRepeat.visibility = View.GONE
            lastRepeatProgress = ""
        }
    }

    private fun speakRepeatTarget() {
        val target = repeatTracker.target
        if (target.isNotBlank() && !callEnded) {
            speakTutor(target, slowdown = 0.90f)
        }
    }

    private fun onSkipRepeat() {
        freezeLiveCorrection()
        repeatTracker.skip()
        updateRepeatUi()
        binding.screenCall.cardCorrection.visibility = View.GONE
        binding.screenCall.tvTip.visibility = View.GONE
    }

    internal val repeatTrackerForTest: RepeatPracticeTracker
        get() = repeatTracker

    private fun showCorrectionCard(outcome: TurnOutcome) {
        val call = binding.screenCall
        lastCorrected = outcome.corrected
        val tip = outcome.tipKo.ifBlank { outcome.tipEn }
        liveCorrection = LiveCorrection(outcome.original, outcome.corrected, tip)
        lastTipKo = tip
        call.tvOriginal.text = outcome.original
        call.tvCorrected.text = outcome.corrected
        applyCorrectionTipVisibility()
        // The live card is always the newest entry of the history list.
        val list = call.chatList
        if (call.cardCorrection.parent === list) list.removeView(call.cardCorrection)
        list.addView(call.cardCorrection)
        call.cardCorrection.visibility = View.VISIBLE
        call.cardCorrection.alpha = 0f
        call.cardCorrection.animate().alpha(1f).setDuration(200L).start()
        scrollCallToBottom()
    }

    /**
     * v1.2.1: puts the correction that is on screen into the history (at its own position) and
     * hides the live card. Called when the tutor moves on, when the practice ends and on skip, so a
     * correction is never lost when the conversation continues.
     */
    private fun freezeLiveCorrection() {
        val call = binding.screenCall
        val live = liveCorrection ?: return
        val list = call.chatList
        val index = list.indexOfChild(call.cardCorrection)
        val itemBinding = ItemChatCorrectionBinding.inflate(LayoutInflater.from(this), list, false)
        itemBinding.tvChatCorrectionOriginal.text = live.original
        itemBinding.tvChatCorrectionCorrected.text = live.corrected
        if (live.tip.isBlank()) {
            itemBinding.tvChatCorrectionTip.visibility = View.GONE
        } else {
            itemBinding.tvChatCorrectionTip.visibility = View.VISIBLE
            itemBinding.tvChatCorrectionTip.text = live.tip
        }
        if (lastRepeatProgress.isBlank()) {
            itemBinding.tvChatCorrectionRepeat.visibility = View.GONE
        } else {
            itemBinding.tvChatCorrectionRepeat.visibility = View.VISIBLE
            itemBinding.tvChatCorrectionRepeat.text = lastRepeatProgress
        }
        if (index >= 0) {
            list.addView(itemBinding.root, index)
        }
        call.cardCorrection.visibility = View.GONE
        liveCorrection = null
    }

    /** Brings the call screen to the bottom so the newest line / correction card is in view. */
    private fun scrollCallToBottom() {
        val scroll = binding.screenCall.callScroll
        val scrollToBottom = {
            val content = scroll.getChildAt(0)
            if (content != null) {
                scroll.scrollTo(0, (content.bottom - scroll.height).coerceAtLeast(0))
            }
        }
        scroll.post { scrollToBottom() }
        // The bubble text grew after the card appeared; scroll again once that layout settles.
        scroll.postDelayed({ scrollToBottom() }, 160L)
    }

    private fun endCall() {
        // v1.2.2: after the last goodbye the conversation is already over and saved quietly.
        // "See my review" opens that saved review; back / end without a saved record goes home.
        if (callConversationOver) {
            val record = endedSessionRecord
            if (record != null) {
                openReviewDetail(record)
            } else if (!callSaving) {
                callContext = null
                orchestrator = null
                showScreen(Screen.HOME)
                refreshHome()
            }
            return
        }
        if (!isInCall() || callEnded || callSaving) return
        callEnded = true
        callSaving = true
        cancelMicRetry()
        speech.stopSpeaking()
        speech.stopListening()
        callAnimator.setSpeaking(false)
        audioRecorder?.cancel()
        hideLiveCaption()
        lastPartialText = ""
        accumulatedTranscript = ""
        repeatTracker.skip()
        updateRepeatUi()
        micController.render(MicState.IDLE, tutorName = tutorName(selectedTutor))
        binding.screenCall.btnEndCall.isEnabled = false

        val ctx = callContext
        val active = orchestrator
        val sentences = callSentences.toList()
        val base = SessionRecord(
            id = callSessionId,
            tutorId = selectedTutor.key,
            topicId = selectedTopic.key,
            startedAt = callStartMillis,
            endedAt = System.currentTimeMillis(),
            sentences = sentences,
            overview = "",
            engine = active?.activeEngineName() ?: AiProvider.BUILT_IN.key,
            ageGroup = ctx?.ageGroup?.key ?: selectedAgeGroup.key,
            level = ctx?.level?.key ?: selectedLevel.key
        )

        if (sentences.isEmpty() || active == null) {
            callSaving = false
            callContext = null
            orchestrator = null
            updateNavHighlight(Screen.HOME)
            showScreen(Screen.HOME)
            refreshHome()
            return
        }

        lifecycleScope.launch {
            try {
                val summary = active.summarize(sentences, ctx)
                val overview = summary.overview ?: ReviewSummaryBuilder.buildOverview(
                    summary.sentences,
                    getString(R.string.review_overview_format),
                    getString(R.string.review_overview_none)
                )
                val finished = base.copy(
                    sentences = summary.sentences,
                    overview = overview,
                    engine = summary.engine
                )
                withContext(Dispatchers.IO) { sessionStore.save(finished) }
                callSaving = false
                callContext = null
                orchestrator = null
                if (isFinishing || isDestroyed) return@launch
                binding.screenCall.btnEndCall.isEnabled = true
                showMessage(getString(R.string.call_saved))
                openReviewDetail(finished)
                refreshHome()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                callSaving = false
                binding.screenCall.btnEndCall.isEnabled = true
                if (!isFinishing && !isDestroyed) showMessage(getString(R.string.call_listen_error))
            }
        }
    }

    // ---------------------------------------------------------------------
    // Review notes
    // ---------------------------------------------------------------------

    private fun setupReview() {
        sessionAdapter = SessionListAdapter(
            labelProvider = { session ->
                val tutor = tutorName(TutorId.fromKey(session.tutorId))
                val topic = getString(topicTitleRes(TopicId.fromKey(session.topicId)))
                "$topic · $tutor"
            },
            metaProvider = { session -> sessionMeta(session) },
            onOpen = { session -> openReviewDetail(session) },
            onDelete = { session -> deleteSession(session) }
        )
        binding.screenReviewList.rvSessions.layoutManager = LinearLayoutManager(this)
        binding.screenReviewList.rvSessions.adapter = sessionAdapter

        binding.screenReviewDetail.btnBackReview.setOnClickListener {
            showScreen(Screen.REVIEW_LIST)
            loadSessions()
        }
        sentenceAdapter = SentenceAdapter { sentence ->
            val tutor = TutorId.fromKey(currentDetail?.tutorId)
            speech.speak(
                text = sentence.corrected,
                gender = tutorVoiceGender(tutor),
                preferredPitch = tutor.pitch,
                preferredRate = effectiveRateFor(tutor)
            )
        }
        binding.screenReviewDetail.rvSentences.layoutManager = LinearLayoutManager(this)
        binding.screenReviewDetail.rvSentences.adapter = sentenceAdapter
    }

    private fun loadSessions() {
        val sessions = sessionStore.loadAll()
        sessionAdapter.submit(sessions)
        binding.screenReviewList.tvReviewEmpty.visibility = if (sessions.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun deleteSession(session: SessionRecord) {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { sessionStore.delete(session.id) }
                loadSessions()
                showMessage(getString(R.string.review_delete_done))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(getString(R.string.review_delete_done))
            }
        }
    }

    private fun openReviewDetail(session: SessionRecord) {
        currentDetail = session
        val detail = binding.screenReviewDetail
        detail.tvDetailTitle.text = getString(R.string.review_detail_title)
        val tutor = tutorName(TutorId.fromKey(session.tutorId))
        val topic = getString(topicTitleRes(TopicId.fromKey(session.topicId)))
        detail.tvDetailMeta.text = "$topic · $tutor · ${sessionMeta(session)}"
        detail.tvOverviewBadge.text = if (session.engine != AiProvider.BUILT_IN.key) {
            getString(R.string.review_ai_badge)
        } else {
            getString(R.string.review_title)
        }
        detail.tvOverview.text = session.overview.ifBlank { sessionMeta(session) }
        sentenceAdapter.submit(session.sentences)
        showScreen(Screen.REVIEW_DETAIL)
    }

    // ---------------------------------------------------------------------
    // Settings (class reminder, AI provider, key, connection test, app info)
    // ---------------------------------------------------------------------

    private fun setupSettings() {
        val s = binding.screenSettings
        // v1.2.0: the child's name, age and English level moved from the Home screen to the top
        // of Settings. The kid name pill on the Home header mirrors the name typed here.
        updatingChildName = true
        s.etChildName.setText(appPrefs.childName)
        updatingChildName = false
        s.etChildName.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updatingChildName) return
                appPrefs.childName = s?.toString().orEmpty()
                refreshKidPill()
            }
        })
        buildProfilePickers()

        s.rgProvider.setOnCheckedChangeListener { _: RadioGroup, _: Int ->
            if (updatingSettings) return@setOnCheckedChangeListener
            showProviderFields(selectedProvider())
        }
        s.btnTestConnection.setOnClickListener { testConnection() }
        s.btnSaveSettings.setOnClickListener { saveSettings() }
        s.btnDeleteKey.setOnClickListener { deleteSavedKey() }
        s.btnGeminiKeyGuide.setOnClickListener { showApiKeyGuideDialog(AiProvider.GEMINI) }
        s.btnOpenAiKeyGuide.setOnClickListener { showApiKeyGuideDialog(AiProvider.OPENAI) }
        s.rowShareApp.setOnClickListener { shareApp() }
        s.rowDeveloperApps.setOnClickListener { openDeveloperApps() }
        s.rowContact.setOnClickListener { showContactDialog() }
        s.rowPrivacy.setOnClickListener { openPrivacyPolicy() }
        setupModelPicker()
        s.switchKoreanTranslation.setOnCheckedChangeListener { _, checked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            appPrefs.showKoreanTranslation = checked
            applyTranslationVisibility()
        }
        s.switchEnglishText.setOnCheckedChangeListener { _, checked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            appPrefs.showEnglishText = checked
            applyTranslationVisibility()
        }
        s.switchAutoMic.setOnCheckedChangeListener { _, checked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            appPrefs.autoMicOnStart = checked
        }
        s.switchApiStt.setOnCheckedChangeListener { _, checked ->
            if (updatingSettings) return@setOnCheckedChangeListener
            appPrefs.useApiStt = checked
        }
        buildSpeedChips()
        s.btnSpeechSpeedPreview.setOnClickListener { previewSpeechSpeed() }

        buildReminderDayChips()
        s.switchReminder.setOnCheckedChangeListener { _, checked ->
            if (updatingReminderSwitch) return@setOnCheckedChangeListener
            if (checked && !hasNotificationPermission()) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                updateReminderEnabled(checked)
            }
        }
        s.btnReminderTime.setOnClickListener { showReminderTimePicker() }
    }

    private fun buildReminderDayChips() {
        val group = binding.screenSettings.chipGroupReminderDays
        group.removeAllViews()
        dayChipIds.clear()
        updatingReminderChips = true
        for (isoDay in 1..7) {
            val chip = Chip(this).apply { id = View.generateViewId() }
            styleChoiceChip(chip)
            chip.text = dayShortLabel(isoDay)
            chip.isChecked = reminderSettings.isDaySelected(isoDay)
            chip.chipMinHeight = dp(30).toFloat()
            chip.textSize = 12f
            chip.chipStartPadding = dp(4).toFloat()
            chip.chipEndPadding = dp(4).toFloat()
            chip.setEnsureMinTouchTargetSize(false)
            dayChipIds[chip.id] = isoDay
            group.addView(chip)
        }
        updatingReminderChips = false
        group.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingReminderChips) return@setOnCheckedStateChangeListener
            var mask = 0
            for (id in checkedIds) {
                val day = dayChipIds[id] ?: continue
                mask = mask or ReminderSettings.dayBit(day)
            }
            if (mask == 0) {
                // Keep at least one weekday selected so a reminder time always exists.
                updatingReminderChips = true
                for ((id, day) in dayChipIds) {
                    if (reminderSettings.isDaySelected(day)) group.findViewById<Chip>(id)?.isChecked = true
                }
                updatingReminderChips = false
                showMessage(getString(R.string.reminder_need_day))
                return@setOnCheckedStateChangeListener
            }
            reminderSettings = reminderSettings.copy(daysMask = mask)
            persistReminderChange()
        }
    }

    /** v1.1.2: builds the five talking-speed chips (0.8x .. 1.2x) with the current choice checked. */
    private fun buildSpeedChips() {
        val group = binding.screenSettings.chipGroupSpeechSpeed
        group.removeAllViews()
        speedChipIds.clear()
        updatingSpeedChips = true
        val current = appPrefs.speechSpeedMultiplier
        for (speed in AppPrefs.SPEECH_SPEED_PRESETS) {
            val chip = Chip(this).apply { id = View.generateViewId() }
            styleChoiceChip(chip)
            chip.text = speedLabel(speed)
            chip.contentDescription = "${speedLabel(speed)} ${speedWord(speed)}"
            chip.isChecked = kotlin.math.abs(speed - current) < 0.001f
            speedChipIds[chip.id] = speed
            group.addView(chip)
        }
        updatingSpeedChips = false
        group.setOnCheckedStateChangeListener { _, checkedIds ->
            if (updatingSpeedChips) return@setOnCheckedStateChangeListener
            val id = checkedIds.firstOrNull() ?: return@setOnCheckedStateChangeListener
            val speed = speedChipIds[id] ?: return@setOnCheckedStateChangeListener
            appPrefs.speechSpeedMultiplier = speed
            refreshSpeechSpeedUi()
        }
        refreshSpeechSpeedUi()
    }

    private fun refreshSpeechSpeedUi() {
        val s = binding.screenSettings
        val current = appPrefs.speechSpeedMultiplier
        updatingSpeedChips = true
        for ((id, speed) in speedChipIds) {
            s.chipGroupSpeechSpeed.findViewById<Chip>(id)?.isChecked = kotlin.math.abs(speed - current) < 0.001f
        }
        updatingSpeedChips = false
        s.tvSpeechSpeedValue.text = "${speedLabel(current)} · ${speedWord(current)}"
    }

    private fun speedLabel(speed: Float): String = String.format(Locale.US, "%.1fx", speed)

    /** Slow for 0.8x/0.9x, normal for 1.0x, fast for 1.1x/1.2x. */
    private fun speedWord(speed: Float): String = when {
        speed < 0.95f -> getString(R.string.settings_speech_speed_slow)
        speed > 1.05f -> getString(R.string.settings_speech_speed_fast)
        else -> getString(R.string.settings_speech_speed_normal)
    }

    /**
     * v1.1.2: the TTS rate actually applied = tutor character rate × talking speed (× optional slow
     * replay), clamped to 0.5f..1.8f. Used by every speak call and the Settings preview.
     */
    internal fun effectiveRateFor(tutor: TutorId, slowdown: Float = 1f): Float =
        AppPrefs.effectiveSpeechRate(tutor.speechRate * slowdown, appPrefs.speechSpeedMultiplier)

    /** v1.1.2: plays a short English greeting with the selected friend's voice and the chosen speed. */
    private fun previewSpeechSpeed() {
        val tutor = selectedTutor
        speech.stopSpeaking()
        speech.speak(
            text = PREVIEW_SPEECH_TEXT,
            gender = tutorVoiceGender(tutor),
            preferredPitch = tutor.pitch,
            preferredRate = effectiveRateFor(tutor),
            onUnavailable = { showMessage(getString(R.string.call_tts_unavailable)) }
        )
    }

    private fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun updateReminderEnabled(enabled: Boolean) {
        reminderSettings = reminderSettings.copy(enabled = enabled)
        persistReminderChange()
        if (enabled && !ReminderNotifier.canPostNotifications(this)) {
            showMessage(getString(R.string.reminder_notifications_blocked))
        }
    }

    private fun persistReminderChange() {
        reminderRepo.save(reminderSettings)
        if (reminderSettings.enabled) {
            ReminderScheduler.schedule(this, reminderSettings)
        } else {
            ReminderScheduler.cancel(this)
        }
        refreshReminderUi()
    }

    private fun showReminderTimePicker() {
        val is24 = android.text.format.DateFormat.is24HourFormat(this)
        TimePickerDialog(
            this,
            { _, hour, minute ->
                reminderSettings = reminderSettings.copy(hour = hour, minute = minute)
                persistReminderChange()
            },
            reminderSettings.hour,
            reminderSettings.minute,
            is24
        ).show()
    }

    private fun refreshReminderUi() {
        val s = binding.screenSettings
        updatingReminderSwitch = true
        s.switchReminder.isChecked = reminderSettings.enabled
        updatingReminderSwitch = false
        s.btnReminderTime.text = formatReminderTime(reminderSettings.hour, reminderSettings.minute)
        updatingReminderChips = true
        for ((id, day) in dayChipIds) {
            s.chipGroupReminderDays.findViewById<Chip>(id)?.isChecked = reminderSettings.isDaySelected(day)
        }
        updatingReminderChips = false
        s.tvReminderNext.text = reminderNextText()
    }

    private fun reminderNextText(): String {
        if (!reminderSettings.enabled) return getString(R.string.reminder_off)
        val zone = ZoneId.systemDefault()
        val now = System.currentTimeMillis()
        val trigger = ReminderSchedule.nextTrigger(
            now,
            zone,
            reminderSettings.hour,
            reminderSettings.minute,
            reminderSettings.daysMask
        ) ?: return getString(R.string.reminder_off)
        val timeText = android.text.format.DateFormat.getTimeFormat(this).format(Date.from(Instant.ofEpochMilli(trigger)))
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val targetDate = Instant.ofEpochMilli(trigger).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(today, targetDate)
        return when (days) {
            0L -> getString(R.string.reminder_next_today, timeText)
            1L -> getString(R.string.reminder_next_tomorrow, timeText)
            else -> getString(R.string.reminder_next_day, dayShortLabel(targetDate.dayOfWeek.value), timeText)
        }
    }

    private fun formatReminderTime(hour: Int, minute: Int): String {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, hour)
            set(java.util.Calendar.MINUTE, minute)
            set(java.util.Calendar.SECOND, 0)
        }
        return android.text.format.DateFormat.getTimeFormat(this).format(cal.time)
    }

    private fun dayShortLabel(isoDay: Int): String = getString(
        when (isoDay) {
            1 -> R.string.reminder_day_mon
            2 -> R.string.reminder_day_tue
            3 -> R.string.reminder_day_wed
            4 -> R.string.reminder_day_thu
            5 -> R.string.reminder_day_fri
            6 -> R.string.reminder_day_sat
            else -> R.string.reminder_day_sun
        }
    )

    private fun populateSettings() {
        val s = binding.screenSettings
        val settings = settingsRepo.load()
        updatingChildName = true
        if (s.etChildName.text?.toString() != appPrefs.childName) {
            s.etChildName.setText(appPrefs.childName)
        }
        updatingChildName = false
        updatingSettings = true
        s.rgProvider.check(
            when (settings.provider) {
                AiProvider.BUILT_IN -> R.id.rbBuiltin
                AiProvider.OPENAI -> R.id.rbOpenai
                AiProvider.GEMINI -> R.id.rbGemini
            }
        )
        s.switchKoreanTranslation.isChecked = appPrefs.showKoreanTranslation
        s.switchEnglishText.isChecked = appPrefs.showEnglishText
        s.switchAutoMic.isChecked = appPrefs.autoMicOnStart
        s.switchApiStt.isChecked = appPrefs.useApiStt
        updatingSettings = false
        refreshSpeechSpeedUi()
        updateApiSttSwitchState()
        s.tvVersion.text = "v" + appVersionName()
        applyProfileSelection()
        showProviderFields(settings.provider)
        refreshReminderUi()
    }

    private fun selectedProvider(): AiProvider = when (binding.screenSettings.rgProvider.checkedRadioButtonId) {
        R.id.rbOpenai -> AiProvider.OPENAI
        R.id.rbGemini -> AiProvider.GEMINI
        else -> AiProvider.BUILT_IN
    }

    /** v1.1.2: the API STT switch can only be used when the selected provider has a saved key. */
    private fun updateApiSttSwitchState() {
        val s = binding.screenSettings
        val provider = selectedProvider()
        val hasKey = provider != AiProvider.BUILT_IN && settingsRepo.savedKey(provider).isNotBlank()
        s.switchApiStt.isEnabled = hasKey
        s.switchApiStt.alpha = if (hasKey) 1f else 0.45f
        s.tvApiSttDesc.alpha = if (hasKey) 1f else 0.6f
        s.tvApiSttHint.visibility = if (hasKey) View.GONE else View.VISIBLE
    }

    private fun showProviderFields(provider: AiProvider) {
        val s = binding.screenSettings
        s.tvConnectionResult.visibility = View.GONE
        updateApiSttSwitchState()
        if (provider == AiProvider.BUILT_IN) {
            s.aiFields.visibility = View.GONE
            return
        }
        s.aiFields.visibility = View.VISIBLE
        val saved = settingsRepo.load(provider)
        s.etModel.hint = getString(
            if (provider == AiProvider.OPENAI) R.string.settings_model_hint_openai else R.string.settings_model_hint_gemini
        )
        s.tvModelHelper.text = getString(
            if (provider == AiProvider.OPENAI) R.string.settings_model_helper else R.string.settings_model_helper_gemini
        )
        populateModelPicker(provider)
        applyModelToUi(provider, saved.model.ifBlank { provider.defaultModel() })
        s.etApiKey.setText("")
        val savedKey = settingsRepo.savedKey(provider)
        if (savedKey.isNotBlank()) {
            s.tvApiKeySaved.visibility = View.VISIBLE
            s.tvApiKeySaved.text = getString(R.string.settings_apikey_saved, Secrets.mask(savedKey))
            s.btnDeleteKey.visibility = View.VISIBLE
        } else {
            s.tvApiKeySaved.visibility = View.GONE
            s.btnDeleteKey.visibility = View.GONE
        }
    }

    /** Preset model ids shown in the one-line dropdown for the chosen provider. */
    private fun presetModels(provider: AiProvider): List<String> = when (provider) {
        AiProvider.GEMINI -> GeminiModelPresets.ALL
        AiProvider.OPENAI -> OpenAiModelPresets.ALL
        AiProvider.BUILT_IN -> emptyList()
    }

    private fun presetLabels(provider: AiProvider): List<String> = when (provider) {
        AiProvider.GEMINI -> listOf(
            getString(R.string.settings_gemini_model_lite),
            GeminiModelPresets.FLASH,
            GeminiModelPresets.ALT
        )
        AiProvider.OPENAI -> listOf(
            getString(R.string.settings_openai_model_mini),
            OpenAiModelPresets.FORTY_ONE_MINI,
            OpenAiModelPresets.FORTY
        )
        AiProvider.BUILT_IN -> emptyList()
    }

    private fun setupModelPicker() {
        val spinner = binding.screenSettings.spModelPicker
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (updatingModelPicker) return
                val provider = selectedProvider()
                if (provider == AiProvider.BUILT_IN) return
                // Ignore stale callbacks posted before the adapter/selection settled.
                if (spinner.selectedItemPosition != position) return
                onModelPickerSelected(provider, position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    /** One-line dropdown: recommended presets + "custom input" as the last entry. */
    private fun populateModelPicker(provider: AiProvider) {
        val labels = presetLabels(provider) + getString(R.string.settings_model_custom)
        val adapter = ArrayAdapter(this, R.layout.item_model_spinner, labels).also {
            it.setDropDownViewResource(R.layout.item_model_spinner_dropdown)
        }
        binding.screenSettings.spModelPicker.adapter = adapter
    }

    /** Reflects [model] in the dropdown: preset index, or "custom input" + visible text field. */
    private fun applyModelToUi(provider: AiProvider, model: String) {
        val s = binding.screenSettings
        val models = presetModels(provider)
        val normalized = ModelNames.migrateLegacy(provider, ModelNames.normalize(model))
            .ifBlank { provider.defaultModel() }
        val presetIndex = models.indexOfFirst { it.equals(normalized, ignoreCase = true) }
        updatingModelPicker = true
        if (presetIndex >= 0) {
            s.spModelPicker.setSelection(presetIndex, false)
            s.etModel.setText(models[presetIndex])
            s.etModel.visibility = View.GONE
        } else {
            s.spModelPicker.setSelection(models.size, false)
            s.etModel.setText(normalized)
            s.etModel.visibility = View.VISIBLE
        }
        updatingModelPicker = false
    }

    private fun onModelPickerSelected(provider: AiProvider, position: Int) {
        val s = binding.screenSettings
        val models = presetModels(provider)
        if (position in models.indices) {
            s.etModel.setText(models[position])
            s.etModel.visibility = View.GONE
        } else {
            // 직접 입력: keep the current model name as a starting point for editing.
            if (ModelNames.normalize(s.etModel.text?.toString()).isBlank()) {
                s.etModel.setText(provider.defaultModel())
            }
            s.etModel.visibility = View.VISIBLE
        }
    }

    private fun currentModel(provider: AiProvider): String {
        val s = binding.screenSettings
        val models = presetModels(provider)
        val position = s.spModelPicker.selectedItemPosition
        if (position in models.indices) return models[position]
        return ModelNames.normalize(s.etModel.text?.toString()).ifBlank { provider.defaultModel() }
    }

    private fun currentApiKey(provider: AiProvider): String {
        val typed = binding.screenSettings.etApiKey.text?.toString()?.trim().orEmpty()
        return typed.ifBlank { settingsRepo.savedKey(provider) }
    }

    private fun showConnectionResult(text: String, ok: Boolean) {
        val view = binding.screenSettings.tvConnectionResult
        view.visibility = View.VISIBLE
        view.text = text
        view.setTextColor(
            ContextCompat.getColor(this, if (ok) R.color.success else R.color.danger)
        )
    }

    private fun testConnection() {
        val s = binding.screenSettings
        val provider = selectedProvider()
        if (provider == AiProvider.BUILT_IN) {
            showConnectionResult(getString(R.string.settings_builtin_selected), true)
            return
        }
        val key = currentApiKey(provider)
        if (key.isBlank()) {
            showConnectionResult(getString(R.string.settings_test_need_key), false)
            return
        }
        val model = currentModel(provider)
        if (!ModelNames.isValid(model)) {
            showConnectionResult(getString(R.string.settings_model_invalid), false)
            return
        }
        val engine = AiEngineFactory.create(AiSettings(provider, key, model))
        if (engine == null) {
            showConnectionResult(getString(R.string.settings_test_failure, getString(R.string.settings_test_need_key)), false)
            return
        }
        s.btnTestConnection.isEnabled = false
        showConnectionResult(getString(R.string.settings_testing), true)
        lifecycleScope.launch {
            try {
                val result = engine.testConnection()
                if (isFinishing || isDestroyed) return@launch
                if (result.ok) {
                    showConnectionResult(getString(R.string.settings_test_success, result.detail), true)
                } else {
                    showConnectionResult(
                        getString(R.string.settings_test_failure, Secrets.redact(result.detail, key)),
                        false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isFinishing && !isDestroyed) {
                    showConnectionResult(getString(R.string.settings_test_failure, e.javaClass.simpleName), false)
                }
            } finally {
                s.btnTestConnection.isEnabled = true
            }
        }
    }

    private fun saveSettings() {
        val provider = selectedProvider()
        if (provider == AiProvider.BUILT_IN) {
            settingsRepo.save(AiProvider.BUILT_IN, "", null)
            populateSettings()
            refreshHome()
            showMessage(getString(R.string.settings_saved))
            return
        }
        val model = currentModel(provider)
        if (!ModelNames.isValid(model)) {
            showConnectionResult(getString(R.string.settings_model_invalid), false)
            return
        }
        val enteredKey = binding.screenSettings.etApiKey.text?.toString()?.trim().orEmpty()
        if (enteredKey.isBlank() && settingsRepo.savedKey(provider).isBlank()) {
            showConnectionResult(getString(R.string.settings_test_need_key), false)
            return
        }
        settingsRepo.save(provider, model, enteredKey.ifBlank { null })
        populateSettings()
        refreshHome()
        showMessage(getString(R.string.settings_saved))
    }

    private fun deleteSavedKey() {
        val provider = selectedProvider()
        if (provider == AiProvider.BUILT_IN) return
        settingsRepo.clearKey(provider)
        binding.screenSettings.etApiKey.setText("")
        showProviderFields(provider)
        refreshHome()
        showMessage(getString(R.string.settings_apikey_cleared))
    }

    private fun appVersionName(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "1.2.3"
    } catch (e: Exception) {
        "1.2.3"
    }

    // ---------------------------------------------------------------------
    // Share · developer apps · contact · app info
    // ---------------------------------------------------------------------

    fun playStoreUrl(): String = "https://play.google.com/store/apps/details?id=$packageName"

    /** Opens the system share sheet (ACTION_SEND, text/plain) with the app name, a short line and the Play link. */
    private fun shareApp() {
        try {
            val appName = getString(R.string.app_name)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, appName)
                putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_text, appName, playStoreUrl()))
            }
            startActivity(Intent.createChooser(send, getString(R.string.settings_share_app)))
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.toast_open_failed))
        } catch (e: Exception) {
            showMessage(getString(R.string.toast_open_failed))
        }
    }

    /** Opens the developer's app list page in the browser (ACTION_VIEW). */
    private fun openDeveloperApps() = openUrl(DEVELOPER_APPS_URL)

    private fun openPrivacyPolicy() = openUrl(PRIVACY_POLICY_URL)

    private fun openContactPage() = openUrl(CONTACT_PAGE_URL)

    private fun openUrl(url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.toast_cant_open_browser))
        } catch (e: Exception) {
            showMessage(getString(R.string.toast_cant_open_browser))
        }
    }

    private fun showContactDialog() {
        val dialogBinding = DialogContactBinding.inflate(layoutInflater)
        dialogBinding.btnDialogMail.setOnClickListener { openEmail() }
        dialogBinding.btnDialogCopy.setOnClickListener { copyEmail() }
        dialogBinding.rowContactPage.setOnClickListener { openContactPage() }
        dialogBinding.rowContactPrivacy.setOnClickListener { openPrivacyPolicy() }
        MaterialAlertDialogBuilder(this)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.call_correction_close, null)
            .show()
    }

    /**
     * v1.1.2: explains how to get a Gemini free key or an OpenAI key inside the app, with a button
     * that opens only the official key page in the browser.
     */
    private fun showApiKeyGuideDialog(provider: AiProvider) {
        val isGemini = provider == AiProvider.GEMINI
        val titleRes = if (isGemini) R.string.api_guide_gemini_title else R.string.api_guide_openai_title
        val bodyRes = if (isGemini) R.string.api_guide_gemini_body else R.string.api_guide_openai_body
        val url = if (isGemini) GEMINI_API_KEY_URL else OPENAI_API_KEY_URL
        MaterialAlertDialogBuilder(this)
            .setTitle(titleRes)
            .setMessage(bodyRes)
            .setPositiveButton(R.string.api_guide_open_page) { _, _ -> openExternalUrl(url) }
            .setNegativeButton(R.string.call_correction_close, null)
            .show()
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.api_guide_open_failed))
        } catch (e: Exception) {
            showMessage(getString(R.string.api_guide_open_failed))
        }
    }

    private fun openEmail() {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:${CONTACT_EMAIL}"))
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.settings_no_email_app))
        } catch (e: Exception) {
            showMessage(getString(R.string.settings_no_email_app))
        }
    }

    private fun copyEmail() {
        try {
            val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("email", CONTACT_EMAIL))
            showMessage(getString(R.string.settings_email_copied))
        } catch (e: Exception) {
            showMessage(getString(R.string.settings_no_email_app))
        }
    }

    companion object {
        const val CONTACT_EMAIL = "psdus0331@gmail.com"
        const val CONTACT_OPERATOR = "psdus"
        /** v1.2.1: how many times the mic re-arms itself after a silent turn before waiting for a tap. */
        const val MAX_SPEECH_RETRIES = 2
        const val DEVELOPER_APPS_URL = "https://jootaanim.github.io/"
        const val PRIVACY_POLICY_URL = "https://jootaanim.github.io/kids-video-english/privacy-policy.html"
        const val CONTACT_PAGE_URL = "https://jootaanim.github.io/kids-video-english/contact.html"
        /** v1.1.2: short English line played by the Settings "Preview" button with the chosen speed. */
        private const val PREVIEW_SPEECH_TEXT = "Hi! Nice to meet you! Let's talk together."
        const val GEMINI_API_KEY_URL = "https://aistudio.google.com/apikey"
        const val OPENAI_API_KEY_URL = "https://platform.openai.com/api-keys"
    }
}
