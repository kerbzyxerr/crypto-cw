#include "crypto.hpp"
#include <openssl/crypto.h>
#include <openssl/rand.h>
#include <stdexcept>

void random_fill(std::span<Byte> bytes) {
    if (RAND_bytes(bytes.data(), static_cast<int>(bytes.size())) != 1)
        throw std::runtime_error("Не удалось получить случайные байты");
}

bool equal_bytes(std::span<const Byte> a, std::span<const Byte> b) {
    return a.size() == b.size() && CRYPTO_memcmp(a.data(), b.data(), a.size()) == 0;
}

std::string hex(std::span<const Byte> bytes) {
    constexpr std::string_view digits = "0123456789abcdef";
    std::string result;
    result.reserve(bytes.size() * 2);
    for (Byte byte : bytes) {
        result += digits[byte >> 4];
        result += digits[byte & 15];
    }
    return result;
}

Bytes unhex(std::string_view input) {
    auto digit = [](char value) -> unsigned {
        if (value >= '0' && value <= '9') return value - '0';
        if (value >= 'a' && value <= 'f') return value - 'a' + 10;
        if (value >= 'A' && value <= 'F') return value - 'A' + 10;
        throw std::invalid_argument("Ожидается шестнадцатеричное число");
    };
    if (input.size() % 2 != 0)
        throw std::invalid_argument("Количество hex-символов должно быть чётным");
    Bytes result(input.size() / 2);
    for (std::size_t i = 0; i < result.size(); ++i)
        result[i] = static_cast<Byte>(digit(input[2 * i]) * 16 + digit(input[2 * i + 1]));
    return result;
}
