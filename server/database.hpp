#pragma once

#include "crypto/cipher.hpp"
#include <memory>
#include <optional>
#include <sqlite3.h>
#include <string>
#include <string_view>

class Database {
    using Statement = std::unique_ptr<sqlite3_stmt, decltype(&sqlite3_finalize)>;
    std::unique_ptr<sqlite3, decltype(&sqlite3_close)> db_{nullptr, sqlite3_close};
    using Hash = std::array<Byte, 32>;
    using Salt = std::array<Byte, 16>;

    static Hash password_hash(std::string_view password, std::span<const Byte> salt);
    void check(int result, int expected = SQLITE_OK) const;
    Statement prepare(const char* sql, std::string_view login) const;

public:
    explicit Database(const std::string& path);
    bool add(std::string_view login, std::string_view password) const;
    std::optional<sqlite3_int64> login(std::string_view name, std::string_view password) const;
};
