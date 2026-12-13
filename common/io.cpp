#include "io.hpp"
#include <charconv>
#include <fstream>
#include <cstdlib>
#include <stdexcept>
#include <unistd.h>

unsigned short parse_port(std::string_view text) {
    unsigned short port = 0;
    const auto [end, error] = std::from_chars(text.data(), text.data() + text.size(), port);
    if (error != std::errc{} || end != text.data() + text.size() || port == 0)
        throw std::invalid_argument("Порт должен быть числом от 1 до 65535");
    return port;
}

bool valid_name(std::string_view name) {
    constexpr std::string_view allowed =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_.";
    return !name.empty() && name.size() <= 120 && name.front() != '.' &&
           name.find_first_not_of(allowed) == std::string_view::npos;
}

Bytes read_file(const fs::path& path, std::size_t limit) {
    std::ifstream input(path, std::ios::binary | std::ios::ate);
    if (!input)
        throw std::runtime_error("Не удалось открыть файл");
    const auto size = input.tellg();
    if (size < 0 || static_cast<std::uintmax_t>(size) > limit)
        throw std::runtime_error("Не удалось прочитать файл или превышен лимит размера");
    Bytes data(static_cast<std::size_t>(size));
    input.seekg(0);
    if (!data.empty() && !input.read(reinterpret_cast<char*>(data.data()), size))
        throw std::runtime_error("Не удалось прочитать файл целиком");
    return data;
}

// Publish a complete file atomically, without replacing an existing path.
bool save_new_file(const fs::path& path, std::span<const Byte> data) {
    auto pattern = (path.parent_path() / ".upload-XXXXXX").string();
    const int fd = mkstemp(pattern.data());
    if (fd < 0)
        throw std::runtime_error("Не удалось создать временный файл");
    const fs::path temporary(pattern);
    const auto written = data.empty() ? 0 : ::write(fd, data.data(), data.size());
    const int closed = ::close(fd);
    if (written != static_cast<ssize_t>(data.size()) || closed != 0) {
        fs::remove(temporary);
        throw std::runtime_error("Не удалось записать файл целиком");
    }
    std::error_code error, cleanup_error;
    fs::create_hard_link(temporary, path, error);
    fs::remove(temporary, cleanup_error);
    if (error == std::errc::file_exists)
        return false;
    if (error)
        throw fs::filesystem_error("Не удалось сохранить файл", path, error);
    return true;
}
