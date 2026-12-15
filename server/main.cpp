#include "common/crypto.hpp"
#include "common/http.hpp"
#include "common/io.hpp"
#include "database.hpp"
#include <cerrno>
#include <iostream>
#include <stdexcept>
#include <sys/stat.h>
#include <unordered_map>

namespace {

class Server {
    const fs::path root_;
    Database database_;
    std::unordered_map<std::string, sqlite3_int64> sessions_;

    static void send(evhttp_request* request, int code, const char* type,
                     const void* data, std::size_t size) {
        std::unique_ptr<evbuffer, decltype(&evbuffer_free)> output(evbuffer_new(), evbuffer_free);
        if (!output || (size && evbuffer_add(output.get(), data, size) != 0))
            throw std::runtime_error("Не удалось создать ответ");
        auto* headers = evhttp_request_get_output_headers(request);
        evhttp_add_header(headers, "Content-Type", type);
        evhttp_add_header(headers, "Connection", "close");
        evhttp_send_reply(request, code, nullptr, output.get());
    }

    static void send_json(evhttp_request* request, int code, json_object* value) {
        const auto body = json_text(value);
        send(request, code, "application/json; charset=utf-8", body.data(), body.size());
    }

    static void message(evhttp_request* request, int code, std::string_view text) {
        auto json = json_object_ptr();
        set_string(json.get(), code < 400 ? "message" : "error", text);
        send_json(request, code, json.get());
    }

    void authenticate(evhttp_request* request, bool registration) {
        auto* input = evhttp_request_get_input_buffer(request);
        if (evbuffer_get_length(input) > 2048) {
            message(request, 413, "Слишком большой запрос");
            return;
        }
        const auto body = parse_json(buffer_bytes(input));
        const auto login = get_string(body.get(), "login");
        const auto password = get_string(body.get(), "password");
        if (!valid_name(login) || login.size() > 64 || password.empty() || password.size() > 128 ||
            password.find('\0') != std::string::npos)
            throw std::invalid_argument("Некорректный логин или пароль");

        if (registration) {
            if (database_.add(login, password))
                message(request, 201, "Пользователь зарегистрирован");
            else
                message(request, 409, "Логин уже занят");
            return;
        }
        const auto user = database_.login(login, password);
        if (!user) {
            message(request, 401, "Неверный логин или пароль");
            return;
        }

        // A new login replaces the previous session for this account.
        std::erase_if(sessions_, [&](const auto& entry) { return entry.second == *user; });
        std::array<Byte, 32> secret{};
        std::string token;
        do {
            random_fill(secret);
            token = hex(secret);
        } while (!sessions_.emplace(token, *user).second);
        auto response = json_object_ptr();
        set_string(response.get(), "token", token);
        send_json(request, 200, response.get());
    }

    void handle(evhttp_request* request) {
        const auto method = evhttp_request_get_command(request);
        const std::string_view uri = evhttp_request_get_uri(request);
        if (uri == "/register" || uri == "/login") {
            if (method == EVHTTP_REQ_POST)
                authenticate(request, uri == "/register");
            else
                message(request, 405, "Ожидается POST");
            return;
        }
        message(request, 404, "Маршрут не найден");
    }

public:
    explicit Server(fs::path root)
        : root_(std::move(root)), database_((root_ / "users.sqlite3").string()) {}

    static void on_request(evhttp_request* request, void* context) noexcept {
        try {
            try {
                static_cast<Server*>(context)->handle(request);
            } catch (const std::invalid_argument& error) {
                message(request, 400, error.what());
            } catch (const std::exception& error) {
                std::cerr << "Запрос: " << error.what() << '\n';
                message(request, 500, "Ошибка сервера");
            }
        } catch (...) {
            evhttp_send_error(request, 500, nullptr);
        }
    }
};

} // namespace

int main(int argc, char** argv) {
    try {
        if (argc > 3)
            throw std::invalid_argument("Использование: crypto-server [порт] [каталог данных]");
        const auto port = argc >= 2 ? parse_port(argv[1]) : default_port;
        const fs::path root = argc >= 3 ? argv[2] : "data";
        if (root.has_parent_path())
            fs::create_directories(root.parent_path());
        if (::mkdir(root.c_str(), S_IRWXU) == -1 && errno != EEXIST)
            throw fs::filesystem_error("Не удалось создать каталог данных", root,
                                       std::error_code(errno, std::generic_category()));
        Server server(fs::canonical(root));
        auto loop = event_loop();
        std::unique_ptr<evhttp, decltype(&evhttp_free)> http(evhttp_new(loop.get()), evhttp_free);
        if (!http)
            throw std::runtime_error("Не удалось создать HTTP-сервер");
        evhttp_set_timeout(http.get(), 30);
        evhttp_set_max_headers_size(http.get(), 8192);
        evhttp_set_max_body_size(http.get(), max_body_size);
        evhttp_set_gencb(http.get(), Server::on_request, &server);
        if (evhttp_bind_socket(http.get(), "127.0.0.1", port) != 0)
            throw std::runtime_error("Не удалось открыть порт");
        std::cout << "Сервер запущен на http://127.0.0.1:" << port << std::endl;
        return event_base_dispatch(loop.get()) == 0 ? 0 : 1;
    } catch (const std::exception& error) {
        std::cerr << "Сервер: " << error.what() << '\n';
        return 1;
    }
}
