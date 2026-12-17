#include "common/crypto.hpp"
#include "common/http.hpp"
#include "common/io.hpp"
#include "crypto/file.hpp"
#include <exception>
#include <iostream>
#include <stdexcept>
#include <termios.h>
#include <unistd.h>

namespace {

struct Response {
    int code = 0;
    Bytes body;
    std::exception_ptr error;
};

void on_response(evhttp_request* request, void* context) noexcept {
    auto& response = *static_cast<Response*>(context);
    if (!request)
        return;
    try {
        response.body = buffer_bytes(evhttp_request_get_input_buffer(request));
        response.code = evhttp_request_get_response_code(request);
    } catch (...) {
        response.error = std::current_exception();
    }
}

class Client {
    const unsigned short port_;
    std::string token_;

    Bytes request(evhttp_cmd_type method, const std::string& path, const char* type,
                  std::span<const Byte> body = {}) const {
        Response response;
        auto loop = event_loop();
        std::unique_ptr<evhttp_connection, decltype(&evhttp_connection_free)> connection(
            evhttp_connection_base_new(loop.get(), nullptr, "127.0.0.1", port_), evhttp_connection_free);
        if (!connection)
            throw std::runtime_error("Не удалось создать HTTP-соединение");
        evhttp_connection_set_timeout(connection.get(), 30);
        evhttp_connection_set_max_headers_size(connection.get(), 8192);
        evhttp_connection_set_max_body_size(connection.get(), max_body_size);

        std::unique_ptr<evhttp_request, decltype(&evhttp_request_free)> outgoing(
            evhttp_request_new(on_response, &response), evhttp_request_free);
        if (!outgoing)
            throw std::runtime_error("Не удалось создать HTTP-запрос");
        const auto host = "127.0.0.1:" + std::to_string(port_);
        auto* headers = evhttp_request_get_output_headers(outgoing.get());
        evhttp_add_header(headers, "Host", host.c_str());
        evhttp_add_header(headers, "Connection", "close");
        if (!token_.empty())
            evhttp_add_header(headers, "Authorization", ("Bearer " + token_).c_str());
        if (type)
            evhttp_add_header(headers, "Content-Type", type);
        if (!body.empty() && evbuffer_add(evhttp_request_get_output_buffer(outgoing.get()),
                                          body.data(), body.size()) != 0)
            throw std::runtime_error("Не удалось заполнить HTTP-запрос");

        if (evhttp_make_request(connection.get(), outgoing.release(), method, path.c_str()) != 0 ||
            event_base_dispatch(loop.get()) == -1)
            throw std::runtime_error("Не удалось выполнить HTTP-запрос");
        if (response.error)
            std::rethrow_exception(response.error);
        if (response.code == 0)
            throw std::runtime_error("Нет ответа сервера. Проверьте запуск crypto-server и порт");
        if (response.code >= 400) {
            std::string message = "Ошибка HTTP " + std::to_string(response.code);
            try {
                message += " — " + get_string(parse_json(response.body).get(), "error");
            } catch (const std::invalid_argument&) {
            }
            throw std::runtime_error(message);
        }
        return std::move(response.body);
    }

public:
    explicit Client(unsigned short port) : port_(port) {}
    bool authorized() const { return !token_.empty(); }

    void authenticate(bool registration, std::string_view login, std::string_view password) {
        if (!registration)
            token_.clear();
        auto body = json_object_ptr();
        set_string(body.get(), "login", login);
        set_string(body.get(), "password", password);
        const auto text = json_text(body.get());
        const auto result = request(EVHTTP_REQ_POST, registration ? "/register" : "/login",
                                    "application/json",
                                    {reinterpret_cast<const Byte*>(text.data()), text.size()});
        if (!registration)
            token_ = get_string(parse_json(result).get(), "token");
    }

    void list() const {
        const auto files = parse_json(request(EVHTTP_REQ_GET, "/files", nullptr));
        if (!json_object_is_type(files.get(), json_type_array))
            throw std::runtime_error("Сервер вернул некорректный список");
        const auto count = json_object_array_length(files.get());
        if (count == 0)
            std::cout << "Файлов пока нет\n";
        for (std::size_t i = 0; i < count; ++i) {
            auto* file = json_object_array_get_idx(files.get(), i);
            json_object* size = nullptr;
            if (!json_object_object_get_ex(file, "size_bytes", &size) ||
                !json_object_is_type(size, json_type_int))
                throw std::runtime_error("Сервер вернул некорректный размер");
            std::cout << get_string(file, "path") << " — " << json_object_get_uint64(size) << " байт\n";
        }
    }

