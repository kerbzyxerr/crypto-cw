#include "database.hpp"
#include "common/crypto.hpp"
#include <openssl/evp.h>
#include <stdexcept>

Database::Hash Database::password_hash(std::string_view password, std::span<const Byte> salt) {
    Hash hash{};
    if (!PKCS5_PBKDF2_HMAC(password.data(), static_cast<int>(password.size()),
                          salt.data(), static_cast<int>(salt.size()), 600'000, EVP_sha256(),
                          static_cast<int>(hash.size()), hash.data()))
        throw std::runtime_error("Ошибка хеширования пароля");
    return hash;
}

void Database::check(int result, int expected) const {
    if (result != expected)
        throw std::runtime_error(sqlite3_errmsg(db_.get()));
}

Database::Statement Database::prepare(const char* sql, std::string_view login) const {
    sqlite3_stmt* statement = nullptr;
    const int result = sqlite3_prepare_v2(db_.get(), sql, -1, &statement, nullptr);
    Statement owned(statement, sqlite3_finalize);
    check(result);
    check(sqlite3_bind_text(statement, 1, login.data(), static_cast<int>(login.size()),
                            SQLITE_TRANSIENT));
    return owned;
}

Database::Database(const std::string& path) {
    sqlite3* connection = nullptr;
    const int result = sqlite3_open(path.c_str(), &connection);
    db_.reset(connection);
    check(result);
    check(sqlite3_exec(db_.get(),
        "CREATE TABLE IF NOT EXISTS users ("
        "id INTEGER PRIMARY KEY, login TEXT NOT NULL UNIQUE, "
        "salt BLOB NOT NULL CHECK(length(salt)=16), "
        "hash BLOB NOT NULL CHECK(length(hash)=32))",
        nullptr, nullptr, nullptr));
}

bool Database::add(std::string_view login, std::string_view password) const {
    Salt salt{};
    random_fill(salt);
    const auto hash = password_hash(password, salt);
    auto statement = prepare("INSERT INTO users (login, salt, hash) VALUES (?, ?, ?)"
                             " ON CONFLICT(login) DO NOTHING", login);
    check(sqlite3_bind_blob(statement.get(), 2, salt.data(), salt.size(), SQLITE_TRANSIENT));
    check(sqlite3_bind_blob(statement.get(), 3, hash.data(), hash.size(), SQLITE_TRANSIENT));
    check(sqlite3_step(statement.get()), SQLITE_DONE);
    return sqlite3_changes(db_.get()) == 1;
}

std::optional<sqlite3_int64> Database::login(std::string_view name, std::string_view password) const {
    auto statement = prepare("SELECT id, salt, hash FROM users WHERE login = ?", name);
    const auto result = sqlite3_step(statement.get());
    if (result == SQLITE_DONE) {
        password_hash(password, Salt{});
        return std::nullopt;
    }
    check(result, SQLITE_ROW);
    auto blob = [&](int index) {
        return std::span(static_cast<const Byte*>(sqlite3_column_blob(statement.get(), index)),
                         static_cast<std::size_t>(sqlite3_column_bytes(statement.get(), index)));
    };
    const auto hash = password_hash(password, blob(1));
    if (!equal_bytes(hash, blob(2)))
        return std::nullopt;
    return sqlite3_column_int64(statement.get(), 0);
}
