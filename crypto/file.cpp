#include "file.hpp"
#include "common/crypto.hpp"
#include "magenta.hpp"
#include "rc6.hpp"
#include <algorithm>
#include <openssl/hmac.h>
#include <openssl/kdf.h>
#include <stdexcept>

namespace {

Bytes derive_key(std::span<const Byte> key, std::span<const Byte> salt,
                        std::string_view label, std::size_t length) {
    std::unique_ptr<EVP_PKEY_CTX, decltype(&EVP_PKEY_CTX_free)> context(
        EVP_PKEY_CTX_new_id(EVP_PKEY_HKDF, nullptr), EVP_PKEY_CTX_free);
    Bytes output(length);
    if (!context || EVP_PKEY_derive_init(context.get()) <= 0 ||
        EVP_PKEY_CTX_set_hkdf_md(context.get(), EVP_sha256()) <= 0 ||
        EVP_PKEY_CTX_set1_hkdf_salt(context.get(), salt.data(), static_cast<int>(salt.size())) <= 0 ||
        EVP_PKEY_CTX_set1_hkdf_key(context.get(), key.data(), static_cast<int>(key.size())) <= 0 ||
        EVP_PKEY_CTX_add1_hkdf_info(context.get(), reinterpret_cast<const Byte*>(label.data()),
                                   static_cast<int>(label.size())) <= 0 ||
        EVP_PKEY_derive(context.get(), output.data(), &length) <= 0 || length != output.size())
        throw std::runtime_error("Ошибка HKDF");
    return output;
}

auto file_tag(std::span<const Byte> key, std::span<const Byte> data) {
    std::array<Byte, tag_size> tag{};
    unsigned length = 0;
    if (!HMAC(EVP_sha256(), key.data(), static_cast<int>(key.size()), data.data(),
              data.size(), tag.data(), &length) || length != tag.size())
        throw std::runtime_error("Ошибка HMAC");
    return tag;
}

} // namespace

std::unique_ptr<Cipher> make_cipher(Algorithm algorithm, std::span<const Byte> key) {
    switch (algorithm) {
        case Algorithm::rc6: return std::make_unique<RC6>(key);
        case Algorithm::magenta: return std::make_unique<Magenta>(key);
    }
    throw std::invalid_argument("Неизвестный алгоритм");
}

Bytes encrypt_file(std::span<const Byte> plaintext, Algorithm algorithm,
                          std::span<const Byte> key) {
    check_key(key);
    Block iv{};
    random_fill(iv);
    auto cipher = make_cipher(algorithm, derive_key(key, iv, "crypto-cw v1 encryption", key.size()));
    const auto mac_key = derive_key(key, iv, "crypto-cw v1 authentication", tag_size);

    const auto padding = static_cast<Byte>(iv.size() - plaintext.size() % iv.size());
    Bytes output;
    output.reserve(header_size + plaintext.size() + padding + tag_size);
    output.insert(output.end(), file_magic.begin(), file_magic.end());
    output.push_back(static_cast<Byte>(algorithm));
    output.insert(output.end(), iv.begin(), iv.end());

    Block previous = iv;
    for (std::size_t offset = 0; offset < plaintext.size() + padding; offset += iv.size()) {
        Block block{};
        for (std::size_t i = 0; i < block.size(); ++i) {
            const Byte value = offset + i < plaintext.size() ? plaintext[offset + i] : padding;
            block[i] = value ^ previous[i];
        }
        previous = cipher->encrypt(block);
        output.insert(output.end(), previous.begin(), previous.end());
    }
    const auto tag = file_tag(mac_key, output);
    output.insert(output.end(), tag.begin(), tag.end());
    return output;
}

Bytes decrypt_file(std::span<const Byte> input, Algorithm algorithm,
                          std::span<const Byte> key) {
    check_key(key);
    if (!valid_container(input))
        throw std::runtime_error("Некорректный формат файла");
    const auto iv = input.subspan(file_magic.size() + 1, Block{}.size());
    const auto mac_key = derive_key(key, iv, "crypto-cw v1 authentication", tag_size);
    if (!equal_bytes(file_tag(mac_key, input.first(input.size() - tag_size)), input.last(tag_size)))
        throw std::runtime_error("Неверный ключ или файл повреждён");
    if (input[file_magic.size()] != static_cast<Byte>(algorithm))
        throw std::runtime_error("Выбран другой алгоритм");

    auto cipher = make_cipher(algorithm, derive_key(key, iv, "crypto-cw v1 encryption", key.size()));
    const auto ciphertext = input.subspan(header_size, input.size() - header_size - tag_size);
    Bytes plaintext;
    plaintext.reserve(ciphertext.size());
    Block previous{};
    std::copy(iv.begin(), iv.end(), previous.begin());

    for (std::size_t offset = 0; offset < ciphertext.size(); offset += previous.size()) {
        Block block{};
        std::copy_n(ciphertext.begin() + offset, block.size(), block.begin());
        Block decoded = cipher->decrypt(block);
        for (std::size_t i = 0; i < decoded.size(); ++i)
            plaintext.push_back(decoded[i] ^ previous[i]);
        previous = block;
    }
    const Byte padding = plaintext.back();
    if (padding == 0 || padding > previous.size() ||
        !std::all_of(plaintext.end() - padding, plaintext.end(),
                     [padding](Byte value) { return value == padding; }))
        throw std::runtime_error("Некорректное дополнение файла");
    plaintext.resize(plaintext.size() - padding);
    return plaintext;
}
