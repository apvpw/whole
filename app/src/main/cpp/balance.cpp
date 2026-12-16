#include "balance.h"

#include <algorithm>
#include <cctype>
#include <numeric>

namespace contour {

const std::array<Area, areaCount> areas{{
    {"Здоровье", "Здоровье", "Выберите одну привычку на неделю. Например, гуляйте 15 минут после обеда."},
    {"Работа и учёба", "Работа", "Запишите одну важную задачу и выделите время, чтобы спокойно начать её."},
    {"Финансы", "Финансы", "Посмотрите расходы за неделю и выберите одну статью, которую хотите изменить."},
    {"Отношения", "Близкие", "Договоритесь о встрече или звонке с человеком, с которым давно не общались."},
    {"Отдых", "Отдых", "Внесите в календарь свободный вечер и оставьте его без рабочих дел."},
    {"Развитие", "Развитие", "Выберите навык, который хотите улучшить, и выделите 20 минут на практику."},
    {"Дом и быт", "Дом", "Выберите один угол дома, который хотите привести в порядок на этой неделе."},
    {"Эмоции", "Эмоции", "Запишите, что сегодня отняло силы и что помогло их восстановить."}
}};

bool validScores(const Scores& scores) {
    return std::all_of(scores.begin(), scores.end(), [](int score) { return score >= 1 && score <= 10; });
}

bool validArea(int area) {
    return area >= 0 && area < areaCount;
}

std::string trim(std::string_view text) {
    constexpr std::string_view spaces = " \t\n\r\f\v";
    const auto start = text.find_first_not_of(spaces);
    if (start == std::string_view::npos) return {};
    return std::string(text.substr(start, text.find_last_not_of(spaces) - start + 1));
}

std::size_t textLength(std::string_view text) {
    // Kotlin передаёт UTF-8. Продолжения многобайтовых символов не увеличивают длину.
    return std::count_if(text.begin(), text.end(), [](unsigned char c) { return (c & 0xC0) != 0x80; });
}

Balance analyze(const Scores& scores) {
    const int total = std::accumulate(scores.begin(), scores.end(), 0);
    const auto bounds = std::minmax_element(scores.begin(), scores.end());
    Balance result{double(total) / areaCount, {}, {}};
    if (*bounds.first == *bounds.second) return result;

    for (int area = 0; area < areaCount; ++area) {
        if (scores[area] == *bounds.first) result.low.push_back(area);
        if (scores[area] == *bounds.second) result.high.push_back(area);
    }
    return result;
}

Comparison compare(const Entry& current, const Entry& previous) {
    Comparison result{analyze(current.scores).average - analyze(previous.scores).average, {}};
    for (int area = 0; area < areaCount; ++area) {
        result.changes[area] = current.scores[area] - previous.scores[area];
    }
    return result;
}

std::vector<Point> trend(const Data& data, int area) {
    std::vector<Point> points;
    points.reserve(data.entries.size());
    // Оценки хранятся в порядке добавления. График использует время замера.
    for (const auto& entry : data.entries) {
        const double value = validArea(area) ? entry.scores[area] : analyze(entry.scores).average;
        points.push_back({entry.time, value});
    }
    std::stable_sort(points.begin(), points.end(), [](const Point& first, const Point& second) {
        return first.time < second.time;
    });
    return points;
}

void addEntry(Data& data, const Scores& scores, std::string note, long long time) {
    const int id = data.entries.empty() ? 1 : data.entries.back().id + 1;
    data.entries.push_back({id, time, scores, std::move(note)});
}

bool saveGoal(Data& data, int id, int area, std::string title) {
    if (id == 0) {
        const int nextId = data.goals.empty() ? 1 : data.goals.back().id + 1;
        data.goals.push_back({nextId, area, false, std::move(title)});
        return true;
    }
    for (auto& goal : data.goals) {
        if (goal.id == id) {
            goal.area = area;
            goal.title = std::move(title);
            return true;
        }
    }
    return false;
}

bool toggleGoal(Data& data, int id) {
    for (auto& goal : data.goals) {
        if (goal.id == id) {
            goal.done = !goal.done;
            return true;
        }
    }
    return false;
}

bool removeGoal(Data& data, int id) {
    const auto item = std::find_if(data.goals.begin(), data.goals.end(), [id](const Goal& goal) {
        return goal.id == id;
    });
    if (item == data.goals.end()) return false;
    data.goals.erase(item);
    return true;
}

}
