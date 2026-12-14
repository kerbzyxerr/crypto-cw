#include "common/http.hpp"
#include "common/io.hpp"
#include "database.hpp"
#include <cerrno>
#include <iostream>
#include <stdexcept>
#include <sys/stat.h>

namespace {

class Server {
    const fs::path root_;
    Database database_;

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

    void handle(evhttp_request* request) {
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
