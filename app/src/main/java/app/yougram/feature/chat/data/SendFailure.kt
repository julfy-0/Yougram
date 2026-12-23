package app.yougram.feature.chat.data

import app.yougram.core.i18n.tr
import dev.g000sha256.tdl.dto.MessageSendingStateFailed
import kotlin.math.ceil

internal fun MessageSendingStateFailed.canResendUnchanged(): Boolean =
    canRetry && !needAnotherSender && !needAnotherReplyQuote && !needDropReply && requiredPaidMessageStarCount == 0L

internal fun MessageSendingStateFailed.failureHint(): String = when {
    requiredPaidMessageStarCount > 0L -> tr("Отправка требует оплаты звёздами")
    needAnotherSender -> tr("Измените отправителя сообщения")
    needAnotherReplyQuote -> tr("Выберите цитату заново")
    needDropReply -> tr("Исходное сообщение недоступно. Отправьте без ответа")
    retryAfter > 0.0 -> tr("Повторите отправку через {0} сек.", ceil(retryAfter).toInt())
    error.message.contains("WRITE_FORBIDDEN") -> tr("В этом чате запрещено отправлять сообщения")
    error.message.contains("MESSAGE_TOO_LONG") -> tr("Сообщение слишком длинное")
    canResendUnchanged() -> tr("Не отправлено. Зажмите сообщение, чтобы повторить")
    else -> tr("Не удалось отправить сообщение")
}
