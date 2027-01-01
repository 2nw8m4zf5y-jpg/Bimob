#include "bimob/wall_topology.hpp"

#include <algorithm>
#include <cmath>
#include <limits>
#include <string>
#include <map>
#include <tuple>
#include <utility>

namespace bimob {
namespace {

using nagaplas::geometry::ErrorCode;
using nagaplas::geometry::IntersectionKind;
using nagaplas::geometry::Point2d;
using nagaplas::geometry::Segment2d;
using nagaplas::geometry::WallSegmentSpec;

constexpr double kMetersToMillimeters = 1000.0;
constexpr double kDefaultSnapToleranceMeters = 1e-3;
constexpr double kParameterEpsilon = 1e-12;

struct WallEntry final {
    Wall wall;
    WallSegmentSpec spec;
    bool graphEligible{};
    bool geometryCoordinatesEligible{};
};

struct Candidate final {
    std::size_t wallIndex{};
    ModelId levelId;
    double t{};
    Point2 point;
    bool endpoint{};
    bool properIntersection{};
    bool detachedEndpoint{};
};

struct Cluster final {
    ModelId levelId;
    Point2 anchor;
    std::vector<std::size_t> candidateIndices;
    bool properIntersection{};
    bool detachedEndpoint{};
    std::size_t detachedWallIndex{};
    double detachedParameter{};
};

int compareDouble(double lhs, double rhs) noexcept {
    const bool lhsNan = std::isnan(lhs);
    const bool rhsNan = std::isnan(rhs);
    if (lhsNan != rhsNan) {
        return lhsNan ? 1 : -1;
    }
    if (lhsNan) {
        return 0;
    }
    if (lhs == rhs) {
        return 0;
    }
    return lhs < rhs ? -1 : 1;
}

bool pointLess(const Point2& lhs, const Point2& rhs) noexcept {
    const int xOrder = compareDouble(lhs.x.value, rhs.x.value);
    return xOrder != 0 ? xOrder < 0 : compareDouble(lhs.y.value, rhs.y.value) < 0;
}

bool wallLess(const Wall& lhs, const Wall& rhs) noexcept {
    const auto& a = lhs.axis;
    const auto& b = rhs.axis;
    const std::tuple<std::string, std::string> lhsIds{lhs.id.value, lhs.levelId.value};
    const std::tuple<std::string, std::string> rhsIds{rhs.id.value, rhs.levelId.value};
    if (lhsIds != rhsIds) {
        return lhsIds < rhsIds;
    }
    const double lhsCoordinates[] = {
        a.start.x.value, a.start.y.value, a.end.x.value, a.end.y.value,
        lhs.thickness.value, lhs.height.value};
    const double rhsCoordinates[] = {
        b.start.x.value, b.start.y.value, b.end.x.value, b.end.y.value,
        rhs.thickness.value, rhs.height.value};
    for (std::size_t i = 0; i < 6U; ++i) {
        const int order = compareDouble(lhsCoordinates[i], rhsCoordinates[i]);
        if (order != 0) {
            return order < 0;
        }
    }
    return false;
}

Point2 pointMeters(Point2d point) noexcept {
    return {Meters{point.x / kMetersToMillimeters}, Meters{point.y / kMetersToMillimeters}};
}

bool finite(Point2d point) noexcept {
    return std::isfinite(point.x) && std::isfinite(point.y);
}

bool supported(Point2d point) noexcept {
    return finite(point) && std::abs(point.x) <= nagaplas::geometry::kMaxCoordinateMm
        && std::abs(point.y) <= nagaplas::geometry::kMaxCoordinateMm;
}

long double cross(Point2d a, Point2d b, Point2d p) noexcept {
    const long double abx = static_cast<long double>(b.x) - static_cast<long double>(a.x);
    const long double aby = static_cast<long double>(b.y) - static_cast<long double>(a.y);
    const long double apx = static_cast<long double>(p.x) - static_cast<long double>(a.x);
    const long double apy = static_cast<long double>(p.y) - static_cast<long double>(a.y);
    return abx * apy - aby * apx;
}

double parameterAt(Point2d point, const Segment2d& segment) noexcept {
    const long double dx = static_cast<long double>(segment.b.x) - static_cast<long double>(segment.a.x);
    const long double dy = static_cast<long double>(segment.b.y) - static_cast<long double>(segment.a.y);
    const long double denominator = dx * dx + dy * dy;
    if (denominator <= 0.0L) {
        return 0.0;
    }
    const long double px = static_cast<long double>(point.x) - static_cast<long double>(segment.a.x);
    const long double py = static_cast<long double>(point.y) - static_cast<long double>(segment.a.y);
    const long double value = (px * dx + py * dy) / denominator;
    return std::clamp(static_cast<double>(value), 0.0, 1.0);
}

bool pointOnSegment(Point2d point, const Segment2d& segment) noexcept {
    if (!finite(point) || !finite(segment.a) || !finite(segment.b)) {
        return false;
    }
    const double length = nagaplas::geometry::length(segment);
    if (length <= nagaplas::geometry::kEpsilonMm) {
        return std::hypot(point.x - segment.a.x, point.y - segment.a.y)
            <= nagaplas::geometry::kEpsilonMm;
    }
    const long double distanceNumerator = std::abs(cross(segment.a, segment.b, point));
    if (distanceNumerator / static_cast<long double>(length)
        > static_cast<long double>(nagaplas::geometry::kEpsilonMm)) {
        return false;
    }
    const long double dx = static_cast<long double>(segment.b.x) - static_cast<long double>(segment.a.x);
    const long double dy = static_cast<long double>(segment.b.y) - static_cast<long double>(segment.a.y);
    const long double px = static_cast<long double>(point.x) - static_cast<long double>(segment.a.x);
    const long double py = static_cast<long double>(point.y) - static_cast<long double>(segment.a.y);
    const long double denominator = dx * dx + dy * dy;
    const long double rawParameter = (px * dx + py * dy) / denominator;
    const long double tolerance = static_cast<long double>(nagaplas::geometry::kEpsilonMm)
        / static_cast<long double>(length);
    return rawParameter >= -tolerance && rawParameter <= 1.0L + tolerance;
}

bool sameSegment(const Segment2d& lhs, const Segment2d& rhs) noexcept {
    const double epsilon = nagaplas::geometry::kEpsilonMm;
    const auto same = [epsilon](Point2d a, Point2d b) {
        return std::hypot(a.x - b.x, a.y - b.y) <= epsilon;
    };
    return (same(lhs.a, rhs.a) && same(lhs.b, rhs.b))
        || (same(lhs.a, rhs.b) && same(lhs.b, rhs.a));
}

std::vector<ModelId> sortedUniqueIds(std::vector<ModelId> ids) {
    std::sort(ids.begin(), ids.end(), [](const ModelId& lhs, const ModelId& rhs) {
        return lhs.value < rhs.value;
    });
    ids.erase(std::unique(ids.begin(), ids.end()), ids.end());
    return ids;
}

void addIssue(WallTopologyGraph& graph, TopologyIssueCode code,
              std::vector<ModelId> wallIds, ErrorCode integrityCode, const char* message) {
    graph.issues.push_back({code, sortedUniqueIds(std::move(wallIds)), integrityCode, message});
}

void addCandidate(std::vector<Candidate>& candidates, std::size_t wallIndex,
                  const ModelId& levelId, double parameter, Point2 point, bool endpoint, bool proper) {
    const double clamped = std::clamp(parameter, 0.0, 1.0);
    candidates.push_back({wallIndex, levelId, clamped, point, endpoint, proper, false});
}

void addEndpointContacts(std::vector<Candidate>& candidates, std::size_t lhsIndex,
                         std::size_t rhsIndex, const ModelId& lhsLevelId, const ModelId& rhsLevelId,
                         const Segment2d& lhs, const Segment2d& rhs) {
    const Point2d lhsEndpoints[] = {lhs.a, lhs.b};
    const Point2d rhsEndpoints[] = {rhs.a, rhs.b};
    for (const Point2d point : lhsEndpoints) {
        if (pointOnSegment(point, rhs)) {
            addCandidate(candidates, lhsIndex, lhsLevelId, parameterAt(point, lhs), pointMeters(point), true, false);
            addCandidate(candidates, rhsIndex, rhsLevelId, parameterAt(point, rhs), pointMeters(point), true, false);
        }
    }
    for (const Point2d point : rhsEndpoints) {
        if (pointOnSegment(point, lhs)) {
            addCandidate(candidates, lhsIndex, lhsLevelId, parameterAt(point, lhs), pointMeters(point), true, false);
            addCandidate(candidates, rhsIndex, rhsLevelId, parameterAt(point, rhs), pointMeters(point), true, false);
        }
    }
}

bool properIntersectionPoint(const Segment2d& lhs, const Segment2d& rhs,
                            Point2d& point, double& lhsT, double& rhsT) noexcept {
    const long double rx = static_cast<long double>(lhs.b.x) - static_cast<long double>(lhs.a.x);
    const long double ry = static_cast<long double>(lhs.b.y) - static_cast<long double>(lhs.a.y);
    const long double sx = static_cast<long double>(rhs.b.x) - static_cast<long double>(rhs.a.x);
    const long double sy = static_cast<long double>(rhs.b.y) - static_cast<long double>(rhs.a.y);
    const long double qpx = static_cast<long double>(rhs.a.x) - static_cast<long double>(lhs.a.x);
    const long double qpy = static_cast<long double>(rhs.a.y) - static_cast<long double>(lhs.a.y);
    const long double denominator = rx * sy - ry * sx;
    if (denominator == 0.0L) {
        return false;
    }
    const long double t = (qpx * sy - qpy * sx) / denominator;
    const long double u = (qpx * ry - qpy * rx) / denominator;
    if (!(t > 0.0L && t < 1.0L && u > 0.0L && u < 1.0L)) {
        return false;
    }
    const long double x = static_cast<long double>(lhs.a.x) + t * rx;
    const long double y = static_cast<long double>(lhs.a.y) + t * ry;
    point = {static_cast<double>(x), static_cast<double>(y)};
    lhsT = static_cast<double>(t);
    rhsT = static_cast<double>(u);
    return finite(point) && std::isfinite(lhsT) && std::isfinite(rhsT);
}

ModelId numberedId(const char* prefix, std::size_t number) {
    return {std::string(prefix) + std::to_string(number)};
}

TopologyJunctionKind classifyJunction(std::size_t degree, bool properCrossing,
                                      const std::vector<Point2>& directions) noexcept {
    if (degree <= 1U) {
        return TopologyJunctionKind::FreeEnd;
    }
    if (degree == 2U) {
        if (directions.size() == 2U) {
            const double dot = directions[0].x.value * directions[1].x.value
                + directions[0].y.value * directions[1].y.value;
            const double crossValue = directions[0].x.value * directions[1].y.value
                - directions[0].y.value * directions[1].x.value;
            if (dot < 0.0 && std::abs(crossValue) <= 1e-6) {
                return TopologyJunctionKind::StraightJoin;
            }
        }
        return TopologyJunctionKind::LCorner;
    }
    if (degree == 3U) {
        return TopologyJunctionKind::TJunction;
    }
    if (degree == 4U && properCrossing) {
        return TopologyJunctionKind::XCrossing;
    }
    return TopologyJunctionKind::MultiNode;
}

} // namespace

WallTopologyGraph build_wall_topology_graph(const Project& project, double snapToleranceMeters) {
    WallTopologyGraph graph;
    if (!std::isfinite(snapToleranceMeters) || snapToleranceMeters < 0.0) {
        addIssue(graph, TopologyIssueCode::InvalidSnapTolerance, {}, ErrorCode::None,
                 "Snap tolerance must be finite and non-negative; the default tolerance is used.");
        snapToleranceMeters = kDefaultSnapToleranceMeters;
    }
    graph.snapToleranceMeters = snapToleranceMeters;

    std::vector<Wall> orderedWalls(project.walls.begin(), project.walls.end());
    std::sort(orderedWalls.begin(), orderedWalls.end(), wallLess);

    std::vector<WallEntry> walls;
    walls.reserve(orderedWalls.size());
    std::vector<WallSegmentSpec> integritySpecs;
    integritySpecs.reserve(orderedWalls.size());
    std::map<std::string, std::size_t> idCounts;

    for (const Wall& wall : orderedWalls) {
        const Point2d startMm{
            wall.axis.start.x.value * kMetersToMillimeters,
            wall.axis.start.y.value * kMetersToMillimeters};
        const Point2d endMm{
            wall.axis.end.x.value * kMetersToMillimeters,
            wall.axis.end.y.value * kMetersToMillimeters};
        WallSegmentSpec spec{wall.id.value, {startMm, endMm},
            wall.thickness.value * kMetersToMillimeters,
            wall.height.value * kMetersToMillimeters};
        const double lengthMeters = wall.axis.length().value;
        const bool coordinatesFinite = wall.axis.start.finite() && wall.axis.end.finite()
            && finite(startMm) && finite(endMm);
        const bool graphEligible = coordinatesFinite && std::isfinite(lengthMeters) && lengthMeters > 0.0;
        const bool geometryCoordinatesEligible = supported(startMm) && supported(endMm);
        const auto report = nagaplas::geometry::validate_wall(spec);
        if (!report.is_valid) {
            addIssue(graph, TopologyIssueCode::InvalidWall, {wall.id}, report.error_code,
                     report.diagnostic.c_str());
        }
        ++idCounts[wall.id.value];
        integritySpecs.push_back(spec);
        walls.push_back({wall, std::move(spec), graphEligible, geometryCoordinatesEligible});
    }

    for (const auto& entry : idCounts) {
        if (entry.second > 1U) {
            addIssue(graph, TopologyIssueCode::DuplicateWallId, {ModelId{entry.first}},
                     ErrorCode::DuplicateId, "Wall IDs are not unique.");
        }
    }

    graph.integrity = nagaplas::geometry::validate_segments(integritySpecs);

    std::vector<Candidate> candidates;
    for (std::size_t wallIndex = 0; wallIndex < walls.size(); ++wallIndex) {
        const WallEntry& wall = walls[wallIndex];
        if (!wall.graphEligible) {
            continue;
        }
        addCandidate(candidates, wallIndex, wall.wall.levelId, 0.0, wall.wall.axis.start, true, false);
        addCandidate(candidates, wallIndex, wall.wall.levelId, 1.0, wall.wall.axis.end, true, false);
    }

    for (std::size_t lhsIndex = 0; lhsIndex < walls.size(); ++lhsIndex) {
        const WallEntry& lhsWall = walls[lhsIndex];
        if (!lhsWall.graphEligible || !lhsWall.geometryCoordinatesEligible) {
            continue;
        }
        for (std::size_t rhsIndex = lhsIndex + 1U; rhsIndex < walls.size(); ++rhsIndex) {
            const WallEntry& rhsWall = walls[rhsIndex];
            if (!rhsWall.graphEligible || !rhsWall.geometryCoordinatesEligible
                || lhsWall.wall.levelId != rhsWall.wall.levelId) {
                continue;
            }
            const Segment2d& lhs = lhsWall.spec.axis;
            const Segment2d& rhs = rhsWall.spec.axis;
            const IntersectionKind kind = nagaplas::geometry::classify_intersection(lhs, rhs);
            if (kind == IntersectionKind::Disjoint) {
                continue;
            }
            if (sameSegment(lhs, rhs)) {
                addIssue(graph, TopologyIssueCode::DuplicateSegment,
                         {lhsWall.wall.id, rhsWall.wall.id}, ErrorCode::DuplicateSegment,
                         "Walls occupy the same segment.");
            } else if (kind == IntersectionKind::CollinearOverlap) {
                addIssue(graph, TopologyIssueCode::CollinearOverlap,
                         {lhsWall.wall.id, rhsWall.wall.id}, ErrorCode::CollinearOverlap,
                         "Collinear wall axes overlap.");
            } else if (kind == IntersectionKind::ProperIntersection) {
                addIssue(graph, TopologyIssueCode::SelfIntersection,
                         {lhsWall.wall.id, rhsWall.wall.id}, ErrorCode::SelfIntersection,
                         "Proper wall-axis crossing is reported by integrity validation.");
                Point2d intersectionMm{};
                double lhsT{};
                double rhsT{};
                if (properIntersectionPoint(lhs, rhs, intersectionMm, lhsT, rhsT)) {
                    const Point2 intersectionMeters = pointMeters(intersectionMm);
                    addCandidate(candidates, lhsIndex, lhsWall.wall.levelId, lhsT, intersectionMeters, false, true);
                    addCandidate(candidates, rhsIndex, rhsWall.wall.levelId, rhsT, intersectionMeters, false, true);
                }
            }
            if (kind == IntersectionKind::EndpointTouch || kind == IntersectionKind::CollinearOverlap
                || sameSegment(lhs, rhs)) {
                addEndpointContacts(candidates, lhsIndex, rhsIndex, lhsWall.wall.levelId, rhsWall.wall.levelId, lhs, rhs);
            }
        }
    }

    const auto isDetachedEndpoint=[&](const ModelId&wallId,bool atEnd){return std::any_of(project.detachedWallEndpoints.begin(),project.detachedWallEndpoints.end(),[&](const DetachedWallEndpoint&d){return d.wallId==wallId&&d.atEnd==atEnd;});};
    for(auto&candidate:candidates){if(!candidate.endpoint)continue;if(candidate.t<=kParameterEpsilon&&isDetachedEndpoint(walls[candidate.wallIndex].wall.id,false))candidate.detachedEndpoint=true;else if(candidate.t>=1.0-kParameterEpsilon&&isDetachedEndpoint(walls[candidate.wallIndex].wall.id,true))candidate.detachedEndpoint=true;}

    std::sort(candidates.begin(), candidates.end(), [&](const Candidate& lhs, const Candidate& rhs) {
        if (pointLess(lhs.point, rhs.point)) {
            return true;
        }
        if (pointLess(rhs.point, lhs.point)) {
            return false;
        }
        const std::string& lhsId = walls[lhs.wallIndex].wall.id.value;
        const std::string& rhsId = walls[rhs.wallIndex].wall.id.value;
        if (lhsId != rhsId) {
            return lhsId < rhsId;
        }
        if (lhs.wallIndex != rhs.wallIndex) {
            return lhs.wallIndex < rhs.wallIndex;
        }
        if (lhs.t != rhs.t) {
            return lhs.t < rhs.t;
        }
        if (lhs.endpoint != rhs.endpoint) {
            return lhs.endpoint;
        }
        if(lhs.detachedEndpoint!=rhs.detachedEndpoint)return lhs.detachedEndpoint&&!rhs.detachedEndpoint;
        return lhs.properIntersection && !rhs.properIntersection;
    });

    std::vector<Cluster> clusters;
    for (std::size_t candidateIndex = 0; candidateIndex < candidates.size(); ++candidateIndex) {
        const Candidate& candidate = candidates[candidateIndex];
        std::size_t selectedCluster = clusters.size();
        for (std::size_t clusterIndex = 0; clusterIndex < clusters.size(); ++clusterIndex) {
            const Cluster& cluster = clusters[clusterIndex];
            if (candidate.levelId != cluster.levelId || candidate.detachedEndpoint != cluster.detachedEndpoint
                || (candidate.detachedEndpoint && (candidate.wallIndex != cluster.detachedWallIndex || std::abs(candidate.t-cluster.detachedParameter)>kParameterEpsilon))
                || candidate.point.x.value - cluster.anchor.x.value > snapToleranceMeters) {
                continue;
            }
            const double distance = std::hypot(candidate.point.x.value - cluster.anchor.x.value,
                candidate.point.y.value - cluster.anchor.y.value);
            if (distance <= snapToleranceMeters) {
                selectedCluster = clusterIndex;
                break;
            }
        }
        if (selectedCluster == clusters.size()) {
            clusters.push_back({candidate.levelId, candidate.point, {}, candidate.properIntersection, candidate.detachedEndpoint, candidate.wallIndex, candidate.t});
        }
        Cluster& cluster = clusters[selectedCluster];
        cluster.candidateIndices.push_back(candidateIndex);
        cluster.properIntersection = cluster.properIntersection || candidate.properIntersection;
    }

    graph.nodes.reserve(clusters.size());
    std::vector<std::vector<std::pair<double, std::size_t>>> wallNodeParameters(walls.size());
    for (std::size_t clusterIndex = 0; clusterIndex < clusters.size(); ++clusterIndex) {
        const Cluster& cluster = clusters[clusterIndex];
        std::vector<ModelId> nodeWallIds;
        for (const std::size_t candidateIndex : cluster.candidateIndices) {
            const Candidate& candidate = candidates[candidateIndex];
            nodeWallIds.push_back(walls[candidate.wallIndex].wall.id);
            wallNodeParameters[candidate.wallIndex].push_back({candidate.t, clusterIndex});
        }
        graph.nodes.push_back({numberedId("node-", clusterIndex + 1U), cluster.anchor,
                               sortedUniqueIds(std::move(nodeWallIds)), 0U});
    }

    std::vector<std::vector<std::size_t>> incidentEdgeIndices(graph.nodes.size());
    std::vector<std::vector<ModelId>> incidentWallIds(graph.nodes.size());
    std::vector<bool> properCrossingNodes(graph.nodes.size(), false);
    for (std::size_t clusterIndex = 0; clusterIndex < clusters.size(); ++clusterIndex) {
        properCrossingNodes[clusterIndex] = clusters[clusterIndex].properIntersection;
    }

    for (std::size_t wallIndex = 0; wallIndex < walls.size(); ++wallIndex) {
        auto& parameters = wallNodeParameters[wallIndex];
        std::sort(parameters.begin(), parameters.end(), [](const auto& lhs, const auto& rhs) {
            if (lhs.first != rhs.first) {
                return lhs.first < rhs.first;
            }
            return lhs.second < rhs.second;
        });
        parameters.erase(std::unique(parameters.begin(), parameters.end(), [](const auto& lhs, const auto& rhs) {
            return lhs.second == rhs.second || std::abs(lhs.first - rhs.first) <= kParameterEpsilon;
        }), parameters.end());
        for (std::size_t index = 1; index < parameters.size(); ++index) {
            const auto& previous = parameters[index - 1U];
            const auto& current = parameters[index];
            if (previous.second == current.second || current.first - previous.first <= kParameterEpsilon) {
                continue;
            }
            const std::size_t edgeIndex = graph.edges.size();
            const TopologyEdge edge{
                numberedId("edge-", edgeIndex + 1U),
                walls[wallIndex].wall.id,
                graph.nodes[previous.second].id,
                graph.nodes[current.second].id,
                previous.first,
                current.first};
            graph.edges.push_back(edge);
            incidentEdgeIndices[previous.second].push_back(edgeIndex);
            incidentEdgeIndices[current.second].push_back(edgeIndex);
            incidentWallIds[previous.second].push_back(edge.wallId);
            incidentWallIds[current.second].push_back(edge.wallId);
        }
    }

    for (std::size_t nodeIndex = 0; nodeIndex < graph.nodes.size(); ++nodeIndex) {
        TopologyNode& node = graph.nodes[nodeIndex];
        node.degree = incidentEdgeIndices[nodeIndex].size();
        std::vector<ModelId> nodeWallIds = incidentWallIds[nodeIndex];
        node.wallIds = sortedUniqueIds(std::move(nodeWallIds));
        std::vector<ModelId> edgeIds;
        std::vector<Point2> directions;
        for (const std::size_t edgeIndex : incidentEdgeIndices[nodeIndex]) {
            const TopologyEdge& edge = graph.edges[edgeIndex];
            edgeIds.push_back(edge.id);
            const ModelId& otherNodeId = edge.startNodeId == node.id ? edge.endNodeId : edge.startNodeId;
            const auto other = std::find_if(graph.nodes.begin(), graph.nodes.end(), [&](const TopologyNode& item) {
                return item.id == otherNodeId;
            });
            if (other != graph.nodes.end()) {
                const double dx = other->point.x.value - node.point.x.value;
                const double dy = other->point.y.value - node.point.y.value;
                const double length = std::hypot(dx, dy);
                if (length > 0.0 && std::isfinite(length)) {
                    directions.push_back({Meters{dx / length}, Meters{dy / length}});
                }
            }
        }
        graph.junctions.push_back({node.id,
            classifyJunction(node.degree, properCrossingNodes[nodeIndex], directions),
            node.wallIds, std::move(edgeIds)});
    }

    std::sort(graph.issues.begin(), graph.issues.end(), [](const TopologyIssue& lhs, const TopologyIssue& rhs) {
        if (lhs.code != rhs.code) {
            return lhs.code < rhs.code;
        }
        if (lhs.wallIds != rhs.wallIds) {
            return std::lexicographical_compare(lhs.wallIds.begin(), lhs.wallIds.end(),
                rhs.wallIds.begin(), rhs.wallIds.end(), [](const ModelId& a, const ModelId& b) {
                    return a.value < b.value;
                });
        }
        if (lhs.integrityCode != rhs.integrityCode) {
            return lhs.integrityCode < rhs.integrityCode;
        }
        return lhs.message < rhs.message;
    });
    graph.issues.erase(std::unique(graph.issues.begin(), graph.issues.end(), [](const TopologyIssue& lhs,
        const TopologyIssue& rhs) {
        return lhs.code == rhs.code && lhs.wallIds == rhs.wallIds
            && lhs.integrityCode == rhs.integrityCode && lhs.message == rhs.message;
    }), graph.issues.end());

    return graph;
}

} // namespace bimob
