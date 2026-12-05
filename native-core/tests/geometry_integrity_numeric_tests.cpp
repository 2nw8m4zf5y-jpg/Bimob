#include "bimob/geometry_integrity.hpp"

#include <cassert>
#include <cmath>
#include <iostream>
#include <limits>

int main() {
    using nagaplas::geometry::IntersectionKind;
    using nagaplas::geometry::Segment2d;
    using nagaplas::geometry::Point2d;
    using nagaplas::geometry::classify_intersection;
    using nagaplas::geometry::length;

    const double subnormal = std::numeric_limits<double>::denorm_min();
    assert(subnormal > 0.0);

    // hypot must preserve a representable subnormal result instead of
    // underflowing the squared components to zero.
    const Segment2d one_subnormal{{0.0, 0.0}, {subnormal, 0.0}};
    assert(length(one_subnormal) == subnormal);

    // Exact 3-4-5 relation at the subnormal scale.
    const Segment2d three_four_five{
        {0.0, 0.0}, {3.0 * subnormal, 4.0 * subnormal}};
    assert(length(three_four_five) == 5.0 * subnormal);

    // Squaring 1e-200 components directly would underflow; hypot remains
    // positive and in the mathematically valid interval.
    const Segment2d tiny_diagonal{{0.0, 0.0}, {1e-200, 1e-200}};
    const double diagonal_length = length(tiny_diagonal);
    assert(std::isfinite(diagonal_length));
    assert(diagonal_length > 1e-200);
    assert(diagonal_length < 2e-200);

    // Classifier intentionally treats sub-epsilon segments as degenerate.
    const Segment2d subnormal_point{{0.0, 0.0}, {subnormal, 0.0}};
    const Segment2d origin_point{{0.0, 0.0}, {0.0, 0.0}};
    assert(classify_intersection(subnormal_point, origin_point)
           == IntersectionKind::EndpointTouch);

    // Two subnormal points are within the configured 1e-6 mm tolerance.
    const Segment2d nearby_point{
        {2.0 * subnormal, 0.0}, {2.0 * subnormal, 0.0}};
    assert(classify_intersection(subnormal_point, nearby_point)
           == IntersectionKind::EndpointTouch);

    // Tiny, epsilon-degenerate segments separated by more than epsilon.
    const Segment2d tiny_horizontal{{0.0, 0.0}, {1e-200, 0.0}};
    const Segment2d tiny_offset{{0.0, 2e-6}, {1e-200, 2e-6}};
    assert(classify_intersection(tiny_horizontal, tiny_offset)
           == IntersectionKind::Disjoint);

    // A representable subnormal offset is below epsilon and therefore
    // classified as a tolerance contact for a non-degenerate first segment.
    const Segment2d horizontal{{0.0, 0.0}, {1e-5, 0.0}};
    const Segment2d subnormal_offset{
        {5e-6, subnormal}, {5e-6, 1e-200}};
    assert(classify_intersection(horizontal, subnormal_offset)
           == IntersectionKind::EndpointTouch);

    std::cout << "geometry underflow/numeric boundary tests passed\n";
    return 0;
}
