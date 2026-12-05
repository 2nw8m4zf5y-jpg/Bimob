#include "bimob/geometry_integrity.hpp"
#include <iostream>
int main() {
    double ax{}, ay{}, bx{}, by{}, cx{}, cy{}, dx{}, dy{};
    while (std::cin >> ax >> ay >> bx >> by >> cx >> cy >> dx >> dy) {
        const nagaplas::geometry::Segment2d first{{ax, ay}, {bx, by}};
        const nagaplas::geometry::Segment2d second{{cx, cy}, {dx, dy}};
        std::cout << static_cast<int>(nagaplas::geometry::classify_intersection(first, second)) << '\n';
    }
    return std::cin.eof() ? 0 : 2;
}
