package com.guardy.guardyapp.model

data class FileData(
    val fileName: String,
    val fileBytesBase64: String,
    val metadata: FileMetaData? = null,
){
    override fun toString(): String {
        return "FileData(fileName='$fileName, metadata=$metadata)"
    }
}



data class FileMetaData(
    val timestamp: Long?,
    val type: String?,
    val size: String?,
    val latitude: Double?,
    val longitude: Double?,
    )