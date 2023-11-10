package com.guardy.guardyapp.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey


// TODO: As we do not delete this entity after the alarm is canceled, this is always going to grow
//  Should not be an immediate problem as we in theory not many files would be sent, but we should consider
//  deleting the files after a while/when the alarm is canceled

@Entity(tableName = "file_data")
data class FileData(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "alarm_id") val alarmId: String? = null,
    @ColumnInfo(name = "file_bytes_base64") val fileBytesBase64: String,
    @ColumnInfo(name = "metadata") val metadata: FileMetaData? = null,
    @ColumnInfo(name = "file_data_crud") val fileDataCRUD: FileDataCRUD = FileDataCRUD.CREATE,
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

enum class FileDataCRUD {
    CREATE, UPDATE, DELETE
}


data class FileMetaData(
    val timestamp: Long?,
    val type: String?,
    val size: String?,
    val latitude: Double?,
    val longitude: Double?,
)