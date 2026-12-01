#pragma once

#include "bimob/geometry_integrity.hpp"
#include "bimob/model.hpp"

#include <cstddef>
#include <string>
#include <vector>

namespace bimob {

enum class TopologyJunctionKind {
    FreeEnd,
    StraightJoin,
    LCorner,
    TJunction,
    XCrossing,
    MultiNode
};

enum class TopologyIssueCode {
    InvalidWall,
    DuplicateWallId,
    DuplicateSegment,
    CollinearOverlap,
    SelfIntersection,
    InvalidSnapTolerance
};

struct TopologyNode final {
    ModelId id;
    Point2 point;
    std::vector<ModelId> wallIds;
    std::size_t degree{};
};

struct TopologyEdge final {
    ModelId id;
    ModelId wallId;
    ModelId startNodeId;
    ModelId endNodeId;
    double tStart{};
    double tEnd{1.0};
};

struct TopologyJunction final {
    ModelId nodeId;
    TopologyJunctionKind kind{TopologyJunctionKind::FreeEnd};
    std::vector<ModelId> wallIds;
    std::vector<ModelId> edgeIds;
};

struct TopologyIssue final {
    TopologyIssueCode code{TopologyIssueCode::InvalidWall};
    std::vector<ModelId> wallIds;
    nagaplas::geometry::ErrorCode integrityCode{nagaplas::geometry::ErrorCode::None};
    std::string message;
};

struct WallTopologyGraph final {
    std::vector<TopologyNode> nodes;
    std::vector<TopologyEdge> edges;
    std::vector<TopologyJunction> junctions;
    std::vector<TopologyIssue> issues;
    nagaplas::geometry::IntegrityReport integrity;
    double snapToleranceMeters{1e-3};
};

// Projects finite, non-zero wall axes into a deterministic graph. This is a read-only
// projection: Project::walls is never modified. Geometry integrity is reported separately
// from topology, so diagnosable crossings/overlaps do not discard the graph.
[[nodiscard]] WallTopologyGraph build_wall_topology_graph(
    const Project& project,
    double snapToleranceMeters = 1e-3);

} // namespace bimob