    void upload(const std::string& name, std::span<const Byte> encrypted) const {
        request(EVHTTP_REQ_PUT, "/files/" + name, "application/octet-stream", encrypted);
    }

    Bytes download(const std::string& name) const {
        return request(EVHTTP_REQ_GET, "/files/" + name, nullptr);
    }

    void remove(const std::string& name) const {
        request(EVHTTP_REQ_DELETE, "/files/" + name, nullptr);
    }
};

struct EndOfInput {};

std::string prompt(std::string_view label, bool secret = false) {
    std::cout << label << std::flush;
    termios previous{};
    bool hidden = false;
    if (secret && tcgetattr(STDIN_FILENO, &previous) == 0) {
        auto settings = previous;
        settings.c_lflag &= ~ECHO;
        hidden = tcsetattr(STDIN_FILENO, TCSANOW, &settings) == 0;
    }
    std::string answer;
    const bool success = static_cast<bool>(std::getline(std::cin, answer));
    if (hidden) {
        tcsetattr(STDIN_FILENO, TCSANOW, &previous);
        std::cout << '\n';
    }
    if (!success)
        throw EndOfInput{};
    return answer;
}

std::string remote_name() {
    auto name = prompt("Имя файла на сервере: ");
    if (name.starts_with('/'))
        name.erase(0, 1);
    if (!valid_name(name))
        throw std::invalid_argument("Допустимы латинские буквы, цифры, дефис, точка и подчёркивание");
    return name;
}

auto file_credentials() {
    const auto selection = prompt("Алгоритм (1 — RC6, 2 — MAGENTA): ");
    if (selection != "1" && selection != "2")
        throw std::invalid_argument("Выберите 1 или 2");
    const auto algorithm = selection == "1" ? Algorithm::rc6 : Algorithm::magenta;
    const auto text = prompt("Ключ (32, 48 или 64 hex-символа): ", true);
    if (text.size() != 32 && text.size() != 48 && text.size() != 64)
        throw std::invalid_argument("Некорректная длина ключа");
    return std::pair{algorithm, unhex(text)};
}

void menu(Client& client) {
    for (;;) {
        try {
            std::cout << "\n1. Регистрация    2. Вход     3. Список файлов\n"
                         "4. Загрузить      5. Скачать  6. Удалить\n"
                         "0. Выход\n";
            const auto action = prompt("> ");
            if (action == "0")
                return;
            if (action == "1" || action == "2") {
                const auto login = prompt("Логин: ");
                const auto password = prompt("Пароль: ", true);
                const bool registration = action == "1";
                client.authenticate(registration, login, password);
                std::cout << (registration ? "Пользователь зарегистрирован\n" : "Вход выполнен\n");
                continue;
            }
            if (action != "3" && action != "4" && action != "5" && action != "6")
                throw std::invalid_argument("Выберите пункт меню от 0 до 6");
            if (!client.authorized())
                throw std::invalid_argument("Сначала войдите в аккаунт");
            if (action == "3") {
                client.list();
            } else if (action == "4") {
                const auto local = prompt("Путь к локальному файлу: ");
                const auto name = remote_name();
                const auto [algorithm, key] = file_credentials();
                const auto bytes = read_file(local, max_file_size);
                client.upload(name, encrypt_file(bytes, algorithm, key));
                std::cout << "Файл загружен\n";
            } else if (action == "5") {
                const auto name = remote_name();
                const auto local = prompt("Куда сохранить файл: ");
                if (local.empty())
                    throw std::invalid_argument("Укажите путь для сохранения");
                const auto [algorithm, key] = file_credentials();
                const auto decoded = decrypt_file(client.download(name), algorithm, key);
                if (!save_new_file(local, decoded))
                    throw std::runtime_error("Локальный файл уже существует");
                std::cout << "Файл расшифрован и сохранён\n";
            } else {
                client.remove(remote_name());
                std::cout << "Файл удалён\n";
            }
        } catch (const EndOfInput&) {
            return;
        } catch (const std::exception& error) {
            std::cerr << "Ошибка: " << error.what() << '\n';
        }
    }
}

} // namespace

int main(int argc, char** argv) {
    try {
        if (argc > 2)
            throw std::invalid_argument("Использование: crypto-client [порт]");
        Client client(argc == 2 ? parse_port(argv[1]) : default_port);
        menu(client);
        return 0;
    } catch (const std::exception& error) {
        std::cerr << "Клиент: " << error.what() << '\n';
        return 1;
    }
}
