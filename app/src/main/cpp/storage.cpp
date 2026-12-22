#include "storage.h"

#include <cerrno>
#include <fcntl.h>
#include <iomanip>
#include <sstream>
#include <unistd.h>
#include <utility>

namespace contour {
namespace {

constexpr char fileName[] = "contour-v1.txt";
constexpr char tempName[] = "contour-v1.tmp";
constexpr char header[] = "CONTOUR2";
constexpr char oldHeader[] = "CONTOUR1";
constexpr std::size_t maxFileSize = 16 * 1024 * 1024;

class File {
public:
    explicit File(int number) : fd(number) {}
    ~File() { if (fd >= 0) close(fd); }
    File(const File&) = delete;
    File& operator=(const File&) = delete;
    const int fd;
};

bool parse(std::istream& input, Data& result) {
    std::string version;
    int entries = 0;
    int goals = 0;
    if (!(input >> version >> entries >> goals) || (version != header && version != oldHeader) ||
        entries < 0 || entries > recordLimit || goals < 0 || goals > recordLimit) return false;

    for (int index = 0; index < entries; ++index) {
        Entry entry{};
        if (!(input >> entry.id >> entry.time)) return false;
        for (auto& score : entry.scores) {
            if (!(input >> score)) return false;
        }
        if (!(input >> std::quoted(entry.note)) || !validScores(entry.scores) ||
            textLength(entry.note) > noteLimit || entry.id <= 0 || entry.time <= 0 ||
            (!result.entries.empty() && entry.id <= result.entries.back().id)) return false;
        if (version == header && (!(input >> entry.focus) || !validFocus(entry.focus))) return false;
        result.entries.push_back(std::move(entry));
    }

    for (int index = 0; index < goals; ++index) {
        Goal goal{};
        if (!(input >> goal.id >> goal.area >> goal.done >> std::quoted(goal.title)) ||
            goal.id <= 0 || goal.title.empty() || textLength(goal.title) > titleLimit ||
            !validArea(goal.area) || (!result.goals.empty() && goal.id <= result.goals.back().id)) return false;
        result.goals.push_back(std::move(goal));
    }
    return (input >> std::ws).eof();
}

std::string serialize(const Data& data) {
    std::ostringstream output;
    output << header << ' ' << data.entries.size() << ' ' << data.goals.size() << '\n';
    for (const auto& entry : data.entries) {
        output << entry.id << ' ' << entry.time;
        for (int score : entry.scores) output << ' ' << score;
        output << ' ' << std::quoted(entry.note) << ' ' << entry.focus << '\n';
    }
    for (const auto& goal : data.goals) {
        output << goal.id << ' ' << goal.area << ' ' << goal.done << ' ' << std::quoted(goal.title) << '\n';
    }
    return output.str();
}

bool writeAll(int fd, std::string_view text) {
    while (!text.empty()) {
        const auto count = write(fd, text.data(), text.size());
        if (count < 0 && errno == EINTR) continue;
        if (count <= 0) return false;
        text.remove_prefix(static_cast<std::size_t>(count));
    }
    return fsync(fd) == 0;
}

}

bool loadData(int directory, Data& data) {
    File file(openat(directory, fileName, O_RDONLY | O_CLOEXEC | O_NOFOLLOW));
    if (file.fd < 0) {
        if (errno != ENOENT) return false;
        data = {};
        return true;
    }

    std::string contents;
    std::array<char, 4096> buffer{};
    for (;;) {
        const auto count = read(file.fd, buffer.data(), buffer.size());
        if (count < 0 && errno == EINTR) continue;
        if (count < 0) return false;
        if (count == 0) break;
        if (contents.size() + static_cast<std::size_t>(count) > maxFileSize) return false;
        contents.append(buffer.data(), static_cast<std::size_t>(count));
    }
    std::istringstream input(contents);
    Data loaded;
    if (!parse(input, loaded)) return false;
    data = std::move(loaded);
    return true;
}

bool saveData(int directory, const Data& data) {
    const auto contents = serialize(data);
    if (contents.size() > maxFileSize) return false;
    File file(openat(directory, tempName, O_WRONLY | O_CREAT | O_TRUNC | O_CLOEXEC | O_NOFOLLOW, 0600));
    if (file.fd < 0) return false;
    if (!writeAll(file.fd, contents) || renameat(directory, tempName, directory, fileName) != 0) {
        unlinkat(directory, tempName, 0);
        return false;
    }
    // После rename новая версия уже видна. Синхронизация каталога закрепляет замену.
    fsync(directory);
    return true;
}

}
