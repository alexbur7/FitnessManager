package ru.alexbur.fintess_manager.feature.login.presentation

import android.os.Build
import android.text.InputType
import android.view.View
import android.widget.EditText
import androidx.autofill.HintConstants.AUTOFILL_HINT_EMAIL_OTP
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.widget.doAfterTextChanged
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal actual fun OtpField(
    value: String,
    enabled: Boolean,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
) {
    val updateValue = rememberUpdatedState(onChange)
    AndroidView(
        modifier = modifier,
        factory = { context ->
            EditText(context).apply {
                inputType = InputType.TYPE_CLASS_NUMBER
                setSingleLine(true)
                setTextColor(AppColors.TextPrimary.toArgb())
                setHintTextColor(AppColors.TextMuted.toArgb())
                textSize = 19f
                background = null
                setPadding(0, 0, 0, 0)
                isSaveEnabled = false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
                    setAutofillHints(AUTOFILL_HINT_EMAIL_OTP)
                }
                // The surrounding challenge key replaces this view when a new code is issued.
                setText(value)
                setSelection(value.length)
                doAfterTextChanged { text ->
                    val input = text?.toString().orEmpty()
                    val cleaned = cleanOtp(input)
                    if (input != cleaned) {
                        val caret = selectionStart.coerceIn(0, cleaned.length)
                        setText(cleaned)
                        setSelection(caret)
                    } else {
                        updateValue.value(cleaned)
                    }
                }
            }
        },
        update = { field ->
            field.contentDescription = label
            field.hint = "000000"
            field.isEnabled = enabled
        },
    )
}
