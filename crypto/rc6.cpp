#include "rc6.hpp"
#include <bit>

RC6::Words RC6::unpack(const Block& block) {
    Words words{};
    for (std::size_t i = 0; i < block.size(); ++i)
        words[i / 4] |= Word(block[i]) << (8 * (i % 4));
    return words;
}

Block RC6::pack(const Words& words) {
    Block block{};
    for (std::size_t i = 0; i < block.size(); ++i)
        block[i] = static_cast<Byte>(words[i / 4] >> (8 * (i % 4)));
    return block;
}

RC6::Word RC6::mix(Word value) {
    return std::rotl(value * (2 * value + 1), 5);
}

RC6::RC6(std::span<const Byte> key) {
    check_key(key);
    std::array<Word, 8> words{};
    for (std::size_t i = 0; i < key.size(); ++i)
        words[i / 4] |= Word(key[i]) << (8 * (i % 4));

    subkeys_[0] = 0xb7e15163;
    for (std::size_t i = 1; i < subkeys_.size(); ++i)
        subkeys_[i] = subkeys_[i - 1] + 0x9e3779b9;

    Word a = 0, b = 0;
    std::size_t i = 0, j = 0;
    for (std::size_t step = 0; step < 3 * subkeys_.size(); ++step) {
        a = subkeys_[i] = std::rotl(subkeys_[i] + a + b, 3);
        b = words[j] = std::rotl(words[j] + a + b, int((a + b) & 31));
        i = (i + 1) % subkeys_.size();
        j = (j + 1) % (key.size() / 4);
    }
}

Block RC6::encrypt(Block block) const {
    auto [a, b, c, d] = unpack(block);
    b += subkeys_[0];
    d += subkeys_[1];
    for (int i = 1; i <= rounds; ++i) {
        const Word t = mix(b), u = mix(d);
        a = std::rotl(a ^ t, int(u & 31)) + subkeys_[2 * i];
        c = std::rotl(c ^ u, int(t & 31)) + subkeys_[2 * i + 1];
        const Word previous_a = a;
        a = b;
        b = c;
        c = d;
        d = previous_a;
    }
    return pack({a + subkeys_[42], b, c + subkeys_[43], d});
}

Block RC6::decrypt(Block block) const {
    auto [a, b, c, d] = unpack(block);
    c -= subkeys_[43];
    a -= subkeys_[42];
    for (int i = rounds; i >= 1; --i) {
        const Word previous_d = d;
        d = c;
        c = b;
        b = a;
        a = previous_d;
        const Word u = mix(d), t = mix(b);
        c = std::rotr(c - subkeys_[2 * i + 1], int(t & 31)) ^ u;
        a = std::rotr(a - subkeys_[2 * i], int(u & 31)) ^ t;
    }
    return pack({a, b - subkeys_[0], c, d - subkeys_[1]});
}
