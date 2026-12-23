package app.yougram.feature.auth.data

import app.yougram.core.telegram.TelegramException
import dev.g000sha256.tdl.dto.*

internal enum class AuthAction {
    Phone, Qr, CancelQr, Code, Password, Email, EmailCode, Resend, Register;

    fun accepts(state: AuthorizationState): Boolean = when (this) {
        Phone, Qr -> state is AuthorizationStateWaitPhoneNumber || state is AuthorizationStateWaitCode ||
            state is AuthorizationStateWaitPassword || state is AuthorizationStateWaitRegistration ||
            state is AuthorizationStateWaitEmailAddress || state is AuthorizationStateWaitEmailCode ||
            state is AuthorizationStateWaitPremiumPurchase
        CancelQr -> state is AuthorizationStateWaitOtherDeviceConfirmation
        Code -> state is AuthorizationStateWaitCode
        Password -> state is AuthorizationStateWaitPassword
        Email -> state is AuthorizationStateWaitEmailAddress
        EmailCode -> state is AuthorizationStateWaitEmailCode
        Register -> state is AuthorizationStateWaitRegistration
        Resend -> state is AuthorizationStateWaitEmailCode ||
            (state is AuthorizationStateWaitCode && state.codeInfo.nextType != null)
    }
}

internal class AuthRequestPending : Exception()
internal class ResendUnavailable : Exception()

/** Never replay a phone number, code or password if the screen is behind TDLib. */
internal suspend fun performAuthAction(
    action: AuthAction,
    refresh: suspend () -> AuthorizationState,
    send: suspend (AuthorizationState) -> Unit,
) {
    var before = refresh()
    if (action == AuthAction.Phone && before is AuthorizationStateWaitTdlibParameters) {
        // Only re-read readiness. Never repeat setAuthenticationPhoneNumber.
        for (wait in listOf(200L, 400L, 800L, 1200L)) {
            kotlinx.coroutines.delay(wait)
            before = refresh()
            if (before !is AuthorizationStateWaitTdlibParameters) break
        }
        if (before is AuthorizationStateWaitTdlibParameters) throw AuthRequestPending()
    }
    if (!action.accepts(before)) {
        if (action == AuthAction.Resend && before is AuthorizationStateWaitCode) throw ResendUnavailable()
        return
    }
    try {
        send(before)
    } catch (e: TelegramException) {
        if (!e.message.contains("unexpected", ignoreCase = true)) throw e
        val now = refresh()
        // The update might have arrived between the local check and the request.
        if (now == before) throw AuthRequestPending()
    }
}

internal fun AuthorizationStateWaitCode.matchesPhone(digits: String): Boolean =
    digits.isNotEmpty() && codeInfo.phoneNumber.filter(Char::isDigit) == digits

internal fun AuthenticationCodeType.via(): CodeVia = when (this) {
    is AuthenticationCodeTypeTelegramMessage -> CodeVia.Telegram
    is AuthenticationCodeTypeFirebaseAndroid, is AuthenticationCodeTypeFirebaseIos -> CodeVia.Firebase
    is AuthenticationCodeTypeFragment -> CodeVia.Fragment
    is AuthenticationCodeTypeMissedCall -> CodeVia.MissedCall
    is AuthenticationCodeTypeCall, is AuthenticationCodeTypeFlashCall -> CodeVia.Call
    is AuthenticationCodeTypeSms, is AuthenticationCodeTypeSmsWord, is AuthenticationCodeTypeSmsPhrase -> CodeVia.Sms
    else -> CodeVia.Unknown
}

internal fun AuthorizationState?.toStep(): AuthStep = when (this) {
    null, is AuthorizationStateWaitTdlibParameters, is AuthorizationStateLoggingOut,
    is AuthorizationStateClosing, is AuthorizationStateClosed -> AuthStep.Loading
    is AuthorizationStateWaitPhoneNumber -> AuthStep.EnterPhone
    is AuthorizationStateWaitOtherDeviceConfirmation -> AuthStep.QrLogin(link)
    is AuthorizationStateWaitCode -> AuthStep.EnterCode(
        phoneHint = codeInfo.phoneNumber,
        via = codeInfo.type.via(),
        timeoutSec = codeInfo.timeout.coerceAtLeast(0),
        canResend = codeInfo.nextType != null,
        nextVia = codeInfo.nextType?.via(),
        textCode = codeInfo.type is AuthenticationCodeTypeSmsWord || codeInfo.type is AuthenticationCodeTypeSmsPhrase,
    )
    is AuthorizationStateWaitEmailAddress -> AuthStep.EnterEmail
    is AuthorizationStateWaitEmailCode -> AuthStep.EnterEmailCode(codeInfo.emailAddressPattern)
    is AuthorizationStateWaitPassword -> AuthStep.EnterPassword(passwordHint)
    is AuthorizationStateWaitRegistration -> AuthStep.Register(termsOfService.text.text, termsOfService.minUserAge)
    is AuthorizationStateWaitPremiumPurchase -> AuthStep.PremiumRequired
    is AuthorizationStateReady -> AuthStep.Ready
    else -> AuthStep.Unsupported
}
