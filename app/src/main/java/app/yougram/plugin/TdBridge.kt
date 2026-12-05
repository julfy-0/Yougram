package app.yougram.plugin

import android.util.Base64
import app.yougram.core.i18n.tr
import app.yougram.core.telegram.getOrThrow
import dev.g000sha256.tdl.TdlClient
import dev.g000sha256.tdl.TdlResult
import org.json.JSONArray
import org.json.JSONObject
import kotlin.reflect.KClass
import kotlin.reflect.KFunction
import kotlin.reflect.KParameter
import kotlin.reflect.KType
import kotlin.reflect.full.callSuspendBy
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.full.primaryConstructor

/**
 * Универсальный мост плагинов к TDLib: любой метод `TdlClient` (все ~700) вызывается по имени с JSON-параметрами,
 * без ручных обёрток. Параметры и DTO собираются рефлексией по сигнатурам tdl-coroutines, поэтому новые методы
 * TDLib появляются у плагинов сами при обновлении библиотеки.
 *
 * Плагин: call("td_call", {"method":"getChat","params":{"chat_id":1}}). Имена методов и параметров — camelCase
 * или snake_case. Полиморфные DTO задаются полем "_type" (или "@type"): {"_type":"InputMessageText","text":{...}}.
 */
object TdBridge {
    enum class Kind { READ, SEND, WRITE, BLOCKED }

    private const val DTO_PKG = "dev.g000sha256.tdl.dto."

    private fun norm(s: String) = s.replace("_", "").lowercase()
    private fun snake(s: String) = s.replace(Regex("([A-Z])")) { "_" + it.value.lowercase() }

    private val methods: Map<String, KFunction<*>> by lazy {
        TdlClient::class.memberFunctions
            .filter { it.isSuspend && it.returnType.classifier == TdlResult::class }
            .associateBy { norm(it.name) }
    }

    /** Подстроки (в нижнем регистре), делающие метод недоступным плагинам: вход, аккаунт, пароли, платежи, подарки, отладка. */
    private val BLOCKED_CONTAINS = listOf(
        "authentication", "tdlibparameters", "password", "phonenumber", "deleteaccount", "logout", "destroy",
        "terminate", "payment", "transfer", "withdraw", "purchase", "refund", "sendgift", "buygift", "upgradegift",
        "sellgift", "setoption", "customrequest", "customquery", "sessionwebauth", "recoveryemail", "setlog", "addlog",
    )
    private val BLOCKED_PREFIX = listOf("test")
    private val READ_PREFIX = listOf(
        "get", "search", "load", "preload", "check", "is", "can", "fetch", "view", "open", "close", "download",
        "translate", "recognize", "parse", "validate", "estimate",
    )
    private val SEND_PREFIX = listOf("send", "forward", "resend", "share", "poststory")

    fun kindOf(name: String): Kind {
        val n = norm(name)
        require(methods.containsKey(n)) { tr("Неизвестный метод TDLib: {0}", name) }
        if (n == "close" || BLOCKED_PREFIX.any(n::startsWith) || BLOCKED_CONTAINS.any(n::contains)) return Kind.BLOCKED
        return when {
            SEND_PREFIX.any(n::startsWith) -> Kind.SEND
            READ_PREFIX.any(n::startsWith) -> Kind.READ
            else -> Kind.WRITE
        }
    }

    fun permission(kind: Kind): String = when (kind) {
        Kind.READ -> PluginPermission.CHAT_READ
        Kind.SEND -> PluginPermission.CHAT_SEND
        Kind.WRITE -> PluginPermission.CHAT_MODIFY
        Kind.BLOCKED -> error("blocked")
    }

    /** Все доступные плагинам методы: имя и класс (read / send / write). */
    fun list(): List<Map<String, String>> = methods.values
        .map { it.name to kindOf(it.name) }
        .filter { it.second != Kind.BLOCKED }
        .sortedBy { it.first }
        .map { mapOf("name" to it.first, "kind" to it.second.name.lowercase()) }

