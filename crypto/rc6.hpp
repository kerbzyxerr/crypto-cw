#pragma once

#include "cipher.hpp"

class RC6 final : public Cipher {
    static constexpr int rounds = 20;
    using Word = std::uint32_t;
    using Words = std::array<Word, 4>;
    std::array<Word, 2 * rounds + 4> subkeys_{};

    static Words unpack(const Block& block);
    static Block pack(const Words& words);
    static Word mix(Word value);

public:
    explicit RC6(std::span<const Byte> key);
    Block encrypt(Block block) const override;
    Block decrypt(Block block) const override;
};
