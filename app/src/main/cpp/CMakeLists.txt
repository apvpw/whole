cmake_minimum_required(VERSION 3.22.1)
project(contour LANGUAGES CXX)

add_library(contour SHARED balance.cpp storage.cpp bridge.cpp)
target_compile_features(contour PRIVATE cxx_std_17)
target_compile_options(contour PRIVATE -Wall -Wextra -Wpedantic)
set_target_properties(contour PROPERTIES CXX_EXTENSIONS OFF)
