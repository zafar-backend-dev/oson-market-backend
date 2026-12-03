"""HTTP assertions for a disposable, authenticated WSL recovery fixture."""
import concurrent.futures
import json
import re
import urllib.error
import urllib.request
from pathlib import Path


def run(origin, inbox, archive, admin, user, password, receive_code, wait_for_resend):
    if not re.fullmatch(r"http://127\.0\.0\.1:[0-9]{1,5}", origin):
        raise ValueError("The recovery fixture must bind to IPv4 loopback")
    if origin.rsplit(":", 1)[1] in {"8410", "8411", "8430"}:
        raise ValueError("Reserved service port")
    pending = Path(inbox) / "pending"
    if pending.exists():
        raise ValueError("A fresh inbox is required")

    def post(path, body=None, token=None):
        headers = {"Accept-Language": "uz"}
        if token:
            headers["Authorization"] = "Bearer " + token
        if body is not None:
            headers["Content-Type"] = "application/json"
        request = urllib.request.Request(
            origin + "/api/admin/backups/restore" + path,
            data=None if body is None else json.dumps(body).encode(),
            headers=headers,
            method="POST",
        )
        client = urllib.request.build_opener(urllib.request.ProxyHandler({}))
        try:
            return client.open(request, timeout=15)
        except urllib.error.HTTPError as error:
            return error

    def status(path, body=None, token=None):
        with post(path, body, token) as response:
            return response.status

    def challenge():
        wait_for_resend()
        with post("/otp", token=admin) as response:
            if response.status != 202:
                raise AssertionError(f"OTP request returned HTTP {response.status}")
            identifier = json.load(response)["challengeId"]
        code = receive_code()
        if not re.fullmatch(r"[0-9]{6}", code):
            raise AssertionError("Local mail fixture did not receive a six-digit code")
        return {
            "confirmed": True, "archive": archive, "password": password,
            "otp": {"challengeId": identifier, "code": code},
        }

    def check(number, assertion):
        print(f"RESULT {number:02d} {'PASSED' if assertion else 'FAILED'}", flush=True)

    check(2, status("/otp") == 401 and status("/otp", token=user) == 403 and not pending.exists())

    valid = challenge()
    code = valid["otp"]["code"]
    invalid = {**valid, "otp": {**valid["otp"], "code": "000000" if code != "000000" else "111111"}}
    wrong_otp = status("", invalid, admin)
    wrong_password = status("", {**valid, "password": password + "-invalid"}, admin)
    check(3, 400 <= wrong_otp < 500 and wrong_password == 401 and not pending.exists())

    valid = challenge()
    accepted = status("", valid, admin)
    original = pending.read_bytes() if pending.is_file() else None
    replay = status("", valid, admin)
    check(4, accepted == 202 and replay != 202 and 400 <= replay < 500
          and original is not None and pending.read_bytes() == original)

    second = challenge()
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as executor:
        responses = list(executor.map(lambda _: status("", second, admin), range(2)))
    check(5, 409 in responses and all(400 <= value < 500 for value in responses)
          and original is not None and pending.read_bytes() == original)


if __name__ == "__main__":
    import importlib.util
    import sys

    fixture = Path(sys.argv[1]).resolve(strict=True)
    spec = importlib.util.spec_from_file_location("local_recovery_fixture", fixture)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    mail_path = Path(__file__).with_name("test-recovery-mail.py")
    mail_spec = importlib.util.spec_from_file_location("recovery_mail", mail_path)
    mail = importlib.util.module_from_spec(mail_spec)
    mail_spec.loader.exec_module(mail)
    with mail.recovery_mailbox() as (mail_origin, receive_code):
        with module.recovery_http_fixture(mail_origin) as configuration:
            run(**configuration, receive_code=receive_code)
