package app.yougram.feature.settings.general

import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.dto.Address
import dev.g000sha256.tdl.dto.InputFile
import dev.g000sha256.tdl.dto.InputFileLocal
import dev.g000sha256.tdl.dto.InputIdentityDocument
import dev.g000sha256.tdl.dto.InputPassportElement
import dev.g000sha256.tdl.dto.InputPassportElementAddress
import dev.g000sha256.tdl.dto.InputPassportElementBankStatement
import dev.g000sha256.tdl.dto.InputPassportElementDriverLicense
import dev.g000sha256.tdl.dto.InputPassportElementEmailAddress
import dev.g000sha256.tdl.dto.InputPassportElementIdentityCard
import dev.g000sha256.tdl.dto.InputPassportElementInternalPassport
import dev.g000sha256.tdl.dto.InputPassportElementPassport
import dev.g000sha256.tdl.dto.InputPassportElementPassportRegistration
import dev.g000sha256.tdl.dto.InputPassportElementPersonalDetails
import dev.g000sha256.tdl.dto.InputPassportElementPhoneNumber
import dev.g000sha256.tdl.dto.InputPassportElementRentalAgreement
import dev.g000sha256.tdl.dto.InputPassportElementTemporaryRegistration
import dev.g000sha256.tdl.dto.InputPassportElementUtilityBill
import dev.g000sha256.tdl.dto.InputPersonalDocument
import dev.g000sha256.tdl.dto.PassportElement
import dev.g000sha256.tdl.dto.PassportElementAddress
import dev.g000sha256.tdl.dto.PassportElementBankStatement
import dev.g000sha256.tdl.dto.PassportElementDriverLicense
import dev.g000sha256.tdl.dto.PassportElementEmailAddress
import dev.g000sha256.tdl.dto.PassportElementIdentityCard
import dev.g000sha256.tdl.dto.PassportElementInternalPassport
import dev.g000sha256.tdl.dto.PassportElementPassport
import dev.g000sha256.tdl.dto.PassportElementPassportRegistration
import dev.g000sha256.tdl.dto.PassportElementPersonalDetails
import dev.g000sha256.tdl.dto.PassportElementPhoneNumber
import dev.g000sha256.tdl.dto.PassportElementRentalAgreement
import dev.g000sha256.tdl.dto.PassportElementTemporaryRegistration
import dev.g000sha256.tdl.dto.PassportElementType
import dev.g000sha256.tdl.dto.PassportElementTypeAddress
import dev.g000sha256.tdl.dto.PassportElementTypeBankStatement
import dev.g000sha256.tdl.dto.PassportElementTypeDriverLicense
import dev.g000sha256.tdl.dto.PassportElementTypeEmailAddress
import dev.g000sha256.tdl.dto.PassportElementTypeIdentityCard
import dev.g000sha256.tdl.dto.PassportElementTypeInternalPassport
import dev.g000sha256.tdl.dto.PassportElementTypePassport
import dev.g000sha256.tdl.dto.PassportElementTypePassportRegistration
import dev.g000sha256.tdl.dto.PassportElementTypePersonalDetails
import dev.g000sha256.tdl.dto.PassportElementTypePhoneNumber
import dev.g000sha256.tdl.dto.PassportElementTypeRentalAgreement
import dev.g000sha256.tdl.dto.PassportElementTypeTemporaryRegistration
import dev.g000sha256.tdl.dto.PassportElementTypeUtilityBill
import dev.g000sha256.tdl.dto.PassportElementUtilityBill
import dev.g000sha256.tdl.dto.PassportAuthorizationForm
import dev.g000sha256.tdl.dto.PersonalDetails
import dev.g000sha256.tdl.dto.PhoneNumberCodeTypeVerify
import dev.g000sha256.tdl.dto.Date as TdDate

