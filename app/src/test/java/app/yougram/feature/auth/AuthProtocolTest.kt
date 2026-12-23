package app.yougram.feature.auth

import app.yougram.core.telegram.TelegramException
import app.yougram.feature.auth.data.*
import dev.g000sha256.tdl.dto.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AuthProtocolTest {
    @Test fun ownStaleAccountCanAuthenticateAndSimilarNumbersAreNotDuplicates() {
        val records = listOf(
            app.yougram.feature.account.data.AccountEntry("one", userId = 1, phone = "+1 202 555-0101"),
            app.yougram.feature.account.data.AccountEntry("blank", phone = "12025550102"),
        )
        assertNull(duplicateAccountId(records, "one", "12025550101"))
        assertNull(duplicateAccountId(records, "blank", "18005550101"))
        assertNull(duplicateAccountId(records, "one", "12025550102"))
        assertEquals("one", duplicateAccountId(records, "blank", phoneDigits("+1 (202) 555-0101")))
    }

    @Test fun slowInitializationWaitsForPhoneStateWithoutResending() = runBlocking {
        var reads = 0
        var sent = 0
        performAuthAction(AuthAction.Phone, { if (++reads == 1) AuthorizationStateWaitTdlibParameters() else phone }) {
            sent++
        }
        assertEquals(2, reads)
        assertEquals(1, sent)
    }

    private val phone = AuthorizationStateWaitPhoneNumber()
    private val qr = AuthorizationStateWaitOtherDeviceConfirmation("test")
    private val code = AuthorizationStateWaitCode(
        AuthenticationCodeInfo("+1 555 0100", AuthenticationCodeTypeTelegramMessage(5), AuthenticationCodeTypeSms(5), 10),
    )
    private val password = AuthorizationStateWaitPassword("", false, false, "")
    private val ready = AuthorizationStateReady()

    @Test fun noAuthenticationCallsDuringStartupOrShutdown() {
        for (state in listOf(AuthorizationStateWaitTdlibParameters(), AuthorizationStateClosing(), AuthorizationStateClosed(), ready)) {
            assertFalse(AuthAction.entries.any { it.accepts(state) })
        }
    }

    @Test fun qrMustEndBeforePhoneEntry() {
        assertFalse(AuthAction.Phone.accepts(qr))
        assertFalse(AuthAction.Qr.accepts(qr))
        assertTrue(AuthAction.CancelQr.accepts(qr))
        assertTrue(AuthAction.Phone.accepts(phone))
        assertFalse(AuthAction.CancelQr.accepts(phone))
    }

    @Test fun staleQrCancelCannotLogOutAnApprovedAccount() = runBlocking {
        var calls = 0
        for (state in listOf(ready, password, code, phone)) {
            performAuthAction(AuthAction.CancelQr, { state }) { calls++ }
        }
        assertEquals(0, calls)
    }

    @Test fun staleCodeFormDoesNotSubmitToPasswordStep() = runBlocking {
        var calls = 0
        performAuthAction(AuthAction.Code, { password }) { calls++ }
        assertEquals(0, calls)
        assertTrue(password.toStep() is AuthStep.EnterPassword)
    }

    @Test fun rereadAfterTransitionDoesNotSendTwice() = runBlocking {
        var sends = 0
        var checks = 0
        performAuthAction(AuthAction.Phone, { if (++checks == 1) phone else code }) {
            sends++
            throw TelegramException(400, "Call to setAuthenticationPhoneNumber unexpected")
        }
        assertEquals(1, sends)
        assertEquals(2, checks)
    }

    @Test fun pendingQueryDoesNotLoop() = runBlocking {
        var sends = 0
        val error = runCatching {
            performAuthAction(AuthAction.Phone, { phone }) {
                sends++
                throw TelegramException(400, "Call to setAuthenticationPhoneNumber unexpected")
            }
        }.exceptionOrNull()
        assertTrue(error is AuthRequestPending)
        assertEquals(1, sends)
    }

    @Test fun invalidCodeAndRateLimitsAreNotRetriedOrMasked() = runBlocking {
        for (message in listOf("PHONE_CODE_INVALID", "FLOOD_WAIT_60")) {
            val rejection = TelegramException(400, message)
            val error = runCatching { performAuthAction(AuthAction.Code, { code }) { throw rejection } }.exceptionOrNull()
            assertSame(rejection, error)
        }
    }

    @Test fun restoredCodeUsesServerPhoneAndTimeout() {
        assertTrue(code.matchesPhone("15550100"))
        assertFalse(code.matchesPhone("15550101"))
        val step = code.toStep() as AuthStep.EnterCode
        assertEquals(10, step.timeoutSec)
        assertEquals(CodeVia.Telegram, step.via)
        assertEquals(CodeVia.Sms, step.nextVia)
        assertEquals(code.codeInfo.phoneNumber, step.phoneHint)
        assertFalse(step.toString().contains(step.phoneHint))
    }

    @Test fun wordCodesAreNotForcedToNumbersAndResendNeedsNextType() {
        val state = AuthorizationStateWaitCode(
            AuthenticationCodeInfo("test", AuthenticationCodeTypeSmsWord("a"), null, 0),
        )
        assertTrue((state.toStep() as AuthStep.EnterCode).textCode)
        assertFalse(AuthAction.Resend.accepts(state))
    }

    @Test fun emailAndRegistrationHaveSeparateSteps() {
        val email = AuthorizationStateWaitEmailAddress(false, false)
        val inbox = AuthorizationStateWaitEmailCode(false, false,
            EmailAddressAuthenticationCodeInfo("t***@example.org", 6), EmailAddressResetStateAvailable(10))
        assertEquals(AuthStep.EnterEmail, email.toStep())
        assertTrue(inbox.toStep() is AuthStep.EnterEmailCode)
        assertTrue(AuthAction.EmailCode.accepts(inbox))
        assertFalse(AuthAction.Code.accepts(inbox))
        val registration = AuthorizationStateWaitRegistration(TermsOfService(FormattedText("Terms", emptyArray()), 18, true))
        assertEquals(AuthStep.Register("Terms", 18), registration.toStep())
        assertTrue(AuthAction.Register.accepts(registration))
        assertFalse(AuthAction.Register.accepts(code))
    }
}
