package com.example.simplekeyboard

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

class SimpleImeService : InputMethodService() {

    enum class KeyboardMode {
        ROMAJI,
        ALPHA,
        SYMBOL
    }

    private var currentMode = KeyboardMode.ROMAJI
    private var isShiftOn = false

    private val composingHiragana = StringBuilder()
    private val romajiBuffer = StringBuilder()

    private lateinit var keysContainer: LinearLayout
    private lateinit var candidateContainer: LinearLayout

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var isDeleteRepeating = false
    private val deleteRepeatRunnable = object : Runnable {
        override fun run() {
            if (isDeleteRepeating) {
                handleBackspace()
                repeatHandler.postDelayed(this, 70L)
            }
        }
    }

    private val row1Alpha = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p")
    private val row2Alpha = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l")
    private val row3Alpha = listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL")

    private val row1Symbol = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    private val row2Symbol = listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/")
    private val row3Symbol = listOf("!", "\"", "'", ":", ";", "?", "~", "DEL")

    override fun onCreateInputView(): View {
        val root = layoutInflater.inflate(R.layout.keyboard_view, null)
        keysContainer = root.findViewById(R.id.keys_container)
        candidateContainer = root.findViewById(R.id.candidate_container)
        renderKeyboard()
        updateCandidates()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        resetComposing()
    }

    override fun onFinishInput() {
        super.onFinishInput()
        resetComposing()
    }

    private fun resetComposing() {
        composingHiragana.clear()
        romajiBuffer.clear()
        if (::candidateContainer.isInitialized) {
            updateCandidates()
        }
    }

    private fun renderKeyboard() {
        keysContainer.removeAllViews()

        when (currentMode) {
            KeyboardMode.ROMAJI, KeyboardMode.ALPHA -> {
                val r1 = if (isShiftOn && currentMode == KeyboardMode.ALPHA) {
                    row1Alpha.map { it.uppercase() }
                } else {
                    row1Alpha
                }
                val r2 = if (isShiftOn && currentMode == KeyboardMode.ALPHA) {
                    row2Alpha.map { it.uppercase() }
                } else {
                    row2Alpha
                }
                val r3 = if (isShiftOn && currentMode == KeyboardMode.ALPHA) {
                    row3Alpha.map { if (it.length == 1) it.uppercase() else it }
                } else {
                    row3Alpha
                }
                keysContainer.addView(buildRow(r1, horizontalMarginDp = 0))
                keysContainer.addView(buildRow(r2, horizontalMarginDp = 16))
                keysContainer.addView(buildRow(r3, horizontalMarginDp = 0))
            }

            KeyboardMode.SYMBOL -> {
                keysContainer.addView(buildRow(row1Symbol, horizontalMarginDp = 0))
                keysContainer.addView(buildRow(row2Symbol, horizontalMarginDp = 0))
                keysContainer.addView(buildRow(row3Symbol, horizontalMarginDp = 0))
            }
        }

        // 最下段（機能キー行）
        val modeLabel = when (currentMode) {
            KeyboardMode.ROMAJI -> "かな"
            KeyboardMode.ALPHA -> "ABC"
            KeyboardMode.SYMBOL -> "123"
        }
        val switchLabel = if (currentMode == KeyboardMode.SYMBOL) "ABC" else "?123"
        val commaKey = if (currentMode == KeyboardMode.ROMAJI) "、" else ","
        val periodKey = if (currentMode == KeyboardMode.ROMAJI) "。" else "."

        val bottomRow = listOf(
            "MODE:$modeLabel",
            "SYM:$switchLabel",
            commaKey,
            "SPACE",
            periodKey,
            "IME",
            "ENTER"
        )
        keysContainer.addView(buildBottomRow(bottomRow))
    }

