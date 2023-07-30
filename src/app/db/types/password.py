from typing import Optional, Union

import bcrypt
from sqlalchemy import Text, TypeDecorator
from sqlalchemy.engine import Dialect
from sqlalchemy.ext.mutable import Mutable


class PasswordHash(Mutable):
    def __init__(self, hash_: bytes, rounds: Optional[int] = None) -> None:
        assert len(hash_) == 60, "bcrypt hash should be 60 chars."
        assert hash_.count(b"$"), 'bcrypt hash should have 3x "$".'
        self.hash = str(hash_.decode("utf-8"))
        self.rounds = int(self.hash.split("$")[2])
        self.desired_rounds = rounds or self.rounds

    def __eq__(self, candidate: object) -> bool:
        """Hashes the candidate string and compares it to the stored hash.

        If the current and desired number of rounds differ, the password is
        re-hashed with the desired number of rounds and updated with the results.
        This will also mark the object as having changed (and thus need updating).
        """
        if isinstance(candidate, str):
            if isinstance(candidate, str):
                candidate = candidate.encode("utf8")
            if self.hash == bcrypt.hashpw(candidate, self.hash.encode("utf8")).decode(
                "utf-8"
            ):
                if self.rounds < self.desired_rounds:
                    self._rehash(candidate)
                return True
        return False

    def __repr__(self) -> str:
        """Simple object representation."""
        return "<{}>".format(type(self).__name__)

    @classmethod
    def coerce(cls, key, value):
        """Ensure that loaded values are PasswordHashes."""
        if isinstance(value, PasswordHash):
            return value
        return super(PasswordHash, cls).coerce(key, value)

    @classmethod
    def new(cls, password: str, rounds: int) -> "PasswordHash":
        """Returns a new PasswordHash object for the given password and rounds."""
        return cls(cls._new(password.encode("utf8"), rounds))

    @staticmethod
    def _new(password: bytes, rounds: int) -> bytes:
        """Returns a new bcrypt hash for the given password and rounds."""
        return bcrypt.hashpw(password, bcrypt.gensalt(rounds))

    def _rehash(self, password: bytes) -> None:
        """Recreates the internal hash and marks the object as changed."""
        self.hash = str(self._new(password, self.desired_rounds).decode("utf-8"))
        self.rounds = self.desired_rounds
        self.changed()


class Password(TypeDecorator):
    """Allows storing and retrieving password hashes using PasswordHash."""

    impl = Text
    cache_ok = True

    def __init__(self, rounds: int = 12, **kwds):
        self.rounds = rounds
        super(Password, self).__init__(**kwds)

    def process_bind_param(self, value: str, dialect: Dialect) -> str:
        """Ensure the value is a PasswordHash and then return its hash."""
        return self._convert(value).hash

    def process_result_value(self, value: str, dialect: Dialect) -> PasswordHash:
        """Convert the hash to a PasswordHash, if it's non-NULL."""
        if value is not None:
            return PasswordHash(value.encode("utf-8"), rounds=self.rounds)

    def validator(self, password: Union[str, PasswordHash]) -> PasswordHash:
        """Provides a validator/converter for @validates usage."""
        return self._convert(password)

    def _convert(self, value: Union[str, PasswordHash]) -> PasswordHash:
        """Returns a PasswordHash from the given string.

        PasswordHash instances or None values will return unchanged.
        Strings will be hashed and the resulting PasswordHash returned.
        Any other input will result in a TypeError.
        """
        if isinstance(value, PasswordHash):
            return value
        elif isinstance(value, str):
            return PasswordHash.new(value, self.rounds)
        elif value is not None:
            raise TypeError("Cannot convert {} to a PasswordHash".format(type(value)))
