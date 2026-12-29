package me.rerere.rikkahub.web

import io.ktor.http.HttpStatusCode

sealed class ApiException(
    override val message: String,
    val status: HttpStatusCode,
) : RuntimeException(message)

class BadRequestException(message: String) : ApiException(message, HttpStatusCode.BadRequest)
class NotFoundException(message: String) : ApiException(message, HttpStatusCode.NotFound)
class UnauthorizedException(message: String) : ApiException(message, HttpStatusCode.Unauthorized)
class ForbiddenException(message: String) : ApiException(message, HttpStatusCode.Forbidden)

class UploadBusyException : ApiException("Two uploads are active. Try again when one finishes.", HttpStatusCode.ServiceUnavailable)
class UploadStorageException : ApiException("Not enough free storage. Free space before retrying.", HttpStatusCode(507, "Insufficient Storage"))
class UploadSizeException : ApiException("Legacy multipart upload limit exceeded. Use the single-file upload route.", HttpStatusCode(413, "Payload Too Large"))
class UploadIdleException : ApiException("No upload data arrived for two minutes. Retry the upload.", HttpStatusCode.RequestTimeout)