    fun describe(name: String): Map<String, Any?> {
        val f = methods[norm(name)] ?: error(tr("Неизвестный метод TDLib: {0}", name))
        val kind = kindOf(f.name)
        return mapOf(
            "name" to f.name,
            "kind" to kind.name.lowercase(),
            "permission" to if (kind == Kind.BLOCKED) null else permission(kind),
            "params" to f.parameters.filter { it.kind == KParameter.Kind.VALUE }.map {
                mapOf("name" to it.name, "type" to it.type.toString(), "optional" to (it.isOptional || it.type.isMarkedNullable))
            },
        )
    }

    suspend fun call(client: TdlClient, name: String, args: JSONObject): Any? {
        val f = methods[norm(name)] ?: error(tr("Неизвестный метод TDLib: {0}", name))
        val map = HashMap<KParameter, Any?>()
        for (p in f.parameters) {
            if (p.kind == KParameter.Kind.INSTANCE) {
                map[p] = client
                continue
            }
            val key = p.name ?: continue
            put(map, p, args, key, "${f.name}.$key")
        }
        val result = f.callSuspendBy(map) as TdlResult<*>
        return TdObjectMapper.toMap(result.getOrThrow())
    }

    private fun put(out: MutableMap<KParameter, Any?>, p: KParameter, o: JSONObject, key: String, path: String) {
        val k = if (o.has(key)) key else snake(key)
        when {
            o.has(k) -> out[p] = conv(o.get(k), p.type, path)
            p.isOptional -> Unit
            p.type.isMarkedNullable -> out[p] = null
            else -> throw IllegalArgumentException(tr("Не хватает параметра {0}", path))
        }
    }

    private fun conv(v: Any?, t: KType, path: String): Any? {
        if (v == null || v == JSONObject.NULL) {
            require(t.isMarkedNullable) { "$path: null" }
            return null
        }
        val k = t.classifier as? KClass<*> ?: throw IllegalArgumentException("$path: ${t}")
        return when {
            k == Long::class -> (v as? Number)?.toLong() ?: v.toString().toLong()
            k == Int::class -> (v as? Number)?.toInt() ?: v.toString().toInt()
            k == Short::class -> ((v as? Number)?.toInt() ?: v.toString().toInt()).toShort()
            k == Byte::class -> ((v as? Number)?.toInt() ?: v.toString().toInt()).toByte()
            k == Double::class -> (v as? Number)?.toDouble() ?: v.toString().toDouble()
            k == Float::class -> (v as? Number)?.toFloat() ?: v.toString().toFloat()
            k == Boolean::class -> v as? Boolean ?: v.toString().toBooleanStrict()
            k == String::class -> v.toString()
            k == ByteArray::class -> Base64.decode(v.toString(), Base64.DEFAULT)
            k == List::class -> {
                val arr = v as? JSONArray ?: throw IllegalArgumentException("$path: ожидается массив")
                val et = t.arguments.first().type ?: throw IllegalArgumentException("$path: тип элемента")
                List(arr.length()) { conv(arr.get(it), et, "$path[$it]") }
            }
            k.java.isEnum -> k.java.enumConstants.first { (it as Enum<*>).name.equals(v.toString(), true) }
            else -> obj(v as? JSONObject ?: throw IllegalArgumentException("$path: ожидается объект"), k, path)
        }
    }

    private fun obj(o: JSONObject, base: KClass<*>, path: String): Any? {
        val typeName = o.optString("_type").ifEmpty { o.optString("@type") }
        val target = if (base.isSealed || base.isAbstract || base.java.isInterface) resolve(typeName, base, path) else base
        target.objectInstance?.let { return it }
        val ctor = target.primaryConstructor ?: throw IllegalArgumentException("$path: ${target.simpleName}")
        val map = HashMap<KParameter, Any?>()
        for (p in ctor.parameters) {
            val key = p.name ?: continue
            put(map, p, o, key, "$path.$key")
        }
        return ctor.callBy(map)
    }

    private fun resolve(typeName: String, base: KClass<*>, path: String): KClass<*> {
        require(typeName.isNotEmpty()) { tr("{0}: нужен _type (подкласс {1})", path, base.simpleName) }
        val cap = typeName.replaceFirstChar { it.uppercase() }
        for (n in listOf(cap, "Message$cap")) {
            val c = runCatching { Class.forName(DTO_PKG + n).kotlin }.getOrNull() ?: continue
            if (base.java.isAssignableFrom(c.java)) return c
        }
        throw IllegalArgumentException(tr("{0}: неизвестный _type {1}", path, typeName))
    }
}