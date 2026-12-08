#pragma once

#include <array>
#include <cstdint>
#include <span>
#include <vector>

using Byte = std::uint8_t;
using Bytes = std::vector<Byte>;
using Block = std::array<Byte, 16>;

void check_key(std::span<const Byte> key);

class Cipher {
public:
    virtual Block encrypt(Block block) const = 0;
    virtual Block decrypt(Block block) const = 0;
    virtual ~Cipher() = default;
};
