#include "balance.h"

#include <algorithm>
#include <cctype>
#include <numeric>

namespace contour {

const std::array<Area, areaCount> areas{{
    {"Здоровье", "Здоровье", {
        "Выберите одну посильную привычку на эту неделю: например, короткую прогулку.",
        "Найдите время для привычки, которая помогает вам чувствовать себя лучше.",
        "Сохраните привычки, которые уже помогают вам чувствовать себя хорошо."
    }},
    {"Работа и учёба", "Работа", {
        "Выберите одну важную задачу и выделите 20 минут, чтобы спокойно начать её.",
        "Распределите основные задачи на неделю и оставьте время на отдых.",
        "Отметьте, какие рабочие привычки помогают вам справляться с задачами."
    }},
    {"Финансы", "Финансы", {
        "Запишите расходы за неделю, чтобы понять, куда уходят деньги.",
        "Выберите одну статью расходов, за которой хотите следить внимательнее.",
        "Продолжайте регулярно проверять бюджет и планировать важные траты."
    }},
    {"Отношения", "Близкие", {
        "Напишите близкому человеку, с которым давно не общались.",
        "Выделите время для разговора или встречи с близкими.",
        "Поддерживайте общение и не забывайте говорить близким, что цените их."
    }},
    {"Отдых", "Отдых", {
        "Запланируйте свободный вечер без рабочих и учебных дел.",
        "Выделите хотя бы небольшой перерыв для занятия, которое вам нравится.",
        "Сохраните время для отдыха в расписании следующей недели."
    }},
    {"Развитие", "Развитие", {
        "Выберите один интересный навык и попробуйте практиковаться 15 минут.",
        "Выделите регулярное время на обучение тому, что вам интересно.",
        "Подведите итог недавнему прогрессу и выберите следующий шаг."
    }},
    {"Дом и быт", "Дом", {
        "Выберите одно небольшое домашнее дело, которое сможете выполнить сегодня.",
        "Упростите одну бытовую задачу, которая часто отнимает время.",
        "Сохраните удобные привычки и уделите внимание тому, что делает дом комфортным."
    }},
    {"Эмоции", "Эмоции", {
        "Запишите, что сегодня отняло силы и что помогло их восстановить.",
        "В конце дня найдите несколько минут, чтобы описать своё настроение.",
        "Отметьте занятия и обстоятельства, которые поддерживают ваше настроение."
    }}
}};

bool validScores(const Scores& scores) {
    return std::all_of(scores.begin(), scores.end(), [](int score) { return score >= 1 && score <= 10; });
}

bool validArea(int area) {
    return area >= 0 && area < areaCount;
}

bool validFocus(int focus) {
    return focus == -1 || validArea(focus);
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

Guidance guidance(const Scores& scores) {
    Guidance result{};
    for (int area = 0; area < areaCount; ++area) {
        const int level = scores[area] <= 4 ? 0 : (scores[area] <= 7 ? 1 : 2);
        result.tips[area] = areas[area].advice[level];
    }

    const auto bounds = std::minmax_element(scores.begin(), scores.end());
    if (*bounds.first == *bounds.second) {
        if (*bounds.first <= 4) {
            result.general = "Начните с одного небольшого, посильного действия в любой сфере.";
        } else if (*bounds.first <= 7) {
            result.general = "Выберите одну сферу и попробуйте улучшить её небольшими шагами.";
        } else {
            result.general = "Сохраните привычки, которые помогают вам поддерживать баланс.";
        }
        return result;
    }

    std::array<int, areaCount> order{};
    std::iota(order.begin(), order.end(), 0);
    std::stable_sort(order.begin(), order.end(), [&](int left, int right) {
        return scores[left] < scores[right];
    });
    result.suggested = {order[0], order[1]};
    return result;
}

Comparison compare(const Scores& current, const Scores& previous) {
    Comparison result{analyze(current).average - analyze(previous).average, {}};
    for (int area = 0; area < areaCount; ++area) {
        result.changes[area] = current[area] - previous[area];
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

void addEntry(Data& data, const Scores& scores, std::string note, long long time, int focus) {
    const int id = data.entries.empty() ? 1 : data.entries.back().id + 1;
    data.entries.push_back({id, time, scores, std::move(note), focus});
}

bool setFocus(Data& data, int id, int focus) {
    if (!validFocus(focus)) return false;
    for (auto& entry : data.entries) {
        if (entry.id == id) {
            entry.focus = focus;
            return true;
        }
    }
    return false;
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
