package ru.alexbur.fintess_manager.feature.login.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.UIKitInteropInteractionMode
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.ObjCAction
import platform.CoreGraphics.CGRectMake
import platform.UIKit.UIColor
import platform.UIKit.UIControlEventEditingChanged
import platform.UIKit.UIFont
import platform.UIKit.UIKeyboardTypeNumberPad
import platform.UIKit.UITextContentTypeOneTimeCode
import platform.UIKit.UITextField
import platform.UIKit.setAccessibilityLabel
import platform.objc.sel_registerName

@OptIn(ExperimentalComposeUiApi::class, ExperimentalForeignApi::class)
@Composable
internal actual fun OtpField(
    value: String,
    enabled: Boolean,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
) {
    val updateValue = rememberUpdatedState(onChange)
    UIKitView(
        factory = {
            // The surrounding challenge key replaces this view when a new code is issued.
            OneTimeCodeTextField { updateValue.value(it) }.apply { text = value }
        },
        modifier = modifier,
        properties =
            UIKitInteropProperties(
                interactionMode = UIKitInteropInteractionMode.NonCooperative,
                isNativeAccessibilityEnabled = true,
            ),
        update = { field ->
            field.setAccessibilityLabel(label)
            field.enabled = enabled
        },
    )
}

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
private class OneTimeCodeTextField(
    private val onChange: (String) -> Unit,
) : UITextField(CGRectMake(0.0, 0.0, 0.0, 0.0)) {
    init {
        keyboardType = UIKeyboardTypeNumberPad
        textContentType = UITextContentTypeOneTimeCode
        textColor = UIColor.whiteColor
        font = UIFont.systemFontOfSize(19.0)
        addTarget(this, sel_registerName("editingChanged"), UIControlEventEditingChanged)
    }

    @ObjCAction
    fun editingChanged() {
        val input = text.orEmpty()
        val cleaned = cleanOtp(input)
        if (input != cleaned) text = cleaned
        onChange(cleaned)
    }
}
