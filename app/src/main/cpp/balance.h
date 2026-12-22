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
    std::array<const char*, 3> advice;
};

extern const std::array<Area, areaCount> areas;

struct Entry {
    int id;
    long long time;
    Scores scores;
    std::string note;
    int focus = -1;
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

struct Guidance {
    std::array<std::string_view, areaCount> tips;
    std::vector<int> suggested;
    std::string_view general;
};

bool validScores(const Scores& scores);
bool validArea(int area);
bool validFocus(int area);
std::string trim(std::string_view text);
std::size_t textLength(std::string_view text);
Balance analyze(const Scores& scores);
Guidance guidance(const Scores& scores);
Comparison compare(const Scores& current, const Scores& previous);
std::vector<Point> trend(const Data& data, int area);
void addEntry(Data& data, const Scores& scores, std::string note, long long time, int focus = -1);
bool setFocus(Data& data, int id, int focus);
bool saveGoal(Data& data, int id, int area, std::string title);
bool toggleGoal(Data& data, int id);
bool removeGoal(Data& data, int id);

}
