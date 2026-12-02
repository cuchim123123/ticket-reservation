"""Validate captured live responses against the existing OpenAPI contract."""
import json
import re
import sys
from pathlib import Path
from jsonschema import Draft202012Validator, RefResolver, FormatChecker
root = Path(__file__).resolve().parents[2]
spec = json.loads((root / "docs/06-implementation/openapi.json").read_text(encoding="utf-8"))
capture = json.loads((root / "frontend/test-results/http-contract-capture.json").read_text(encoding="utf-8"))
resolver = RefResolver.from_schema(spec)
errors = []
covered = set()
for exchange in capture:
    matches = [(path, methods[exchange["method"]]) for path, methods in spec["paths"].items()
               if exchange["method"] in methods and re.fullmatch(re.sub(r"\{[^}]+}", r"[^/]+", path), exchange["path"])]
    if len(matches) != 1:
        errors.append(f"Unmapped response {exchange['method']} {exchange['path']}")
        continue
    path, operation = matches[0]
    covered.add(operation["operationId"])
    response = operation["responses"].get(str(exchange["status"]))
    if response is None:
        errors.append(f"{operation['operationId']} undocumented status {exchange['status']}")
        continue
    if "$ref" in response:
        response = resolver.resolve(response["$ref"])[1]
    schema = response.get("content", {}).get("application/json", {}).get("schema")
    if schema:
        validator = Draft202012Validator(schema, resolver=resolver, format_checker=FormatChecker())
        for error in validator.iter_errors(exchange["body"]):
            errors.append(f"{operation['operationId']} {exchange['status']} at {list(error.absolute_path)}: {error.validator}")
    elif exchange.get("contentType") == "text/event-stream" and "text/event-stream" in response.get("content", {}):
        if not isinstance(exchange["body"], str) or "data:" not in exchange["body"]:
            errors.append(f"{operation['operationId']} expected an SSE event")
    elif exchange.get("contentType") in response.get("content", {}):
        if not isinstance(exchange.get("byteLength"), int) or not 0 < exchange["byteLength"] <= 4194304:
            errors.append(f"{operation['operationId']} invalid binary response length")
    elif response.get("content") or exchange["body"] is not None:
        errors.append(f"{operation['operationId']} expected empty response")
print(f"Validated {len(capture)} captured responses covering {len(covered)} operations.")
expected = {operation["operationId"] for methods in spec["paths"].values() for operation in methods.values()}
if covered != expected:
    errors.append("Missing operation coverage: " + ", ".join(sorted(expected - covered)))
for error in errors:
    print(error)
if errors:
    sys.exit(1)
