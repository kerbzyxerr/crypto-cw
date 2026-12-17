#include "common/crypto.hpp"
#include "crypto/file.hpp"
#include <algorithm>
#include <iostream>
#include <stdexcept>

namespace {

void require(bool condition, const char* message) {
    if (!condition)
        throw std::runtime_error(message);
}

Block block(std::string_view input) {
    const auto bytes = unhex(input);
    require(bytes.size() == Block{}.size(), "Некорректный тестовый блок");
    Block result{};
    std::copy(bytes.begin(), bytes.end(), result.begin());
    return result;
}

void vector(Algorithm algorithm, std::string_view key, std::string_view plaintext,
            std::string_view expected) {
    const auto cipher = make_cipher(algorithm, unhex(key));
    if (const auto actual = cipher->encrypt(block(plaintext)); actual != block(expected))
        throw std::runtime_error("KAT: ожидалось " + std::string(expected) + ", получено " + hex(actual));
    require(cipher->decrypt(block(expected)) == block(plaintext), "KAT: расшифрование");
}

void require_rejected(std::span<const Byte> input, Algorithm algorithm, const Bytes& key) {
    try {
        decrypt_file(input, algorithm, key);
    } catch (const std::runtime_error&) {
        return;
    }
    throw std::runtime_error("Недопустимый файл прошёл проверку");
}

void test_files(Algorithm algorithm) {
    for (const int key_size : {16, 24, 32}) {
        Bytes key(key_size, 0x41);
        for (const int size : {0, 1, 15, 16, 17, 128, 4097}) {
            Bytes input(size);
            for (std::size_t i = 0; i < input.size(); ++i)
                input[i] = static_cast<Byte>(i);
            const auto encrypted = encrypt_file(input, algorithm, key);
            require(encrypted.size() == header_size + (input.size() / 16 + 1) * 16 + tag_size,
                    "Неправильный размер контейнера");
            require(decrypt_file(encrypted, algorithm, key) == input, "Ошибка шифрования файла");
            auto wrong_key = key;
            wrong_key.back() ^= 1;
            require_rejected(encrypted, algorithm, wrong_key);
            const auto other = algorithm == Algorithm::rc6 ? Algorithm::magenta : Algorithm::rc6;
            require_rejected(encrypted, other, key);
            for (const auto offset : {std::size_t{5}, std::size_t{6}, header_size, encrypted.size() - 1}) {
                auto damaged = encrypted;
                damaged[offset] ^= 1;
                require_rejected(damaged, algorithm, key);
            }
            require_rejected(std::span(encrypted).first(encrypted.size() - 1), algorithm, key);
        }
    }
}

} // namespace

int main() {
    try {
        constexpr std::string_view sample = "02132435465768798a9bacbdcedfe0f1";
        constexpr std::string_view zero = "00000000000000000000000000000000";
        vector(Algorithm::rc6, std::string(32, '0'), zero, "8fc3a53656b1f778c129df4e9848a41e");
        vector(Algorithm::rc6, std::string(48, '0'), zero, "6cd61bcb190b30384e8a3f168690ae82");
        vector(Algorithm::rc6, std::string(64, '0'), zero, "8f5fbd0510d15fa893fa3fda6e857ec2");
        vector(Algorithm::rc6, "0123456789abcdef0112233445566778",
               sample, "524e192f4715c6231f51f6367ea43f18");
        vector(Algorithm::rc6, "0123456789abcdef0112233445566778899aabbccddeeff0",
               sample, "688329d019e505041e52e92af95291d4");
        vector(Algorithm::rc6, "0123456789abcdef0112233445566778899aabbccddeeff01032547698badcfe",
               sample, "c8241816f0d7e48920ad16a1674e5d48");

        vector(Algorithm::magenta, "8000000000000000000000000000000000000000000000000000000000000000",
               zero, "9a199e39c2df1f1c17cea243f8e5147e");
        vector(Algorithm::magenta, std::string(64, '0'), zero, "f0f66c085c77ca9433c95e0300c71891");
        vector(Algorithm::magenta, "000102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f",
               "000102030405060708090a0b0c0d0e0f", "11345de72c2e1159bd4b80712c7b6a65");
        vector(Algorithm::magenta, "0102030405060708090a0b0c0d0e0f101112131415161718191a1b1c1d1e1f20",
               "101112131415161718191a1b1c1d1e1f", "c476434c32b0768576a291359fe766cd");
        test_files(Algorithm::rc6);
        test_files(Algorithm::magenta);
        std::cout << "Все криптографические тесты пройдены\n";
        return 0;
    } catch (const std::exception& error) {
        std::cerr << error.what() << '\n';
        return 1;
    }
}
