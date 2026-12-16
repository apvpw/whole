#pragma once

#include "balance.h"

namespace contour {

constexpr int noteLimit = 500;
constexpr int titleLimit = 100;
constexpr int recordLimit = 5000;

bool loadData(int directory, Data& data);
bool saveData(int directory, const Data& data);

}
