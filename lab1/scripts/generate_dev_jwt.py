#!/usr/bin/env python3

import base64, json, sys, time
from pathlib import Path

import jwt
from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import rsa

ROOT = Path(__file__).resolve().parent.parent
PRIVATE_KEY = ROOT / "scripts" / "dev-private-key.pem"
JWKS = ROOT / "wiremock" / "__files" / "jwks.json"
KID = "lab1-dev-key"
SCOPE = " ".join(a for a in sys.argv[1:] if not a.startswith("--")) or "api.read api.write"


def b64url(number: int) -> str:
    raw = number.to_bytes((number.bit_length() + 7) // 8, "big")
    return base64.urlsafe_b64encode(raw).rstrip(b"=").decode()


def load_or_create_key(force_new: bool):
    if PRIVATE_KEY.exists() and not force_new:
        return serialization.load_pem_private_key(PRIVATE_KEY.read_bytes(), password=None)
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    PRIVATE_KEY.write_bytes(key.private_bytes(
        serialization.Encoding.PEM,
        serialization.PrivateFormat.PKCS8,
        serialization.NoEncryption()))
    return key


def write_jwks(key):
    numbers = key.public_key().public_numbers()
    JWKS.write_text(json.dumps({"keys": [{
        "kty": "RSA", "use": "sig", "alg": "RS256", "kid": KID,
        "n": b64url(numbers.n), "e": b64url(numbers.e),
    }]}, indent=2))


def main():
    key = load_or_create_key("--new-keys" in sys.argv)
    write_jwks(key)
    now = int(time.time())
    token = jwt.encode(
        {"sub": "dev-user", "iss": "http://localhost:8089", "scope": SCOPE, "iat": now, "exp": now + 24 * 3600},
        key, algorithm="RS256", headers={"kid": KID})
    print(token)


if __name__ == "__main__":
    main()