/** Виды данных Паспорта Telegram (порт PassportActivity: личные данные, документы, адрес, телефон, почта). */
enum class PassportKind(val title: String, val hasReverse: Boolean = false) {
    PersonalDetails("Личные данные"),
    Passport("Паспорт"),
    IdentityCard("Удостоверение личности", hasReverse = true),
    DriverLicense("Водительские права", hasReverse = true),
    InternalPassport("Внутренний паспорт"),
    Address("Адрес"),
    UtilityBill("Счёт за коммунальные услуги"),
    BankStatement("Банковская выписка"),
    RentalAgreement("Договор аренды"),
    PassportRegistration("Регистрация по паспорту"),
    TemporaryRegistration("Временная регистрация"),
    Phone("Номер телефона"),
    Email("Электронная почта");

    /** Документ, удостоверяющий личность: номер, срок действия, фото сторон. */
    val isIdentity: Boolean get() = this in setOf(Passport, IdentityCard, DriverLicense, InternalPassport)

    /** Документ, подтверждающий адрес: только фото. */
    val isAddressProof: Boolean
        get() = this in setOf(UtilityBill, BankStatement, RentalAgreement, PassportRegistration, TemporaryRegistration)
}

/** Что сейчас хранится в Паспорте для одного вида данных. */
data class PassportEntry(
    val kind: PassportKind,
    val summary: String,
    val number: String = "",
    val expiry: String = "",
    val personal: PersonalDetails? = null,
    val address: Address? = null,
)

/** Поля формы личных данных (дата в формате ДД.ММ.ГГГГ разбирается в экране). */
data class PersonalForm(
    val firstName: String,
    val middleName: String,
    val lastName: String,
    val birthdate: TdDate,
    val gender: String,
    val countryCode: String,
    val residenceCountryCode: String,
)

fun TdDate.format(): String = "%02d.%02d.%04d".format(day, month, year)

/** Подходящий вид данных для одного требования запроса: что ждёт сервис и что уже есть у пользователя. */
data class RequestOption(
    val kind: PassportKind,
    val selfieRequired: Boolean,
    val translationRequired: Boolean,
    /** Сохранённые данные этого вида; null — ещё не заполнено. */
    val entry: PassportEntry?,
    /** Сообщения об ошибках от сервиса по этому виду данных. */
    val errors: List<String>,
    /** Заполнено ли всё, что требует сервис (селфи и переводы тоже). */
    val ready: Boolean,
)

/** Одно требование запроса: достаточно любого из [options]. */
data class RequestItem(val options: List<RequestOption>)

/** Загруженный запрос Паспорта от бота. */
data class PassportRequestForm(
    val id: Int,
    val botName: String,
    val privacyPolicyUrl: String,
    val required: List<RequestItem>,
)

/**
 * Все обращения TDLib для Паспорта — здесь. Запросы от ботов (не проверено компилятором):
 * getPassportAuthorizationForm(botUserId, scope, publicKey, nonce) → PassportAuthorizationForm(id, requiredElements, privacyPolicyUrl),
 * PassportRequiredElement.suitableElements → PassportSuitableElement(type, isSelfieRequired, isTranslationRequired),
 * getPassportAuthorizationFormAvailableElements(authorizationFormId, password) → PassportElementsWithErrors(elements, errors),
 * PassportElementError(type, message), sendPassportAuthorizationForm(authorizationFormId, types), getUser(userId).firstName / lastName,
 * IdentityDocument.selfie / translation.
 *
 * Остальное (не проверено компилятором): getPasswordState().hasPassword/hasPassportData,
 * getAllPassportElements(password).elements, setPassportElement(element, password), deletePassportElement(type),
 * InputIdentityDocument(number, expirationDate, frontSide, reverseSide, selfie, translation),
 * InputPersonalDocument(files, translation), sendEmailAddressVerificationCode / checkEmailAddressVerificationCode,
 * sendPhoneNumberCode(phoneNumber, settings, type) / checkPhoneNumberCode(code).
 */
class PassportApi(private val client: TdlClient) {

    /** (есть облачный пароль, есть сохранённые данные Паспорта). */
    suspend fun state(): Pair<Boolean, Boolean> {
        val s = client.getPasswordState().getOrThrow()
        return s.hasPassword to s.hasPassportData
    }

