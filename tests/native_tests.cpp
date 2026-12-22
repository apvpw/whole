#include "balance.h"
#include "storage.h"

#include <cstdlib>
#include <fcntl.h>
#include <filesystem>
#include <iostream>
#include <string>
#include <unistd.h>

using namespace contour;

void check(bool passed, const char* message) {
    if (passed) return;
    std::cerr << message << '\n';
    std::exit(1);
}

int main() {
    const Scores first{8, 6, 8, 4, 4, 7, 7, 8};
    const Scores second{9, 6, 7, 5, 4, 7, 8, 8};
    check(validScores(first) && !validScores(Scores{}) &&
          !validScores(Scores{11, 6, 8, 4, 4, 7, 7, 8}), "Проверка границ оценок");

    const auto result = analyze(first);
    check(result.average == 6.5 && result.low == std::vector<int>{3, 4} &&
          result.high == std::vector<int>{0, 2, 7}, "Среднее и равные крайние оценки");
    check(analyze(Scores{3, 3, 3, 3, 3, 3, 3, 3}).low.empty(), "Ровное колесо");
    const auto plan = guidance(first);
    check(plan.suggested == std::vector<int>{3, 4} && plan.general.empty(), "Советы по низким оценкам");
    check(guidance(Scores{9, 9, 9, 9, 9, 9, 9, 9}).suggested.empty() &&
          !guidance(Scores{9, 9, 9, 9, 9, 9, 9, 9}).general.empty(), "Совет при равных баллах");
    check(guidance(Scores{2, 6, 8, 8, 8, 8, 8, 8}).tips[0] !=
          guidance(Scores{9, 6, 8, 8, 8, 8, 8, 8}).tips[0], "Совет зависит от балла");
    check(textLength("Бег 🏃") == 5, "Длина строки UTF-8");

    Data original;
    const std::string note = "Новая строка\n«Заметка» \"в кавычках\" \\";
    addEntry(original, first, note, 1'750'000'100'000);
    addEntry(original, second, "Повторная оценка", 1'750'000'000'000);
    check(original.entries.front().focus == -1 && original.entries.back().focus == -1,
          "Фокус не назначается автоматически");
    check(setFocus(original, original.entries.front().id, 0) &&
          !setFocus(original, original.entries.front().id, 8), "Выбор и валидация фокуса");
    const auto comparison = compare(original.entries.back().scores, original.entries.front().scores);
    check(comparison.average == 0.25 && comparison.changes == Scores{1, 0, -1, 1, 0, 0, 1, 0},
          "Разница двух оценок");

    const auto summary = trend(original, -1);
    const auto health = trend(original, 0);
    check(summary.size() == 2 && summary[0].value == 6.75 && summary[1].value == 6.5 &&
          health[0].time < health[1].time && health[0].value == 9 && health[1].value == 8,
          "Хронология графика среднего балла и здоровье");

    check(saveGoal(original, 0, 4, "Погулять после обеда"), "Создание цели");
    const int id = original.goals.front().id;
    check(toggleGoal(original, id) && original.goals.front().done, "Завершение цели");
    check(saveGoal(original, id, 0, "Выделить час на прогулку") &&
          original.goals.front().done && original.goals.front().area == 0, "Изменение цели с сохранением статуса");
    check(!toggleGoal(original, 9000), "Несуществующая цель");

    std::string pattern = (std::filesystem::temp_directory_path() / "contour-test-XXXXXX").string();
    const char* path = mkdtemp(pattern.data());
    check(path != nullptr, "Временный каталог");
    const int directory = open(path, O_RDONLY | O_DIRECTORY);
    check(directory >= 0, "Открытие каталога");
    Data loaded;
    check(loadData(directory, loaded) && loaded.entries.empty() && loaded.goals.empty(), "Первый запуск");
    check(saveData(directory, original) && loadData(directory, loaded), "Повторное открытие данных");
    check(loaded.entries.size() == 2 && loaded.entries.front().note == note &&
          loaded.entries.back().scores == second && loaded.goals.size() == 1 &&
          loaded.goals.front().done && loaded.goals.front().title == "Выделить час на прогулку" &&
          loaded.entries.front().focus == 0 && loaded.entries.back().focus == -1,
          "Сохранение оценок, заметок и целей");
    check(setFocus(loaded, loaded.entries.front().id, -1) &&
          saveData(directory, loaded) && loadData(directory, loaded) &&
          loaded.entries.front().focus == -1, "Удаление фокуса");
    check(toggleGoal(loaded, id) && !loaded.goals.front().done && removeGoal(loaded, id) &&
          saveData(directory, loaded) && loadData(directory, loaded) && loaded.goals.empty(), "Возврат в работу и удаление");
    const int file = openat(directory, "contour-v1.txt", O_WRONLY | O_TRUNC);
    check(file >= 0 && write(file, "BROKEN", 6) == 6, "Запись повреждённого файла для проверки");
    close(file);
    check(!loadData(directory, loaded) && loaded.entries.size() == 2, "Повреждённый файл не сбрасывает данные");
    const std::string legacy = "CONTOUR1 1 1\n1 1750000000000 8 6 8 4 4 7 7 8 \"Old note\"\n1 4 0 \"Old goal\"\n";
    const int oldFile = openat(directory, "contour-v1.txt", O_WRONLY | O_TRUNC);
    check(oldFile >= 0 && write(oldFile, legacy.data(), legacy.size()) == static_cast<ssize_t>(legacy.size()),
          "Запись тестовых данных версии 1");
    close(oldFile);
    check(loadData(directory, loaded) && loaded.entries.size() == 1 && loaded.entries.front().focus == -1 &&
          loaded.entries.front().note == "Old note" && loaded.goals.size() == 1 &&
          loaded.goals.front().title == "Old goal", "Чтение старого формата без назначения фокуса");
    check(setFocus(loaded, 1, 6) && saveData(directory, loaded) && loadData(directory, loaded) &&
          loaded.entries.front().focus == 6, "Запись и чтение после обновления формата");
    close(directory);
    std::filesystem::remove_all(path);
    std::cout << "Проверки нативной логики прошли\n";
}
