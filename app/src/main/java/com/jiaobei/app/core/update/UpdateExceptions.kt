package com.jiaobei.app.core.update

open class UpdateException(message: String, cause: Throwable? = null) : Exception(message, cause)

class UpdateParseException(message: String) : UpdateException(message)

class UpdateHttpException(message: String, cause: Throwable? = null) : UpdateException(message, cause)

class HttpStatusException(
    val statusCode: Int,
    val responseBody: String?,
    message: String,
) : UpdateException(message)

class ChecksumMismatchException(message: String) : UpdateException(message)

class UpdateCancelledException : UpdateException("已取消更新下载")