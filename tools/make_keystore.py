#!/usr/bin/env python3
"""Create the StrokeTally Android upload keystore (PKCS#12, RSA 2048, alias "golfscorecard").

The password is never typed or printed: it is read from the environment variable
GOLFSCORECARD_KEYSTORE_PASSWORD (a vault named secret available to shell commands).

Output: downloads/golfscorecard-upload.p12
Then store a backup in the vault:
  base64 -w0 downloads/golfscorecard-upload.p12 | vault add-secret GOLFSCORECARD_KEYSTORE_BASE64 --label 'StrokeTally upload keystore (base64)'

Also self-verifies: re-reads the .p12 with the same password and prints alias / validity only.
"""
import datetime
import os

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import rsa
from cryptography.hazmat.primitives.serialization import pkcs12
from cryptography.x509.oid import NameOID

ALIAS = "golfscorecard"


def main():
    pwd = os.environ["GOLFSCORECARD_KEYSTORE_PASSWORD"].encode("utf-8")
    key = rsa.generate_private_key(public_exponent=65537, key_size=2048)
    subject = issuer = x509.Name([
        x509.NameAttribute(NameOID.COMMON_NAME, "Alex Hosung Na"),
        x509.NameAttribute(NameOID.ORGANIZATION_NAME, "Hosung Na"),
        x509.NameAttribute(NameOID.LOCALITY_NAME, "Los Angeles"),
        x509.NameAttribute(NameOID.STATE_OR_PROVINCE_NAME, "California"),
        x509.NameAttribute(NameOID.COUNTRY_NAME, "US"),
    ])
    now = datetime.datetime.utcnow()
    cert = (
        x509.CertificateBuilder()
        .subject_name(subject)
        .issuer_name(issuer)
        .public_key(key.public_key())
        .serial_number(x509.random_serial_number())
        .not_valid_before(now - datetime.timedelta(days=1))
        .not_valid_after(now + datetime.timedelta(days=10000))
        .add_extension(x509.BasicConstraints(ca=False, path_length=None), critical=True)
        .sign(key, hashes.SHA256())
    )
    data = pkcs12.serialize_key_and_certificates(
        name=ALIAS.encode("utf-8"),
        key=key,
        cert=cert,
        cas=None,
        encryption_algorithm=serialization.BestAvailableEncryption(pwd),
    )
    ws = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    out = os.path.join(ws, "downloads", "golfscorecard-upload.p12")
    with open(out, "wb") as f:
        f.write(data)

    # Self-verify: load it back with the same password (no secret printed).
    k, c, _ = pkcs12.load_key_and_certificates(data, pwd)
    valid_until = c.not_valid_after_utc.date() if hasattr(c, "not_valid_after_utc") else c.not_valid_after.date()
    print(f"wrote {out} ({len(data)} bytes); alias {ALIAS}; key RSA {k.key_size}; valid until {valid_until}; verify OK")


if __name__ == "__main__":
    main()
