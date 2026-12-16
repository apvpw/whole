#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")/.."
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
cpp=app/src/main/cpp
"${CXX:-c++}" -std=c++17 -Wall -Wextra -Wpedantic -Werror -I "$cpp" \
    tests/native_tests.cpp "$cpp/balance.cpp" "$cpp/storage.cpp" -o "$work/native-tests"
"$work/native-tests"