    suspend fun load(password: String): Map<PassportKind, PassportEntry> {
        val list = client.getAllPassportElements(password = password).getOrThrow().elements
        val out = LinkedHashMap<PassportKind, PassportEntry>()
        list.forEach { e -> e.toEntry()?.let { out[it.kind] = it } }
        return out
    }

    // ---- Запросы данных от ботов и сервисов ----

    /** Загружает запрос (без пароля: данные пользователя ещё закрыты). */
    suspend fun loadForm(botUserId: Long, scope: String, publicKey: String, nonce: String): PassportAuthorizationForm =
        client.getPassportAuthorizationForm(
            botUserId = botUserId,
            scope = scope,
            publicKey = publicKey,
            nonce = nonce,
        ).getOrThrow()

    suspend fun botName(botUserId: Long): String {
        val u = client.getUser(userId = botUserId).getOrThrow()
        return "${u.firstName} ${u.lastName}".trim()
    }

    /** Открывает данные пользователя паролем и сопоставляет их с требованиями запроса. Неверный пароль → исключение PASSWORD_HASH_INVALID. */
    suspend fun matchForm(form: PassportAuthorizationForm, botName: String, password: String): PassportRequestForm {
        val res = client.getPassportAuthorizationFormAvailableElements(
            authorizationFormId = form.id,
            password = password,
        ).getOrThrow()
        val have = HashMap<PassportKind, PassportElement>()
        res.elements.forEach { e -> e.toEntry()?.let { have[it.kind] = e } }
        val errors = HashMap<PassportKind, MutableList<String>>()
        res.errors.forEach { err -> err.type.toKind()?.let { errors.getOrPut(it) { ArrayList() }.add(err.message) } }
        val items = form.requiredElements.map { req ->
            RequestItem(
                req.suitableElements.mapNotNull { s ->
                    val kind = s.type.toKind() ?: return@mapNotNull null
                    val element = have[kind]
                    val entry = element?.toEntry()
                    val (selfie, translations) = element?.docExtras() ?: (false to 0)
                    val errs = errors[kind].orEmpty()
                    RequestOption(
                        kind = kind,
                        selfieRequired = s.isSelfieRequired,
                        translationRequired = s.isTranslationRequired,
                        entry = entry,
                        errors = errs,
                        ready = entry != null && errs.isEmpty() &&
                            (!s.isSelfieRequired || selfie) && (!s.isTranslationRequired || translations > 0),
                    )
                },
            )
        }
        return PassportRequestForm(form.id, botName, form.privacyPolicyUrl, items)
    }

    /** Отправляет выбранные виды данных сервису. */
    suspend fun sendForm(formId: Int, kinds: List<PassportKind>) {
        client.sendPassportAuthorizationForm(
            authorizationFormId = formId,
            types = kinds.map { it.toType() }.toTypedArray(),
        ).getOrThrow()
    }

    private fun PassportElementType.toKind(): PassportKind? = when (this) {
        is PassportElementTypePersonalDetails -> PassportKind.PersonalDetails
        is PassportElementTypePassport -> PassportKind.Passport
        is PassportElementTypeIdentityCard -> PassportKind.IdentityCard
        is PassportElementTypeDriverLicense -> PassportKind.DriverLicense
        is PassportElementTypeInternalPassport -> PassportKind.InternalPassport
        is PassportElementTypeAddress -> PassportKind.Address
        is PassportElementTypeUtilityBill -> PassportKind.UtilityBill
        is PassportElementTypeBankStatement -> PassportKind.BankStatement
        is PassportElementTypeRentalAgreement -> PassportKind.RentalAgreement
        is PassportElementTypePassportRegistration -> PassportKind.PassportRegistration
        is PassportElementTypeTemporaryRegistration -> PassportKind.TemporaryRegistration
        is PassportElementTypePhoneNumber -> PassportKind.Phone
        is PassportElementTypeEmailAddress -> PassportKind.Email
        else -> null
    }