    private fun buildRow(keys: List<String>, horizontalMarginDp: Int): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(48)
            ).apply {
                setMargins(dpToPx(horizontalMarginDp), dpToPx(2), dpToPx(horizontalMarginDp), dpToPx(2))
            }
        }

        for (key in keys) {
            val weight = if (key == "SHIFT" || key == "DEL") 1.5f else 1f
            val btn = createKeyView(key, weight)
            row.addView(btn)
        }
        return row
    }

    private fun buildBottomRow(keys: List<String>): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(48)
            ).apply {
                setMargins(0, dpToPx(2), 0, dpToPx(2))
            }
        }

        for (key in keys) {
            val weight = when {
                key == "SPACE" -> 3.2f
                key == "ENTER" -> 1.6f
                key.startsWith("MODE:") || key.startsWith("SYM:") -> 1.3f
                else -> 1f
            }
            row.addView(createKeyView(key, weight))
        }
        return row
    }

    private fun createKeyView(rawKey: String, weight: Float): TextView {
        val isSpecial = rawKey in setOf("SHIFT", "DEL", "IME") ||
            rawKey.startsWith("MODE:") || rawKey.startsWith("SYM:")
        val isEnter = rawKey == "ENTER"

        val displayLabel = when {
            rawKey == "SHIFT" -> if (isShiftOn) "⇧ ON" else "⇧"
            rawKey == "DEL" -> "⌫"
            rawKey == "SPACE" -> if (currentMode == KeyboardMode.ROMAJI) "空白" else "Space"
            rawKey == "ENTER" -> "↵"
            rawKey == "IME" -> "🌐"
            rawKey.startsWith("MODE:") -> rawKey.removePrefix("MODE:")
            rawKey.startsWith("SYM:") -> rawKey.removePrefix("SYM:")
            else -> rawKey
        }

        val bgRes = when {
            isEnter -> R.drawable.bg_key_enter
            isSpecial -> R.drawable.bg_key_special
            else -> R.drawable.bg_key_normal
        }
        val textColorRes = if (isEnter) R.color.key_enter_text else R.color.key_text

        return TextView(this).apply {
            text = displayLabel
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (displayLabel.length > 2) 13f else 18f)
            setTextColor(ContextCompat.getColor(context, textColorRes))
            background = ContextCompat.getDrawable(context, bgRes)
            isClickable = true
            isFocusable = false

            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                setMargins(dpToPx(2), dpToPx(2), dpToPx(2), dpToPx(2))
            }

            if (rawKey == "DEL") {
                setOnTouchListener { _, event ->
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            vibrate()
                            handleBackspace()
                            isDeleteRepeating = true
                            repeatHandler.postDelayed(deleteRepeatRunnable, 400L)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            isDeleteRepeating = false
                            repeatHandler.removeCallbacks(deleteRepeatRunnable)
                            true
                        }
                        else -> false
                    }
                }
            } else {
                setOnClickListener {
                    vibrate()
                    onKeyTapped(rawKey)
                }
            }
        }
    }

    private fun onKeyTapped(rawKey: String) {
        when {
            rawKey == "SHIFT" -> {
                if (currentMode == KeyboardMode.ALPHA) {
                    isShiftOn = !isShiftOn
                    renderKeyboard()
                }
            }
            rawKey.startsWith("MODE:") -> {
                commitComposingText()
                currentMode = when (currentMode) {
                    KeyboardMode.ROMAJI -> KeyboardMode.ALPHA
                    KeyboardMode.ALPHA -> KeyboardMode.ROMAJI
                    KeyboardMode.SYMBOL -> KeyboardMode.ROMAJI
                }
                isShiftOn = false
                renderKeyboard()
            }
            rawKey.startsWith("SYM:") -> {
                commitComposingText()
                currentMode = if (currentMode == KeyboardMode.SYMBOL) {
                    KeyboardMode.ALPHA
                } else {
                    KeyboardMode.SYMBOL
                }
                renderKeyboard()
            }
            rawKey == "IME" -> {
                commitComposingText()
                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                imm.showInputMethodPicker()
            }
            rawKey == "SPACE" -> handleSpace()
            rawKey == "ENTER" -> handleEnter()
            else -> handleCharacter(rawKey)
        }
    }

    private fun handleCharacter(ch: String) {
        val ic = currentInputConnection ?: return

        if (currentMode == KeyboardMode.ROMAJI && ch.length == 1 && ch[0].lowercaseChar() in 'a'..'z') {
            romajiBuffer.append(ch.lowercaseChar())
            val result = RomajiConverter.process(romajiBuffer.toString())
            composingHiragana.append(result.committedHiragana)
            romajiBuffer.clear()
            romajiBuffer.append(result.remainingBuffer)

            ic.setComposingText(composingHiragana.toString() + romajiBuffer.toString(), 1)
            updateCandidates()
            return
        }

        if (currentMode == KeyboardMode.ROMAJI && (ch == "、" || ch == "。")) {
            commitComposingText()
            ic.commitText(ch, 1)
            return
        }

        commitComposingText()
        ic.commitText(ch, 1)

        if (currentMode == KeyboardMode.ALPHA && isShiftOn) {
            isShiftOn = false
            renderKeyboard()
        }
    }

    private fun handleBackspace() {
        val ic = currentInputConnection ?: return

        if (romajiBuffer.isNotEmpty()) {
            romajiBuffer.deleteCharAt(romajiBuffer.length - 1)
            ic.setComposingText(composingHiragana.toString() + romajiBuffer.toString(), 1)
            updateCandidates()
            return
        }

        if (composingHiragana.isNotEmpty()) {
            composingHiragana.deleteCharAt(composingHiragana.length - 1)
            if (composingHiragana.isEmpty()) {
                ic.setComposingText("", 1)
            } else {
                ic.setComposingText(composingHiragana.toString(), 1)
            }
            updateCandidates()
            return
        }

        val selected = ic.getSelectedText(0)
        if (selected.isNullOrEmpty()) {
            ic.deleteSurroundingText(1, 0)
        } else {
            ic.commitText("", 1)
        }
    }

    private fun handleSpace() {
        val ic = currentInputConnection ?: return
        if (composingHiragana.isNotEmpty() || romajiBuffer.isNotEmpty()) {
            val candidates = getCurrentCandidates()
            if (candidates.isNotEmpty()) {
                commitCandidate(candidates.first())
            } else {
                commitComposingText()
            }
        } else {
            ic.commitText(" ", 1)
        }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        if (composingHiragana.isNotEmpty() || romajiBuffer.isNotEmpty()) {
            commitComposingText()
            return
        }

        val imeAction = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
            ?: EditorInfo.IME_ACTION_NONE
        if (imeAction != EditorInfo.IME_ACTION_NONE &&
            imeAction != EditorInfo.IME_ACTION_UNSPECIFIED
        ) {
            ic.performEditorAction(imeAction)
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    private fun commitComposingText() {
        val ic = currentInputConnection ?: return
        val trailing = RomajiConverter.flushTrailingN(romajiBuffer.toString())
        val finalText = composingHiragana.toString() + trailing
        if (finalText.isNotEmpty()) {
            ic.commitText(finalText, 1)
        } else {
            ic.finishComposingText()
        }
        resetComposing()
    }

    private fun commitCandidate(text: String) {
        val ic = currentInputConnection ?: return
        ic.commitText(text, 1)
        resetComposing()
    }

    private fun getCurrentCandidates(): List<String> {
        val trailing = RomajiConverter.flushTrailingN(romajiBuffer.toString())
        val hira = composingHiragana.toString() + trailing
        return SimpleDictionary.getCandidates(hira)
    }

    private fun updateCandidates() {
        candidateContainer.removeAllViews()
        val candidates = getCurrentCandidates()
        if (candidates.isEmpty()) {
            val hint = TextView(this).apply {
                text = when (currentMode) {
                    KeyboardMode.ROMAJI -> "日本語（ローマ字入力）"
                    KeyboardMode.ALPHA -> "English (QWERTY)"
                    KeyboardMode.SYMBOL -> "数字・記号"
                }
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(ContextCompat.getColor(context, R.color.key_text))
                alpha = 0.6f
            }
            candidateContainer.addView(hint)
            return
        }

        for (word in candidates) {
            val chip = TextView(this).apply {
                text = word
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTextColor(ContextCompat.getColor(context, R.color.candidate_text))
                background = ContextCompat.getDrawable(context, R.drawable.bg_candidate_chip)
                setPadding(dpToPx(12), dpToPx(4), dpToPx(12), dpToPx(4))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(dpToPx(4), 0, dpToPx(4), 0)
                }
                setOnClickListener {
                    vibrate()
                    commitCandidate(word)
                }
            }
            candidateContainer.addView(chip)
        }
    }

    private fun vibrate() {
        val prefs = getSharedPreferences(SettingsActivity.PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(SettingsActivity.KEY_VIBRATION, true)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator.vibrate(
                VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18)
            }
        }
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }
}
