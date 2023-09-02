"""Exceptions for the API."""
import enum
from typing import Optional

from starlette.responses import JSONResponse
from starlette.status import (HTTP_400_BAD_REQUEST, HTTP_401_UNAUTHORIZED,
                              HTTP_403_FORBIDDEN, HTTP_404_NOT_FOUND,
                              HTTP_409_CONFLICT,
                              HTTP_500_INTERNAL_SERVER_ERROR,
                              HTTP_503_SERVICE_UNAVAILABLE)


class ErrorCode(enum.Enum):
    """Error codes for the API."""

    general_error = "general_error"
    not_found = "not_found"
    invalid_request = "invalid_request"
    validation_error = "validation_error"
    forbidden = "forbidden"
    authentication_error = "authentication_error"
    internal_server_error = "internal_server_error"
    service_unavailable_error = "service_unavailable_error"
    bank_account_disconnected = "bank_account_disconnected"
    in_progress = "in_progress"
    trading_level2_required = "trading_level2_required"
    resource_exists = "resource_exists"
    unknown_user_error = "unknown_user_error"
    treasury_prime_no_account = "treasury_prime_no_account"
    manage_users_and_policies_requires_most_approvals_more = (
        "manage_users_and_policies_requires_most_approvals_more"
    )
    manage_users_and_policies_requires_most_approvals_less = (
        "manage_users_and_policies_requires_most_approvals_less"
    )
    operation_request_policy_conflict = "operation_request_policy_conflict"
    active_operation_requests = "active_operation_requests"
    existing_delete_policy_request = "existing_delete_policy_request"
    policy_must_get_progressively_restrictive = (
        "policy_must_get_progressively_restrictive"
    )
    already_onboarded = "already_onboarded"


class GuardyApiException(Exception):
    """General api exception."""

    def __init__(
        self,
        status_code: int,
        error_code: ErrorCode,
        message: str,
        log_message: Optional[str] = None,
    ) -> None:
        self.status_code = status_code
        self.error_code = error_code
        self.message = message
        self.log_message = log_message

    def to_json_response(self) -> JSONResponse:
        """Parse the exception to a JSON response."""
        return JSONResponse(
            status_code=self.status_code,
            content={"error_code": self.error_code.value, "message": self.message},
        )

    def to_admin_json_response(self) -> JSONResponse:
        """
        Returns a response that will be shown to admins.
        """
        return JSONResponse(
            status_code=self.status_code,
            content={
                "error_code": self.error_code.value,
                "message": self.message,
                "log_message": self.log_message,
            },
        )

    def __str__(self) -> str:
        return (
            f"Status code: {self.status_code}. Error code: {self.error_code.value}"
            f"{f'. Log message: {self.log_message}' if self.log_message else ''}."
            f" User message: {self.message}"
        )


class InternalServerError(GuardyApiException):
    """Internal server error."""

    def __init__(self, log_message: str = "Internal server error.") -> None:
        super().__init__(
            status_code=HTTP_500_INTERNAL_SERVER_ERROR,
            error_code=ErrorCode.internal_server_error,
            message="Internal server error.",
            log_message=log_message,
        )


class ServiceUnavailable(GuardyApiException):
    """Service unavailable."""

    def __init__(self, message: str, log_message: str) -> None:
        super().__init__(
            status_code=HTTP_503_SERVICE_UNAVAILABLE,
            error_code=ErrorCode.service_unavailable_error,
            message=message,
            log_message=log_message,
        )


class Unauthorized(GuardyApiException):
    """Unauthorized."""

    def __init__(self, message: str = "Unauthorized.") -> None:
        super().__init__(
            status_code=HTTP_401_UNAUTHORIZED,
            error_code=ErrorCode.authentication_error,
            message=message,
        )


class Forbidden(GuardyApiException):
    """Forbidden."""

    def __init__(self, message: str = "Forbidden.", log_message: str = "") -> None:
        super().__init__(
            status_code=HTTP_403_FORBIDDEN,
            error_code=ErrorCode.forbidden,
            message=message,
            log_message=log_message,
        )


class InvalidRequest(GuardyApiException):
    """Invalid request."""

    def __init__(
        self,
        message: str = "Invalid request.",
        log_message: str = "",
    ) -> None:
        super().__init__(
            status_code=HTTP_400_BAD_REQUEST,
            error_code=ErrorCode.invalid_request,
            message=message,
            log_message=log_message,
        )


class NotFound(GuardyApiException):
    """Not found."""

    def __init__(
        self, message: str = "Not found.", log_message: Optional[str] = None
    ) -> None:
        super().__init__(
            status_code=HTTP_404_NOT_FOUND,
            error_code=ErrorCode.not_found,
            message=message,
            log_message=log_message,
        )


class ResourceExists(GuardyApiException):
    """Resource exists."""

    def __init__(self, message: str = "Resource Exists.") -> None:
        super().__init__(
            status_code=HTTP_409_CONFLICT,
            error_code=ErrorCode.resource_exists,
            message=message,
        )
