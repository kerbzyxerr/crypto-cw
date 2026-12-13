#include "http.hpp"
#include <stdexcept>

EventLoop event_loop() {
    EventLoop loop(event_base_new(), event_base_free);
    if (!loop)
        throw std::runtime_error("Не удалось создать цикл событий");
    return loop;
}

Json json_object_ptr() {
    return Json(json_object_new_object(), json_object_put);
}

Json parse_json(std::span<const Byte> data) {
    std::unique_ptr<json_tokener, decltype(&json_tokener_free)> parser(
        json_tokener_new(), json_tokener_free);
    if (!parser)
        throw std::runtime_error("Не удалось создать JSON-парсер");
    json_tokener_set_flags(parser.get(), JSON_TOKENER_STRICT | JSON_TOKENER_VALIDATE_UTF8);
    Json result(json_tokener_parse_ex(parser.get(), reinterpret_cast<const char*>(data.data()),
                                     static_cast<int>(data.size())), json_object_put);
    if (json_tokener_get_error(parser.get()) != json_tokener_success || !result)
        throw std::invalid_argument("Некорректный JSON");
    return result;
}

void set_string(json_object* object, const char* field, std::string_view value) {
    json_object_object_add(object, field,
        json_object_new_string_len(value.data(), static_cast<int>(value.size())));
}

std::string get_string(json_object* object, const char* field) {
    json_object* value = nullptr;
    if (!json_object_object_get_ex(object, field, &value) ||
        !json_object_is_type(value, json_type_string))
        throw std::invalid_argument(std::string("Ожидается строковое поле ") + field);
    return {json_object_get_string(value), static_cast<std::size_t>(json_object_get_string_len(value))};
}

std::string json_text(json_object* value) {
    return json_object_to_json_string_ext(value, JSON_C_TO_STRING_PLAIN);
}

Bytes buffer_bytes(evbuffer* input) {
    Bytes data(evbuffer_get_length(input));
    if (!data.empty() && evbuffer_copyout(input, data.data(), data.size()) !=
                         static_cast<ev_ssize_t>(data.size()))
        throw std::runtime_error("Не удалось прочитать тело HTTP");
    return data;
}
