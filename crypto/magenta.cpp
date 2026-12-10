#include "magenta.hpp"
#include <algorithm>

namespace {

// f(x) = alpha^x in GF(256), with f(255) = 0.
constexpr auto f = [] {
    std::array<Byte, 256> table{};
    unsigned value = 1;
    for (std::size_t i = 0; i < 255; ++i) {
        table[i] = static_cast<Byte>(value);
        value <<= 1;
        if (value & 0x100)
            value ^= 0x165;
    }
    return table;
}();

} // namespace

Block Magenta::transform(Block block) {
    for (int level = 0; level < 4; ++level) {
        Block next{};
        for (std::size_t i = 0; i < 8; ++i) {
            const Byte x = block[i], y = block[i + 8];
            next[2 * i] = f[x ^ f[y]];
            next[2 * i + 1] = f[y ^ f[x]];
        }
        block = next;
    }
    return block;
}

Magenta::Half Magenta::round_function(const Block& input) {
    Block state = transform(input);
    for (int pass = 1; pass < 3; ++pass) {
        Block mixed = input;
        for (std::size_t i = 0; i < 8; ++i) {
            mixed[i] ^= state[2 * i];
            mixed[i + 8] ^= state[2 * i + 1];
        }
        state = transform(mixed);
    }
    Half even{};
    for (std::size_t i = 0; i < 8; ++i)
        even[i] = state[2 * i];
    return even;
}

Block Magenta::swap_halves(Block block) {
    std::rotate(block.begin(), block.begin() + 8, block.end());
    return block;
}

Magenta::Magenta(std::span<const Byte> key) {
    check_key(key);
    auto add_key = [&](int part) {
        Half half{};
        std::copy_n(key.begin() + part * 8, 8, half.begin());
        round_keys_.push_back(half);
    };
    if (key.size() == 16) {
        for (int part : {0, 0, 1, 1, 0, 0})
            add_key(part);
    } else {
        const int parts = static_cast<int>(key.size() / 8);
        for (int i = 0; i < parts; ++i)
            add_key(i);
        for (int i = parts - 1; i >= 0; --i)
            add_key(i);
    }
}

Block Magenta::encrypt(Block block) const {
    for (const Half& key : round_keys_) {
        Block input{};
        std::copy_n(block.begin() + 8, 8, input.begin());
        std::copy(key.begin(), key.end(), input.begin() + 8);
        const Half mixed = round_function(input);
        Block next{};
        std::copy_n(block.begin() + 8, 8, next.begin());
        for (std::size_t i = 0; i < 8; ++i)
            next[i + 8] = block[i] ^ mixed[i];
        block = next;
    }
    return block;
}

Block Magenta::decrypt(Block block) const {
    return swap_halves(encrypt(swap_halves(block)));
}
