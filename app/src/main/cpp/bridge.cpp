#include "balance.h"
#include "storage.h"

#include <jni.h>
#include <algorithm>
#include <chrono>
#include <limits>
#include <mutex>
#include <sstream>

namespace contour {
namespace {

enum class Action { Read, AddEntry, Compare, Trend, SaveGoal, ToggleGoal, RemoveGoal, Summarize, SetFocus };

std::mutex storageMutex;

void jsonText(std::ostream& out, std::string_view text) {
    constexpr char hex[] = "0123456789abcdef";
    out << '"';
    for (unsigned char c : text) {
        if (c == '"' || c == '\\') out << '\\' << static_cast<char>(c);
        else if (c < 32) out << "\\u00" << hex[c >> 4] << hex[c & 15];
        else out << static_cast<char>(c);
    }
    out << '"';
}

template<class Range, class Write>
void jsonArray(std::ostream& out, const Range& range, Write write) {
    out << '[';
    bool first = true;
    for (const auto& value : range) {
        if (!first) out << ',';
        write(out, value);
        first = false;
    }
    out << ']';
}

void jsonInt(std::ostream& out, int value) {
    out << value;
}

void jsonSummary(std::ostream& out, const Scores& scores) {
    const auto result = analyze(scores);
    out << "\"average\":" << result.average;
    out << ",\"low\":";
    jsonArray(out, result.low, jsonInt);
    out << ",\"high\":";
    jsonArray(out, result.high, jsonInt);
    const auto plan = guidance(scores);
    out << ",\"guidance\":{\"tips\":";
    jsonArray(out, plan.tips, jsonText);
    out << ",\"suggested\":";
    jsonArray(out, plan.suggested, jsonInt);
    out << ",\"general\":";
    jsonText(out, plan.general);
    out << '}';
}

void jsonComparison(std::ostream& out, const Scores& current, const Scores& previous) {
    const auto result = compare(current, previous);
    out << "{\"average\":" << result.average << ",\"changes\":";
    jsonArray(out, result.changes, jsonInt);
    out << '}';
}

void jsonPrevious(std::ostream& out, const Scores& current, const Entry* previous) {
    out << ",\"previous\":";
    if (previous) jsonComparison(out, current, previous->scores);
    else out << "null";
}

void jsonEntry(std::ostream& out, const Entry& entry, const Entry* previous) {
    out << "{\"id\":" << entry.id << ",\"time\":" << entry.time << ",\"scores\":";
    jsonArray(out, entry.scores, jsonInt);
    out << ',';
    jsonSummary(out, entry.scores);
    jsonPrevious(out, entry.scores, previous);
    out << ",\"focus\":" << entry.focus;
    out << ",\"note\":";
    jsonText(out, entry.note);
    out << '}';
}

std::string snapshot(const Data& data) {
    std::ostringstream out;
    out << "{\"areas\":";
    jsonArray(out, areas, [](std::ostream& stream, const Area& area) {
        stream << "{\"name\":";
        jsonText(stream, area.name);
        stream << ",\"short\":";
        jsonText(stream, area.shortName);
        stream << '}';
    });
    out << ",\"entries\":[";
    // Для журнала сначала идут последние добавленные оценки.
    for (auto index = data.entries.size(); index > 0; --index) {
        if (index != data.entries.size()) out << ',';
        const auto* previous = index > 1 ? &data.entries[index - 2] : nullptr;
        jsonEntry(out, data.entries[index - 1], previous);
    }
    out << ']';
    const auto writeGoals = [&](bool done) {
        out << '[';
        bool first = true;
        for (auto it = data.goals.rbegin(); it != data.goals.rend(); ++it) {
            if (it->done != done) continue;
            if (!first) out << ',';
            out << "{\"id\":" << it->id << ",\"area\":" << it->area
                << ",\"done\":" << (it->done ? "true" : "false") << ",\"title\":";
            jsonText(out, it->title);
            out << '}';
            first = false;
        }
        out << ']';
    };
    out << ",\"activeGoals\":";
    writeGoals(false);
    out << ",\"doneGoals\":";
    writeGoals(true);
    out << '}';
    return out.str();
}

std::string error(std::string_view code) {
    std::ostringstream out;
    out << "{\"error\":";
    jsonText(out, code);
    out << '}';
    return out.str();
}

const Entry* findEntry(const Data& data, int id) {
    const auto entry = std::find_if(data.entries.begin(), data.entries.end(), [id](const Entry& item) {
        return id == item.id;
    });
    return entry == data.entries.end() ? nullptr : &*entry;
}

std::string comparisonResult(const Data& data, int a, int b) {
    const auto* current = findEntry(data, a);
    const auto* previous = findEntry(data, b);
    if (!current || !previous || a == b) return error("comparison");

    std::ostringstream out;
    jsonComparison(out, current->scores, previous->scores);
    return out.str();
}

std::string trendResult(const Data& data, int area) {
    if (area != -1 && !validArea(area)) return error("area");
    std::ostringstream out;
    out << "{\"points\":";
    jsonArray(out, trend(data, area), [](std::ostream& stream, const Point& point) {
        stream << "{\"time\":" << point.time << ",\"value\":" << point.value << '}';
    });
    out << '}';
    return out.str();
}

std::string run(int directory, Action action, int a, int b, const Scores& scores, const std::string& text) {
    const std::lock_guard<std::mutex> lock(storageMutex);
    Data data;
    if (!loadData(directory, data)) return error("read");

    switch (action) {
        case Action::Read: return snapshot(data);
        case Action::Compare: return comparisonResult(data, a, b);
        case Action::Trend: return trendResult(data, a);
        case Action::Summarize: {
            if (!validScores(scores)) return error("scores");
            std::ostringstream out;
            out << '{';
            jsonSummary(out, scores);
            jsonPrevious(out, scores, data.entries.empty() ? nullptr : &data.entries.back());
            out << '}';
            return out.str();
        }
        case Action::AddEntry: {
            if (!validScores(scores)) return error("scores");
            if (!validFocus(a)) return error("area");
            if (textLength(text) > noteLimit) return error("note");
            if (data.entries.size() >= recordLimit) return error("limit");
            const auto time = std::chrono::system_clock::now().time_since_epoch();
            addEntry(data, scores, trim(text), std::chrono::duration_cast<std::chrono::milliseconds>(time).count(), a);
            break;
        }
        case Action::SetFocus:
            if (!validFocus(b)) return error("area");
            if (!setFocus(data, a, b)) return error("entry");
            break;
        case Action::SaveGoal: {
            auto title = trim(text);
            if (title.empty() || textLength(title) > titleLimit) return error("title");
            if (!validArea(b)) return error("area");
            if (a == 0 && data.goals.size() >= recordLimit) return error("limit");
            if (!saveGoal(data, a, b, std::move(title))) return error("missing");
            break;
        }
        case Action::ToggleGoal:
            if (!toggleGoal(data, a)) return error("missing");
            break;
        case Action::RemoveGoal:
            if (!removeGoal(data, a)) return error("missing");
            break;
        default: return error("request");
    }

    if (!saveData(directory, data)) return error("write");
    return snapshot(data);
}

jbyteArray jsonBytes(JNIEnv* env, const std::string& result) {
    if (result.size() > std::size_t(std::numeric_limits<jsize>::max())) return nullptr;
    const auto length = static_cast<jsize>(result.size());
    auto response = env->NewByteArray(length);
    if (!response || env->ExceptionCheck()) return nullptr;
    env->SetByteArrayRegion(response, 0, length, reinterpret_cast<const jbyte*>(result.data()));
    return env->ExceptionCheck() ? nullptr : response;
}

}
}

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_apvpw_contour_NativeStore_request(
    JNIEnv* env, jobject, jint directory, jint action, jint a, jint b, jintArray input, jbyteArray rawText
) {
    using namespace contour;
    try {
        Scores scores{};
        if (action == static_cast<int>(Action::AddEntry) || action == static_cast<int>(Action::Summarize)) {
            if (!input || env->GetArrayLength(input) != areaCount) return jsonBytes(env, error("scores"));
            std::array<jint, areaCount> values{};
            env->GetIntArrayRegion(input, 0, areaCount, values.data());
            if (env->ExceptionCheck()) return nullptr;
            std::copy(values.begin(), values.end(), scores.begin());
        }

        std::string text;
        if (rawText) {
            const auto size = env->GetArrayLength(rawText);
            if (size > 65536) {
                return jsonBytes(env, error(action == static_cast<int>(Action::AddEntry) ? "note" : "title"));
            }
            text.resize(static_cast<std::size_t>(size));
            env->GetByteArrayRegion(rawText, 0, size, reinterpret_cast<jbyte*>(text.data()));
            if (env->ExceptionCheck()) return nullptr;
        }
        return jsonBytes(env, run(directory, static_cast<Action>(action), a, b, scores, text));
    } catch (...) {
        if (env->ExceptionCheck()) return nullptr;
        // Исключения C++ не пересекают границу JNI.
        return jsonBytes(env, "{\"error\":\"native\"}");
    }
}
