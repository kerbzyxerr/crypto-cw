#pragma once

#include "container.hpp"
#include <memory>

std::unique_ptr<Cipher> make_cipher(Algorithm algorithm, std::span<const Byte> key);
Bytes encrypt_file(std::span<const Byte> plaintext, Algorithm algorithm, std::span<const Byte> key);
Bytes decrypt_file(std::span<const Byte> input, Algorithm algorithm, std::span<const Byte> key);
