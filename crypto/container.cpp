#include "container.hpp"
#include <algorithm>

bool valid_container(std::span<const Byte> input) {
    constexpr auto block_size = Block{}.size();
    if (input.size() < header_size + block_size + tag_size ||
        (input.size() - header_size - tag_size) % block_size != 0 ||
        !std::equal(file_magic.begin(), file_magic.end(), input.begin()))
        return false;
    const auto algorithm = static_cast<Algorithm>(input[file_magic.size()]);
    return algorithm == Algorithm::rc6 || algorithm == Algorithm::magenta;
}
