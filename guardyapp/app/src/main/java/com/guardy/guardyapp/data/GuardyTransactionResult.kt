package com.guardy.guardyapp.data

sealed class GuardyTransactionResult<out T> {
    data class Success<out T>(val data: T) : GuardyTransactionResult<T>()
    data class Error(val exception: Exception) : GuardyTransactionResult<Nothing>()
    object Loading : GuardyTransactionResult<Nothing>()

}