    /** (есть селфи, число переводов) для документа личности; для остальных видов (false, 0). */
    private fun PassportElement.docExtras(): Pair<Boolean, Int> = when (this) {
        is PassportElementPassport -> (passport.selfie != null) to passport.translation.size
        is PassportElementIdentityCard -> (identityCard.selfie != null) to identityCard.translation.size
        is PassportElementDriverLicense -> (driverLicense.selfie != null) to driverLicense.translation.size
        is PassportElementInternalPassport -> (internalPassport.selfie != null) to internalPassport.translation.size
        is PassportElementUtilityBill -> false to utilityBill.translation.size
        is PassportElementBankStatement -> false to bankStatement.translation.size
        is PassportElementRentalAgreement -> false to rentalAgreement.translation.size
        is PassportElementPassportRegistration -> false to passportRegistration.translation.size
        is PassportElementTemporaryRegistration -> false to temporaryRegistration.translation.size
        else -> false to 0
    }

    suspend fun savePersonal(password: String, f: PersonalForm) = set(
        password,
        InputPassportElementPersonalDetails(
            personalDetails = PersonalDetails(
                firstName = f.firstName,
                middleName = f.middleName,
                lastName = f.lastName,
                nativeFirstName = f.firstName,
                nativeMiddleName = f.middleName,
                nativeLastName = f.lastName,
                birthdate = f.birthdate,
                gender = f.gender,
                countryCode = f.countryCode,
                residenceCountryCode = f.residenceCountryCode,
            ),
        ),
    )

    suspend fun saveAddress(password: String, a: Address) =
        set(password, InputPassportElementAddress(address = a))

    suspend fun saveIdentity(
        kind: PassportKind,
        password: String,
        number: String,
        expiry: TdDate?,
        frontPath: String,
        reversePath: String?,
        selfiePath: String? = null,
        translationPaths: List<String> = emptyList(),
    ) {
        val doc = InputIdentityDocument(
            number = number,
            expirationDate = expiry,
            frontSide = local(frontPath),
            reverseSide = reversePath?.let { local(it) },
            selfie = selfiePath?.let { local(it) },
            translation = translationPaths.map { local(it) }.toTypedArray(),
        )
        val element: InputPassportElement = when (kind) {
            PassportKind.Passport -> InputPassportElementPassport(passport = doc)
            PassportKind.IdentityCard -> InputPassportElementIdentityCard(identityCard = doc)
            PassportKind.DriverLicense -> InputPassportElementDriverLicense(driverLicense = doc)
            PassportKind.InternalPassport -> InputPassportElementInternalPassport(internalPassport = doc)
            else -> error("Не документ личности: $kind")
        }
        set(password, element)
    }

    suspend fun saveProof(kind: PassportKind, password: String, paths: List<String>, translationPaths: List<String> = emptyList()) {
        val doc = InputPersonalDocument(
            files = paths.map { local(it) }.toTypedArray(),
            translation = translationPaths.map { local(it) }.toTypedArray(),
        )
        val element: InputPassportElement = when (kind) {
            PassportKind.UtilityBill -> InputPassportElementUtilityBill(utilityBill = doc)
            PassportKind.BankStatement -> InputPassportElementBankStatement(bankStatement = doc)
            PassportKind.RentalAgreement -> InputPassportElementRentalAgreement(rentalAgreement = doc)
            PassportKind.PassportRegistration -> InputPassportElementPassportRegistration(passportRegistration = doc)
            PassportKind.TemporaryRegistration -> InputPassportElementTemporaryRegistration(temporaryRegistration = doc)
            else -> error("Не подтверждение адреса: $kind")
        }
        set(password, element)
    }

    suspend fun sendEmailCode(email: String) {
        client.sendEmailAddressVerificationCode(emailAddress = email).getOrThrow()
    }

