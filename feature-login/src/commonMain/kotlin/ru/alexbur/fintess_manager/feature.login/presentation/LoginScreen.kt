package ru.alexbur.fintess_manager.feature.login.presentation

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Button
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.LinearProgressIndicator
import androidx.compose.material.MaterialTheme
import androidx.compose.material.OutlinedTextField
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TextFieldDefaults
import androidx.compose.material.darkColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fitnessmanager.feature_login.generated.resources.Res
import fitnessmanager.feature_login.generated.resources.login_change_email
import fitnessmanager.feature_login.generated.resources.login_code
import fitnessmanager.feature_login.generated.resources.login_code_sent
import fitnessmanager.feature_login.generated.resources.login_confirm
import fitnessmanager.feature_login.generated.resources.login_connection_error
import fitnessmanager.feature_login.generated.resources.login_delivery_failed
import fitnessmanager.feature_login.generated.resources.login_email
import fitnessmanager.feature_login.generated.resources.login_expired
import fitnessmanager.feature_login.generated.resources.login_get_code
import fitnessmanager.feature_login.generated.resources.login_invalid_code
import fitnessmanager.feature_login.generated.resources.login_invalid_input
import fitnessmanager.feature_login.generated.resources.login_rate_limited
import fitnessmanager.feature_login.generated.resources.login_resend
import fitnessmanager.feature_login.generated.resources.login_resend_countdown
import fitnessmanager.feature_login.generated.resources.login_return_to_code
import fitnessmanager.feature_login.generated.resources.login_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview
import org.koin.compose.viewmodel.koinViewModel
import ru.alexbur.fintess_manager.uikit.AppColors

@Composable
internal fun LoginScreen(
    onSignedIn: () -> Unit,
    viewModel: LoginViewModel = koinViewModel(),
) {
    val state by viewModel.viewState.collectAsStateWithLifecycle()
    val signedIn by rememberUpdatedState(onSignedIn)
    LaunchedEffect(viewModel) { viewModel.signedIn.collect { signedIn() } }
    LoginContent(
        state,
        viewModel::enterEmail,
        viewModel::enterOtp,
        viewModel::requestCode,
        viewModel::confirm,
        viewModel::changeEmail,
    )
}

@Composable
private fun LoginContent(
    state: LoginViewState,
    enterEmail: (String) -> Unit,
    enterOtp: (String) -> Unit,
    requestCode: () -> Unit,
    confirm: () -> Unit,
    changeEmail: () -> Unit,
) {
    MaterialTheme(
        colors =
            darkColors(
                primary = AppColors.PurpleEnd,
                onPrimary = AppColors.BgScreen,
                background = AppColors.BgScreen,
                onBackground = AppColors.TextPrimary,
                surface = AppColors.BgCard,
                onSurface = AppColors.TextPrimary,
                error = AppColors.GradientRedOrangeStart,
            ),
    ) {
        Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .widthIn(max = 440.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    stringResource(Res.string.login_title),
                    color = AppColors.TextPrimary,
                    style = MaterialTheme.typography.h4,
                    fontWeight = FontWeight.Bold,
                )
                if (!state.showCodeStep) {
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = enterEmail,
                        label = { Text(stringResource(Res.string.login_email)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !state.busy,
                        singleLine = true,
                        colors =
                            TextFieldDefaults.outlinedTextFieldColors(
                                textColor = AppColors.TextPrimary,
                                unfocusedLabelColor = AppColors.TextSecondary,
                                unfocusedBorderColor = AppColors.TextMuted,
                            ),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { requestCode() }),
                    )
                    val label = if (state.canReturnToCode) Res.string.login_return_to_code else Res.string.login_get_code
                    LoginButton(stringResource(label), state.canRequestCode, requestCode)
                } else {
                    CodeStep(state, enterOtp, requestCode, confirm, changeEmail)
                }
                state.error?.let {
                    Text(
                        stringResource(it.resource()),
                        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colors.error,
                    )
                }
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CodeStep(
    state: LoginViewState,
    enterOtp: (String) -> Unit,
    requestCode: () -> Unit,
    confirm: () -> Unit,
    changeEmail: () -> Unit,
) {
    Text(
        if (state.waitingForReplacement) state.email else stringResource(Res.string.login_code_sent, state.email),
        color = AppColors.TextPrimary,
    )
    if (state.challenge != null) {
        val label = stringResource(Res.string.login_code)
        Text(label, color = AppColors.TextSecondary)
        key(state.challenge.challengeId) {
            OtpField(
                value = state.otp,
                enabled = !state.busy && !state.expired,
                label = label,
                onChange = enterOtp,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .border(1.dp, AppColors.TextMuted, RoundedCornerShape(6.dp))
                        .padding(horizontal = 12.dp),
            )
        }
        LoginButton(stringResource(Res.string.login_confirm), state.canConfirm, confirm)
    }
    val secondaryColors =
        ButtonDefaults.textButtonColors(
            contentColor = AppColors.TextPrimary,
            disabledContentColor = AppColors.TextSecondary,
        )
    TextButton(
        onClick = requestCode,
        enabled = state.canRequestCode,
        modifier = Modifier.heightIn(min = 48.dp),
        colors = secondaryColors,
    ) {
        Text(
            if (state.resendSeconds > 0) {
                stringResource(Res.string.login_resend_countdown, state.resendSeconds)
            } else {
                stringResource(Res.string.login_resend)
            },
        )
    }
    TextButton(
        onClick = changeEmail,
        enabled = !state.busy,
        modifier = Modifier.heightIn(min = 48.dp),
        colors = secondaryColors,
    ) {
        Text(stringResource(Res.string.login_change_email))
    }
}

@Composable
private fun LoginButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(12.dp),
        colors =
            ButtonDefaults.buttonColors(
                backgroundColor = AppColors.PurpleEnd,
                contentColor = AppColors.BgScreen,
                disabledBackgroundColor = AppColors.BgCard,
                disabledContentColor = AppColors.TextSecondary,
            ),
    ) {
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

private fun LoginError.resource() =
    when (this) {
        LoginError.InvalidInput -> Res.string.login_invalid_input
        LoginError.InvalidCode -> Res.string.login_invalid_code
        LoginError.Expired -> Res.string.login_expired
        LoginError.RateLimited -> Res.string.login_rate_limited
        LoginError.Delivery -> Res.string.login_delivery_failed
        LoginError.Connection -> Res.string.login_connection_error
    }

@Composable
internal expect fun OtpField(
    value: String,
    enabled: Boolean,
    label: String,
    onChange: (String) -> Unit,
    modifier: Modifier,
)

@Preview
@Composable
private fun LoginPreview() {
    LoginContent(LoginViewState(email = "name@example.com"), {}, {}, {}, {}, {})
}
