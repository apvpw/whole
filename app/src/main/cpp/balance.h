#pragma once

#include <array>
#include <string>
#include <string_view>
#include <vector>

namespace contour {

constexpr int areaCount = 8;
using Scores = std::array<int, areaCount>;

struct Area {
    const char* name;
    const char* shortName;
    const char* advice;
};

extern const std::array<Area, areaCount> areas;

struct Entry {
    int id;
    long long time;
    Scores scores;
    std::string note;
};

struct Goal {
    int id;
    int area;
    bool done;
    std::string title;
};

struct Data {
    std::vector<Entry> entries;
    std::vector<Goal> goals;
};

struct Balance {
    double average;
    std::vector<int> low;
    std::vector<int> high;
};

struct Comparison {
    double average;
    Scores changes;
};

struct Point {
    long long time;
    double value;
};

bool validScores(const Scores& scores);
bool validArea(int area);
std::string trim(std::string_view text);
std::size_t textLength(std::string_view text);
Balance analyze(const Scores& scores);
Comparison compare(const Scores& current, const Scores& previous);
std::vector<Point> trend(const Data& data, int area);
void addEntry(Data& data, const Scores& scores, std::string note, long long time);
bool saveGoal(Data& data, int id, int area, std::string title);
bool toggleGoal(Data& data, int id);
bool removeGoal(Data& data, int id);

}
