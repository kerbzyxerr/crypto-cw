#pragma once

#include "cipher.hpp"

enum class Algorithm : Byte { rc6 = 1, magenta = 2 };

inline constexpr std::array<Byte, 5> file_magic{'C', 'C', 'W', 'F', 1};
inline constexpr std::size_t header_size = file_magic.size() + 1 + Block{}.size();
inline constexpr std::size_t tag_size = 32;

bool valid_container(std::span<const Byte> input);
