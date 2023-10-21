import uuid
from random import randint

from fastapi import Depends, HTTPException, status
from sqlalchemy.exc import IntegrityError
from sqlalchemy.orm import Session

from api.dependencies.auth import get_current_user
from api.dependencies.db import get_db
from api.router import get_api_router
from common.exceptions import Forbidden, NotFound, ResourceExists
from common.notifications.email import send_email, sendEmail
from db.models.friendship import Friendship
from db.models.password_reset_request import (PasswordResetRequest,
                                              PasswordResetRequestStatus)
from db.models.user import User

from .types import (PasswordResRequest, PublicKeyData, UpdatePasswordRequest,
                    UserCreate, UserResponse)

router = get_api_router()


@router.get("/", response_model=UserResponse)
async def get_user(
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> UserResponse:
    """Get a specific User"""
    user = User.get_by_id(id=auth_user.id, session=db_session)
    if not user:
        raise NotFound()
    if user.id != auth_user.id:
        raise Forbidden()
    return UserResponse.from_orm(user)


@router.post("/", response_model=UserResponse)
async def create_user(
    user: UserCreate, db_session: Session = Depends(get_db)
) -> UserResponse:
    """Generate a new user"""
    try:
        print(f"Received user: {user}")  # TODO: remove this. Only for debugging

        db_user = User(
            email=user.email,
            password=user.password,
            first_name=user.first_name,
            last_name=user.last_name,
            born_date=user.born_date,
        )
        db_session.add(db_user)

        db_session.commit()
        return UserResponse.from_orm(db_user)
    except IntegrityError:
        raise ResourceExists()


@router.put("/public-key", response_model=PublicKeyData)
async def setup_user_public_key(
    request: PublicKeyData,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> PublicKeyData:
    """Set up public key"""

    try:
        auth_user.public_key = request.public_key
        db_session.add(auth_user)
        db_session.commit()

        return PublicKeyData(public_key=auth_user.public_key)
    except Exception as e:
        print(e)
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(e))


@router.post("/password-reset", response_model=None)
async def create_password_reset_request(
    req: PasswordResRequest,
    db_session: Session = Depends(get_db),
) -> None:
    user = User.get_by_email(email=req.email, session=db_session)
    if not user:
        raise NotFound()
    pwd_rec_req = PasswordResetRequest.get_pending_by_user_id(
        user_id=user.id, session=db_session
    )
    if pwd_rec_req:
        if not pwd_rec_req.is_expired:
            raise ResourceExists()
        db_session.delete(pwd_rec_req)

    pwd_rec_req = PasswordResetRequest(
        user_id=user.id,
        code=randint(100000, 999999),
        status=PasswordResetRequestStatus.PENDING,
    )
    db_session.add(pwd_rec_req)
    db_session.commit()
    sendEmail(
        recepientsMailList=[user.email],
        subject="Password reset request",
        html_body=f"""
            <p>
                Here is the code to update your password:
            </p>
            <p>
                {pwd_rec_req.code}
            </p>
        """,
    )


@router.put("/password-reset", response_model=None)
async def update_password(
    req: UpdatePasswordRequest,
    db_session: Session = Depends(get_db),
) -> None:
    user = User.get_by_email(email=req.email, session=db_session)
    if not user:
        raise NotFound()
    pwd_res_req = PasswordResetRequest.get_pending_by_user_id(
        user_id=user.id, session=db_session
    )
    if not pwd_res_req:
        raise NotFound()
    if req.code != pwd_res_req.code:
        raise Forbidden()
    if pwd_res_req.is_expired:
        raise Forbidden()

    user.password = req.new_password
    pwd_res_req.status = PasswordResetRequestStatus.ACCEPTED
    db_session.commit()
    sendEmail(
        recepientsMailList=[user.email],
        subject="Password updated",
        html_body=f"""
                    <p>
                        Your password has been updated.
                    </p>
                """,
    )


@router.get("/public-key/{user_id}", response_model=PublicKeyData)
async def get_user_public_key_by_id(
    user_id: uuid.UUID,
    auth_user: User = Depends(get_current_user),
    db_session: Session = Depends(get_db),
) -> PublicKeyData:
    """Get the public key of a user by their ID"""

    try:
        user = db_session.query(User).filter(User.id == user_id).first()

        # Ensure both users are friends
        existing_friend_ship = Friendship.get_by_user_id_and_friend_id(
            user_id=auth_user.id, friend_id=user_id, session=db_session
        )
        if not existing_friend_ship:
            raise HTTPException(
                status_code=status.HTTP_403_FORBIDDEN,
                detail="You are not friends with this user",
            )

        # Fetch the public key
        public_key = user.public_key

        if not public_key:
            raise HTTPException(
                status_code=status.HTTP_404_NOT_FOUND, detail="Public key not found"
            )

        return PublicKeyData(public_key=public_key)

    except HTTPException as http_exc:
        raise HTTPException(status_code=http_exc.status_code, detail=http_exc.detail)
    except Exception as e:
        raise HTTPException(status_code=status.HTTP_400_BAD_REQUEST, detail=str(e))
