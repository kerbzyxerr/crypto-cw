#pragma once

#include "cipher.hpp"

class Magenta final : public Cipher {
    using Half = std::array<Byte, 8>;
    std::vector<Half> round_keys_;

    static Block transform(Block block);
    static Half round_function(const Block& input);
    static Block swap_halves(Block block);

public:
    explicit Magenta(std::span<const Byte> key);
    Block encrypt(Block block) const override;
    Block decrypt(Block block) const override;
};