    suspend fun saveEmail(password: String, email: String, code: String) {
        client.checkEmailAddressVerificationCode(code = code).getOrThrow()
        set(password, InputPassportElementEmailAddress(emailAddress = email))
    }

    suspend fun sendPhoneCode(phone: String) {
        client.sendPhoneNumberCode(phoneNumber = phone, settings = null, type = PhoneNumberCodeTypeVerify()).getOrThrow()
    }

    suspend fun savePhone(password: String, phone: String, code: String) {
        client.checkPhoneNumberCode(code = code).getOrThrow()
        set(password, InputPassportElementPhoneNumber(phoneNumber = phone))
    }

    suspend fun delete(kind: PassportKind) {
        client.deletePassportElement(type = kind.toType()).getOrThrow()
    }

    private suspend fun set(password: String, element: InputPassportElement) {
        client.setPassportElement(element = element, password = password).getOrThrow()
    }

    private fun local(path: String): InputFile = InputFileLocal(path = path)

    private fun PassportKind.toType(): PassportElementType = when (this) {
        PassportKind.PersonalDetails -> PassportElementTypePersonalDetails()
        PassportKind.Passport -> PassportElementTypePassport()
        PassportKind.IdentityCard -> PassportElementTypeIdentityCard()
        PassportKind.DriverLicense -> PassportElementTypeDriverLicense()
        PassportKind.InternalPassport -> PassportElementTypeInternalPassport()
        PassportKind.Address -> PassportElementTypeAddress()
        PassportKind.UtilityBill -> PassportElementTypeUtilityBill()
        PassportKind.BankStatement -> PassportElementTypeBankStatement()
        PassportKind.RentalAgreement -> PassportElementTypeRentalAgreement()
        PassportKind.PassportRegistration -> PassportElementTypePassportRegistration()
        PassportKind.TemporaryRegistration -> PassportElementTypeTemporaryRegistration()
        PassportKind.Phone -> PassportElementTypePhoneNumber()
        PassportKind.Email -> PassportElementTypeEmailAddress()
    }

    private fun PassportElement.toEntry(): PassportEntry? = when (this) {
        is PassportElementPersonalDetails -> PassportEntry(
            PassportKind.PersonalDetails,
            "${personalDetails.firstName} ${personalDetails.lastName}".trim(),
            personal = personalDetails,
        )
        is PassportElementPassport -> identity(PassportKind.Passport, passport.number, passport.expirationDate)
        is PassportElementIdentityCard -> identity(PassportKind.IdentityCard, identityCard.number, identityCard.expirationDate)
        is PassportElementDriverLicense -> identity(PassportKind.DriverLicense, driverLicense.number, driverLicense.expirationDate)
        is PassportElementInternalPassport -> identity(PassportKind.InternalPassport, internalPassport.number, internalPassport.expirationDate)
        is PassportElementAddress -> PassportEntry(
            PassportKind.Address,
            listOf(address.city, address.streetLine1).filter { it.isNotBlank() }.joinToString(", "),
            address = address,
        )
        is PassportElementUtilityBill -> proof(PassportKind.UtilityBill, utilityBill.files.size)
        is PassportElementBankStatement -> proof(PassportKind.BankStatement, bankStatement.files.size)
        is PassportElementRentalAgreement -> proof(PassportKind.RentalAgreement, rentalAgreement.files.size)
        is PassportElementPassportRegistration -> proof(PassportKind.PassportRegistration, passportRegistration.files.size)
        is PassportElementTemporaryRegistration -> proof(PassportKind.TemporaryRegistration, temporaryRegistration.files.size)
        is PassportElementPhoneNumber -> PassportEntry(PassportKind.Phone, phoneNumber)
        is PassportElementEmailAddress -> PassportEntry(PassportKind.Email, emailAddress)
        else -> null
    }

    private fun identity(kind: PassportKind, number: String, expiry: TdDate?) =
        PassportEntry(kind, number, number = number, expiry = expiry?.format().orEmpty())

    private fun proof(kind: PassportKind, files: Int) = PassportEntry(kind, "Фото: $files")
}
