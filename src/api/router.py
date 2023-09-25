"""This module defines the API router for the FastAPI application."""
import os
import sys
import traceback
from typing import Any, Callable, Dict, Optional

from fastapi import FastAPI, Request, Response
from fastapi.exceptions import RequestValidationError
from fastapi.routing import APIRoute, APIRouter
from starlette.responses import JSONResponse

from common.exceptions import GuardyApiException, InvalidRequest


class LoggingRouteClass(APIRoute):
    """Custom APIRoute class to add logging to the API routes."""

    def get_route_handler(self) -> Callable:
        original_route_handler = super().get_route_handler()

        async def custom_route_handler(request: Request) -> Response:
            if "PYTEST_CURRENT_TEST" in os.environ:
                api_key_id = "test_api_key_id"
                client_ip = "test_client_ip"
                user_agent = "test_user_agent"
                referer_header: Optional[str] = "test_referer_header"
            else:
                corr_id = request.headers.get(
                    "x-correlation-id",
                    request.scope.get("aws.event", {})
                    .get("requestContext", {})
                    .get("requestId", None),
                )
                # logger.set_correlation_id(corr_id)

                identity = (
                    request.scope.get("aws.event", {})
                    .get("requestContext", {})
                    .get("identity", {})
                )
                client_ip = identity.get("sourceIp")
                user_agent = identity.get(
                    "userAgent", request.headers.get("user-agent")
                )
                referer_header = request.headers.get("referer")
                api_key_id = identity.get("apiKeyId")

            # define the response log attributes
            log_msg_json: Dict[str, Any] = {
                "authentication": {"method": "api_key", "key_id": api_key_id},
                "log_type": "response",
                "request": {
                    "route": self.path,
                },
                "network.client.ip": client_ip,
                "http": {
                    "method": request.method,
                    "useragent": user_agent,
                    "url": request.url._url,  # pylint: disable=protected-access
                    "referer": referer_header,
                },
            }
            try:
                response = await original_route_handler(request)
                log_msg_json.update(
                    {
                        "http.status": response.status_code,
                        "http.length": response.headers["content-length"],
                    }
                )
                # logger.info(f"Response Sent for {self.path}", extra=log_msg_json)
                print(f"Response Sent for {self.path}: ", log_msg_json)
                return response
            except Exception as exc:
                if isinstance(exc, GuardyApiException):
                    return exc.to_admin_json_response()
                elif isinstance(exc, RequestValidationError):
                    print(traceback.format_exc())
                    error = exc.errors()[0]

                    invalid_request = InvalidRequest(
                        message=f"{error['loc'][-1]}: {error['msg']}"
                    )
                    return invalid_request.to_json_response()
                else:
                    log_msg_json.update(
                        {
                            "error.message": f"Unhandled exception for api path: {self.path}",
                            "http.status_code": 500,
                        }
                    )
                    # logger.exception(exc, extra=log_msg_json)
                    print(traceback.format_exc())
                    return JSONResponse(
                        content="Upsi dupsi, something went wrong. Guardy is on it!",
                        status_code=500,
                    )

        return custom_route_handler


def get_api_router(**kwargs: Any) -> APIRouter:
    if "pytest" in sys.argv[0]:
        return APIRouter(**kwargs)
    else:
        return APIRouter(route_class=LoggingRouteClass, **kwargs)


def register_routes(app: FastAPI) -> None:
    from api.app.alarms.controller import router as alarms_router
    from api.app.firebase_fcm.controller import router as firebase_token_router
    from api.app.friends.controller import router as friends_router
    from api.app.friendship_requests.controller import \
        router as friendship_requests_router
    from api.app.login.controller import router as login_router
    from api.app.positions.controller import router as positions_router
    from api.app.routines.controller import router as routines_router
    from api.app.users.controller import router as users_router

    routes = [
        # users_router,
        ("/users", users_router),
        ("/firebase_token", firebase_token_router),
        ("/login", login_router),
        ("/routines", routines_router),
        ("/alarms", alarms_router),
        ("/friendship-requests", friendship_requests_router),
        ("/friends", friends_router),
        ("/positions", positions_router),
    ]

    for route in routes:
        app.include_router(
            route[1],
            prefix=route[0],
        )
