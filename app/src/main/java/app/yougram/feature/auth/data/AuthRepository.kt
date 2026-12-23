package app.yougram.feature.auth.data

import app.yougram.feature.account.data.AccountEntry
import app.yougram.core.telegram.TelegramClient
import app.yougram.core.telegram.getOrThrow
import app.yougram.feature.account.data.AccountManager
import dev.g000sha256.tdl.dto.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/** Упрощённые шаги авторизации для UI. */
sealed interface AuthStep {
    data object Loading : AuthStep
    data object MissingCredentials : AuthStep
    data object EnterPhone : AuthStep
    /** Вход по QR: [link] (tg://login?token=…) TDLib сам обновляет, пока QR не отсканирован. */
    data class QrLogin(val link: String) : AuthStep {
        override fun toString(): String = "[redacted]"
    }
    /**
     * [via] — куда Telegram отправил код (по имени типа из codeInfo), [timeoutSec] — через сколько секунд
     * можно запросить код повторно другим способом, [canResend] — есть ли следующий способ доставки,
     * [nextVia] — какой именно (SMS / звонок), [phoneHint] — номер, на который ушёл код (чтобы заметить опечатку).
     */
    data class EnterCode(
        val phoneHint: String,
        val via: CodeVia = CodeVia.Unknown,
        val timeoutSec: Int = 0,
        val canResend: Boolean = false,
        val nextVia: CodeVia? = null,
        val textCode: Boolean = false,
    ) : AuthStep {
        override fun toString(): String = "[redacted]"
    }
    data class EnterPassword(val hint: String) : AuthStep {
        override fun toString(): String = "[redacted]"
    }
    data object Ready : AuthStep
    data object StartupFailed : AuthStep
    data object EnterEmail : AuthStep
    data class EnterEmailCode(val pattern: String) : AuthStep {
        override fun toString(): String = "[redacted]"
    }
    data class Register(val terms: String, val minAge: Int) : AuthStep
    data object PremiumRequired : AuthStep
    data object Unsupported : AuthStep
}

enum class CodeVia { Telegram, Sms, Call, MissedCall, Firebase, Fragment, Unknown }

/** Номер уже добавлен как аккаунт (в оригинале диалог «AccountAlreadyLoggedIn» с переключением). */
class AccountAlreadyAddedException(val accountId: String) : Exception(MESSAGE) {
    companion object {
        const val MESSAGE = "ACCOUNT_ALREADY_ADDED"
    }
}

internal fun phoneDigits(raw: String): String = buildString {
    for (c in raw) c.digitToIntOrNull()?.let { append(it) }
}

// A remembered account can have an expired session. Never block its own reauthorization.
internal fun duplicateAccountId(entries: List<AccountEntry>, active: String, digits: String): String? {
    if (digits.isBlank()) return null
    val matches = entries.filter { !it.isBlank && phoneDigits(it.phone) == digits }
    if (matches.any { it.id == active }) return null
    return matches.firstOrNull()?.id
}

class AuthRepository(
    private val telegram: TelegramClient,
    private val codeSettings: PhoneAuthSettingsFactory,
    private val accounts: AccountManager,
) {

    private val requests = Mutex()
    private var firebaseFallbackUsed = false

    val step: Flow<AuthStep> = combine(
        telegram.authState, telegram.credentialsMissing, telegram.initializationFailed,
    ) { state, missing, failed ->
        when {
            missing -> AuthStep.MissingCredentials
            failed -> AuthStep.StartupFailed
            else -> state.toStep()
        }
    }

    private suspend fun request(action: AuthAction, send: suspend (AuthorizationState) -> Unit) =
        requests.withLock { performAuthAction(action, telegram::refreshAuthState, send) }

    suspend fun retryInitialization() = telegram.retryInitialization()

    suspend fun sendPhone(phone: String) {
        val digits = phoneDigits(phone)
        if (digits.isBlank()) throw IllegalArgumentException("PHONE_NUMBER_INVALID")
        duplicateAccountId(accounts.accounts.value, accounts.activeAccountId.value, digits)?.let {
            throw AccountAlreadyAddedException(it)
        }

        request(AuthAction.Phone) { state ->
            if (state is AuthorizationStateWaitCode && state.matchesPhone(digits)) return@request
            firebaseFallbackUsed = false
            telegram.client.setAuthenticationPhoneNumber(
                phoneNumber = "+$digits", settings = withContext(Dispatchers.IO) { codeSettings.create(digits) },
            ).getOrThrow()
        }
    }

    suspend fun requestQr() = request(AuthAction.Qr) {
        telegram.client.requestQrCodeAuthentication(otherUserIds = longArrayOf()).getOrThrow()
    }

    /** TDLib persists pending QR authorization across close(). Cancel only the unfinished sign-in. */
    suspend fun cancelQr() = request(AuthAction.CancelQr) {
        val id = telegram.accountDirName
        if (accounts.activeAccountId.value != id ||
            accounts.accounts.value.none { it.id == id && it.isBlank } ||
            telegram.authState.value !is AuthorizationStateWaitOtherDeviceConfirmation
        ) throw AuthRequestPending()
        telegram.client.logOut().getOrThrow()
        withTimeoutOrNull(10_000) { telegram.authState.first { it is AuthorizationStateClosed } }
        if (accounts.activeAccountId.value == id) accounts.reloadCurrent()
    }

    suspend fun resendCode() = request(AuthAction.Resend) {
        telegram.client.resendAuthenticationCode().getOrThrow()
    }

    /** Only after the server timeout, and only for the same pending Firebase challenge. */
    suspend fun fallbackFromFirebase(expected: AuthStep.EnterCode) = request(AuthAction.Resend) { state ->
        if (firebaseFallbackUsed || expected.via != CodeVia.Firebase || !expected.canResend ||
            state !is AuthorizationStateWaitCode || !state.matchesPhone(expected.phoneHint.filter(Char::isDigit)) ||
            state.codeInfo.type.via() != CodeVia.Firebase
        ) return@request
        firebaseFallbackUsed = true
        telegram.client.resendAuthenticationCode().getOrThrow()
    }

    suspend fun sendCode(code: String) = request(AuthAction.Code) {
        telegram.client.checkAuthenticationCode(code = code.trim()).getOrThrow()
    }

    suspend fun sendPassword(password: String) = request(AuthAction.Password) {
        telegram.client.checkAuthenticationPassword(password = password).getOrThrow()
    }

    suspend fun sendEmail(email: String) = request(AuthAction.Email) {
        telegram.client.setAuthenticationEmailAddress(email.trim()).getOrThrow()
    }

    suspend fun sendEmailCode(code: String) = request(AuthAction.EmailCode) {
        telegram.client.checkAuthenticationEmailCode(EmailAddressAuthenticationCode(code.trim())).getOrThrow()
    }

    suspend fun register(firstName: String, lastName: String) = request(AuthAction.Register) {
        telegram.client.registerUser(firstName.trim(), lastName.trim(), true).getOrThrow()
    }
}
