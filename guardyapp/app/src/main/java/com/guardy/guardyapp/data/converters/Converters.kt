package com.guardy.guardyapp.data.converters

import androidx.room.TypeConverter
import com.guardy.guardyapp.model.FileMetaData
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val mapType = Types.newParameterizedType(Map::class.java, String::class.java, String::class.java)

    @TypeConverter
    fun fromStringList(value: List<String>?): String? {
        return value?.joinToString(",")
    }

    @TypeConverter
    fun toStringList(value: String?): List<String>? {
        return value?.split(",")?.map { it.trim() }
    }

    @TypeConverter
    fun fromMapToString(map: Map<String, String>): String {
        return moshi.adapter<Map<String, String>>(mapType).toJson(map)
    }

    @TypeConverter
    fun fromStringToMap(value: String): Map<String, String> {
        return moshi.adapter<Map<String, String>>(mapType).fromJson(value) ?: mapOf()
    }


    @TypeConverter
    fun fromFileMetaData(fileMetaData: FileMetaData?): String? {
        val adapter = moshi.adapter(FileMetaData::class.java)
        return adapter.toJson(fileMetaData)
    }

    @TypeConverter
    fun toFileMetaData(fileMetaDataString: String?): FileMetaData? {
        val adapter = moshi.adapter(FileMetaData::class.java)
        return fileMetaDataString?.let { adapter.fromJson(it) }
    }

}
