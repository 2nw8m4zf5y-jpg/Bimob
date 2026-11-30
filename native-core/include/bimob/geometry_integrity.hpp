#pragma once
#include <string>
#include <vector>
namespace nagaplas::geometry {
inline constexpr double kMinSegmentLengthMm=1.0;
inline constexpr double kEpsilonMm=1e-6;
inline constexpr double kSnapToleranceMm=1.0;
inline constexpr double kMaxCoordinateMm=1e12;
struct Point2d { double x{}, y{}; };
struct Segment2d { Point2d a, b; };
struct WallSegmentSpec { std::string id; Segment2d axis; double thickness_mm{}, height_mm{}; };
enum class IntersectionKind { Disjoint, ProperIntersection, EndpointTouch, CollinearOverlap };
enum class ErrorCode { None, InvalidId, NonFinite, CoordinateOutOfBounds, SegmentTooShort, InvalidThickness, InvalidHeight, DuplicateId, SelfIntersection, DuplicateSegment, CollinearOverlap };
struct IntegrityReport { bool is_valid{true}; ErrorCode error_code{ErrorCode::None}; std::string diagnostic; std::vector<std::string> problem_ids; };
double length(const Segment2d&) noexcept;
IntersectionKind classify_intersection(const Segment2d&, const Segment2d&) noexcept;
IntegrityReport validate_wall(const WallSegmentSpec&);
IntegrityReport validate_segments(const std::vector<WallSegmentSpec>&);
IntegrityReport validate_contour(const std::vector<Point2d>&, bool closed=true);
}
