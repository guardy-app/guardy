package com.guardy.guardyapp.model

data class FileData(
    val fileName: String,
    val fileBytesBase64: String,
    val metadata: FileMetaData? = null,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as FileData

        if (fileName != other.fileName) return false
        if (fileBytesBase64 != other.fileBytesBase64) return false

        return true
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + fileBytesBase64.hashCode()
        return result
    }

    override fun toString(): String {
        return "FileData(fileName='$fileName', metadata=$metadata)"
    }
}




data class FileMetaData(
    val timestamp: Long?,
    val type: String?,
    val size: String?,
    val latitude: Double?,
    val longitude: Double?,
    )