package com.dinohatchery.data.local.db

import androidx.room.TypeConverter
import kotlinx.serialization.json.Json

/**
 * Room TypeConverter.
 * 결정: List<String> 은 구분자 충돌이 없도록 JSON 배열 문자열로 저장한다.
 * enum 은 Room 기본 변환(이름 TEXT)을 그대로 쓴다. 그래서 저장된 enum 상수 이름은 바꾸면 안 된다.
 */
class Converters {
    @TypeConverter
    fun fromStringList(value: List<String>): String = Json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> = Json.decodeFromString(value)
}
