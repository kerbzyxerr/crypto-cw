#pragma once

#include "crypto/cipher.hpp"
#include <event2/buffer.h>
#include <event2/event.h>
#include <event2/http.h>
#include <json-c/json.h>
#include <memory>
#include <string>
#include <string_view>

using Json = std::unique_ptr<json_object, decltype(&json_object_put)>;
using EventLoop = std::unique_ptr<event_base, decltype(&event_base_free)>;

EventLoop event_loop();
Json json_object_ptr();
Json parse_json(std::span<const Byte> data);
void set_string(json_object* object, const char* field, std::string_view value);
std::string get_string(json_object* object, const char* field);
std::string json_text(json_object* value);
Bytes buffer_bytes(evbuffer* input);
