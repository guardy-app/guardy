package com.guardy.guardyapp.data

sealed class GuardyTransactionResult<out T> {
    data class Success<out T>(val data: T) : GuardyTransactionResult<T>()
    data class Error(val exception: Exception) : GuardyTransactionResult<Nothing>()
    data class UserError(val reason: String) : GuardyTransactionResult<Nothing>()
    object Loading : GuardyTransactionResult<Nothing>()

}