#pragma once

#include "crypto/cipher.hpp"
#include <string>
#include <string_view>

void random_fill(std::span<Byte> bytes);
bool equal_bytes(std::span<const Byte> a, std::span<const Byte> b);
std::string hex(std::span<const Byte> bytes);
Bytes unhex(std::string_view input);
