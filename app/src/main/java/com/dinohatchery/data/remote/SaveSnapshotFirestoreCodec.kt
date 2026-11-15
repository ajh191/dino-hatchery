package com.dinohatchery.data.remote

import com.dinohatchery.data.sync.SaveSnapshot
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/**
 * [SaveSnapshot] ↔ Firestore 문서 필드(Map) (FN-SYS-004). 순수 Kotlin 이라 단위 테스트로 왕복을 확인한다.
 *
 * 결정(D-167): JSON 문자열 한 덩어리가 아니라 Firestore 필드(지갑·아이템·알…)로 나눠 저장한다 → 콘솔에서 바로 읽히고,
 * 보안 규칙이 schemaVersion·updatedAt 형식을 확인할 수 있다. 변환은 kotlinx.serialization 의 JSON 트리를 거친다
 * → SaveSnapshot 에 필드를 더해도 여기는 고칠 필요가 없다. Firestore 는 정수를 Long 으로 돌려주므로 Int 필드도 그대로 읽힌다.
 */
object SaveSnapshotFirestoreCodec {

    fun encode(snapshot: SaveSnapshot): Map<String, Any?> {
        val tree = snapshot.toJsonElement() as JsonObject
        return tree.mapValues { (_, value) -> value.toFirestoreValue() }
    }

    /** @throws IllegalArgumentException 이 앱보다 새 형식이거나 형식이 틀렸을 때. */
    fun decode(fields: Map<String, Any?>): SaveSnapshot = SaveSnapshot.fromJsonElement(fields.toJsonElement())

    private fun JsonElement.toFirestoreValue(): Any? = when (this) {
        is JsonNull -> null
        is JsonPrimitive -> when {
            isString -> content
            booleanOrNull != null -> booleanOrNull
            longOrNull != null -> longOrNull
            else -> doubleOrNull
        }
        is JsonObject -> mapValues { (_, value) -> value.toFirestoreValue() }
        is JsonArray -> map { it.toFirestoreValue() }
    }

    private fun Any?.toJsonElement(): JsonElement = when (this) {
        null -> JsonNull
        is String -> JsonPrimitive(this)
        is Boolean -> JsonPrimitive(this)
        is Long, is Int, is Short, is Byte -> JsonPrimitive((this as Number).toLong())
        is Double, is Float -> JsonPrimitive((this as Number).toDouble())
        is Map<*, *> -> JsonObject(entries.associate { (key, value) -> key.toString() to value.toJsonElement() })
        is List<*> -> JsonArray(map { it.toJsonElement() })
        // 이 앱이 쓰지 않는 Firestore 형식(Timestamp 등)은 글자로 바꿔 둔다 → 모르는 키라면 무시된다.
        else -> JsonPrimitive(toString())
    }
}
