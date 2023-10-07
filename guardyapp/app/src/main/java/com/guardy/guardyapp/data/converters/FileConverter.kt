package com.guardy.guardyapp.data.converters

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.guardy.guardyapp.model.FileData

class FileConverter {

    @TypeConverter
    fun fromFileList(files: List<FileData>?): String? {
        if (files == null) {
            return null
        }
        val gson = Gson()
        val type = object : TypeToken<List<FileData>>() {}.type
        return gson.toJson(files, type)
    }

    @TypeConverter
    fun toFileList(filesString: String?): List<FileData>? {
        if (filesString == null) {
            return null
        }
        val gson = Gson()
        val type = object : TypeToken<List<FileData>>() {}.type
        return gson.fromJson(filesString, type)
    }
}