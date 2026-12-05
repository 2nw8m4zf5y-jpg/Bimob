#include "bimob/geometry_integrity.hpp"

#include <cassert>
#include <cmath>
#include <iostream>
#include <limits>
#include <vector>

int main() {
    using nagaplas::geometry::IntersectionKind;
    using nagaplas::geometry::Segment2d;
    using nagaplas::geometry::Point2d;
    using nagaplas::geometry::classify_intersection;
    using nagaplas::geometry::length;
    using nagaplas::geometry::WallSegmentSpec;
    using nagaplas::geometry::ErrorCode;
    using nagaplas::geometry::validate_wall;
    using nagaplas::geometry::validate_segments;
    using nagaplas::geometry::validate_contour;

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

    // Public validators must reject underflow-scale geometry as too short,
    // not accidentally accept it as a valid wall/contour.
    const WallSegmentSpec tiny_wall{
        "tiny", {{0.0, 0.0}, {subnormal, 0.0}}, 100.0, 2700.0};
    const auto tiny_wall_report = validate_wall(tiny_wall);
    assert(!tiny_wall_report.is_valid);
    assert(tiny_wall_report.error_code == ErrorCode::SegmentTooShort);

    const auto tiny_segments_report = validate_segments(std::vector<WallSegmentSpec>{tiny_wall});
    assert(!tiny_segments_report.is_valid);
    assert(tiny_segments_report.error_code == ErrorCode::SegmentTooShort);

    const std::vector<Point2d> tiny_contour{
        {0.0, 0.0}, {subnormal, 0.0}, {0.0, 2.0}};
    const auto tiny_contour_report = validate_contour(tiny_contour, true);
    assert(!tiny_contour_report.is_valid);
    assert(tiny_contour_report.error_code == ErrorCode::SegmentTooShort);

    // The exact 1 mm lower wall-length boundary remains accepted.
    const WallSegmentSpec one_mm_wall{
        "one-mm", {{0.0, 0.0}, {1.0, 0.0}}, 100.0, 2700.0};
    const auto one_mm_report = validate_wall(one_mm_wall);
    assert(one_mm_report.is_valid);
    assert(one_mm_report.error_code == ErrorCode::None);

    // Non-finite inputs are rejected before numeric geometry proceeds.
    const WallSegmentSpec nan_wall{
        "nan-wall", {{0.0, 0.0}, {std::numeric_limits<double>::quiet_NaN(), 0.0}},
        100.0, 2700.0};
    const auto nan_report = validate_wall(nan_wall);
    assert(!nan_report.is_valid);
    assert(nan_report.error_code == ErrorCode::NonFinite);

    std::cout << "geometry underflow/numeric boundary tests passed\n";
    return 0;
}
