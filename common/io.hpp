#pragma once

#include "crypto/cipher.hpp"
#include <filesystem>
#include <string_view>

namespace fs = std::filesystem;
inline constexpr std::size_t max_file_size = 16 * 1024 * 1024;
inline constexpr std::size_t max_body_size = max_file_size + 128;
inline constexpr unsigned short default_port = 8080;

unsigned short parse_port(std::string_view text);
bool valid_name(std::string_view name);
Bytes read_file(const fs::path& path, std::size_t limit);
bool save_new_file(const fs::path& path, std::span<const Byte> data);
