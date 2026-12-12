package com.goldsilver.livecalc.ui.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class HallmarkViewModel : ViewModel() {

    companion object {
        val HUID_REGEX = Regex("^[A-Z0-9]{6}$")
    }

    private val _huidInput = MutableStateFlow("")
    val huidInput: StateFlow<String> = _huidInput.asStateFlow()

    private val _isHuidValid = MutableStateFlow(false)
    val isHuidValid: StateFlow<Boolean> = _isHuidValid.asStateFlow()

    private val _isError = MutableStateFlow(false)
    val isError: StateFlow<Boolean> = _isError.asStateFlow()

    private fun updateState(sanitized: String) {
        _huidInput.value = sanitized
        val valid = HUID_REGEX.matches(sanitized)
        _isHuidValid.value = valid
        _isError.value = sanitized.isNotEmpty() && !valid
    }

    /**
     * Sanitizes user typed input: uppercase only, letters & digits, max 6 characters.
     */
    fun onHuidChange(input: String) {
        val sanitized = input
            .filter { it.isLetterOrDigit() }
            .uppercase(Locale.US)
            .take(6)
        updateState(sanitized)
    }

    /**
     * Pastes text from clipboard: strips spaces, filters alphanumeric, uppercases, max 6 characters.
     */
    fun pasteHuid(clipboardText: String?) {
        if (clipboardText.isNullOrBlank()) return
        val sanitized = clipboardText
            .replace("\\s+".toRegex(), "")
            .filter { it.isLetterOrDigit() }
            .uppercase(Locale.US)
            .take(6)
        updateState(sanitized)
    }

    fun clearHuid() {
        updateState("")
    }
}
