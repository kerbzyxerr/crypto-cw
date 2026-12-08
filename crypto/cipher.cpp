#include "cipher.hpp"
#include <stdexcept>

void check_key(std::span<const Byte> key) {
    if (key.size() != 16 && key.size() != 24 && key.size() != 32)
        throw std::invalid_argument("Ключ должен содержать 16, 24 или 32 байта");
}
