package com.guardy.guardyapp.data.converters

import android.util.Base64
import android.util.Log
import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class FileConverter {

    @TypeConverter
    fun fromFileList(files: List<ByteArray>?): String? {
        Log.d("FileConverter", "fromFileList: files: $files")
        if (files == null) {
            Log.d("FileConverter", "fromFileList: files is null")
            return null
        }
        val base64EncodedList = files.map { Base64.encodeToString(it, Base64.DEFAULT) }
        val gson = Gson()
        val type = object : TypeToken<List<String>>() {}.type
        val json = gson.toJson(base64EncodedList, type)
        Log.d("FileConverter", "fromFileList: json: $json")

        return json
    }

    @TypeConverter
    fun toFileList(filesString: String?): List<ByteArray>? {
        if (filesString == null) {
            Log.d("FileConverter", "toFileList: filesString is null")
            return null
        }
        val gson = Gson()
        val type = object : TypeToken<List<String>>() {}.type
        val base64EncodedList: List<String> = gson.fromJson(filesString, type)
        Log.d("FileConverter", "toFileList: base64EncodedList: $base64EncodedList")

        val byteArrayList = base64EncodedList.map { Base64.decode(it, Base64.DEFAULT) }
        Log.d("FileConverter", "toFileList: byteArrayList: $byteArrayList")

        return byteArrayList
    }
}