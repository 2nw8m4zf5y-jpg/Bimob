#include "bimob/wall_topology.hpp"

#include <algorithm>
#include <cassert>
#include <cmath>
#include <limits>
#include <iostream>
#include <string>
#include <vector>

namespace {
using namespace bimob;

Wall makeWall(std::string id, Point2 start, Point2 end, double thickness = 0.2,
              ModelId levelId = ModelId{}) {
    return {ModelId{std::move(id)}, WallAxis{start, end}, Meters{2.7}, Meters{thickness}, std::move(levelId)};
}

Project makeProject(std::vector<Wall> walls) {
    Project project;
    project.id = ModelId{"project-1"};
    project.name = "Topology test";
    project.walls = CowVector<Wall>{std::move(walls)};
    return project;
}

const TopologyJunction* junctionAt(const WallTopologyGraph& graph, double x, double y) {
    for (const TopologyJunction& junction : graph.junctions) {
        const auto node = std::find_if(graph.nodes.begin(), graph.nodes.end(), [&](const TopologyNode& item) {
            return item.id == junction.nodeId;
        });
        if (node != graph.nodes.end() && std::abs(node->point.x.value - x) <= 1e-9
            && std::abs(node->point.y.value - y) <= 1e-9) {
            return &junction;
        }
    }
    return nullptr;
}

const TopologyNode* nodeAt(const WallTopologyGraph& graph, double x, double y) {
    for (const TopologyNode& node : graph.nodes) {
        if (std::abs(node.point.x.value - x) <= 1e-9
            && std::abs(node.point.y.value - y) <= 1e-9) {
            return &node;
        }
    }
    return nullptr;
}

bool hasIssue(const WallTopologyGraph& graph, TopologyIssueCode code) {
    return std::any_of(graph.issues.begin(), graph.issues.end(), [&](const TopologyIssue& issue) {
        return issue.code == code;
    });
}

void singleWallFreeEnds() {
    const Project project = makeProject({makeWall("wall-a", {Meters{0}, Meters{0}}, {Meters{3}, Meters{0}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(graph.nodes.size() == 2U);
    assert(graph.edges.size() == 1U);
    assert(graph.junctions.size() == 2U);
    assert(graph.edges.front().tStart == 0.0);
    assert(graph.edges.front().tEnd == 1.0);
    assert(graph.junctions[0].kind == TopologyJunctionKind::FreeEnd);
    assert(graph.junctions[1].kind == TopologyJunctionKind::FreeEnd);
    assert(graph.integrity.is_valid);
    assert(graph.issues.empty());
}

void rectangleCorners() {
    const Project project = makeProject({
        makeWall("wall-a", {Meters{0}, Meters{0}}, {Meters{4}, Meters{0}}),
        makeWall("wall-b", {Meters{4}, Meters{0}}, {Meters{4}, Meters{3}}),
        makeWall("wall-c", {Meters{4}, Meters{3}}, {Meters{0}, Meters{3}}),
        makeWall("wall-d", {Meters{0}, Meters{3}}, {Meters{0}, Meters{0}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(graph.nodes.size() == 4U);
    assert(graph.edges.size() == 4U);
    assert(graph.junctions.size() == 4U);
    for (const TopologyJunction& junction : graph.junctions) {
        assert(junction.kind == TopologyJunctionKind::LCorner);
    }
    assert(graph.integrity.is_valid);
}

void tJunctionHasExactSplitParameter() {
    const Project project = makeProject({
        makeWall("wall-main", {Meters{0}, Meters{0}}, {Meters{4}, Meters{0}}),
        makeWall("wall-branch", {Meters{2}, Meters{0}}, {Meters{2}, Meters{2}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(graph.nodes.size() == 4U);
    assert(graph.edges.size() == 3U);
    const TopologyNode* junctionNode = nodeAt(graph, 2.0, 0.0);
    const TopologyJunction* junction = junctionAt(graph, 2.0, 0.0);
    assert(junctionNode != nullptr);
    assert(junctionNode->degree == 3U);
    assert(junction != nullptr);
    assert(junction->kind == TopologyJunctionKind::TJunction);
    std::size_t mainSegments = 0U;
    for (const TopologyEdge& edge : graph.edges) {
        if (edge.wallId.value == "wall-main") {
            ++mainSegments;
            assert((edge.tStart == 0.0 && edge.tEnd == 0.5)
                || (edge.tStart == 0.5 && edge.tEnd == 1.0));
        }
    }
    assert(mainSegments == 2U);
    assert(graph.integrity.is_valid);
}

void xCrossingPreserved() {
    const Project project = makeProject({
        makeWall("wall-diagonal-a", {Meters{-2}, Meters{-2}}, {Meters{2}, Meters{2}}),
        makeWall("wall-diagonal-b", {Meters{-2}, Meters{2}}, {Meters{2}, Meters{-2}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    const TopologyNode* crossingNode = nodeAt(graph, 0.0, 0.0);
    const TopologyJunction* crossing = junctionAt(graph, 0.0, 0.0);
    assert(crossingNode != nullptr);
    assert(crossingNode->degree == 4U);
    assert(crossing != nullptr);
    assert(crossing->kind == TopologyJunctionKind::XCrossing);
    assert(graph.nodes.size() == 5U);
    assert(graph.edges.size() == 4U);
    assert(!graph.integrity.is_valid);
    assert(graph.integrity.error_code == nagaplas::geometry::ErrorCode::SelfIntersection);
    assert(hasIssue(graph, TopologyIssueCode::SelfIntersection));
    for (const TopologyEdge& edge : graph.edges) {
        assert(edge.tStart == 0.0 || edge.tStart == 0.5);
        assert(edge.tEnd == 0.5 || edge.tEnd == 1.0);
    }
}

void thicknessDoesNotChangeTopology() {
    const Project project = makeProject({
        makeWall("wall-a", {Meters{-1}, Meters{0}}, {Meters{1}, Meters{0}}, 0.1),
        makeWall("wall-b", {Meters{0}, Meters{-1}}, {Meters{0}, Meters{1}}, 0.35)});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(graph.nodes.size() == 5U);
    assert(graph.edges.size() == 4U);
    const TopologyJunction* crossing = junctionAt(graph, 0.0, 0.0);
    assert(crossing != nullptr && crossing->kind == TopologyJunctionKind::XCrossing);
}

void overlapsAndDuplicatesKeepProjection() {
    const Project project = makeProject({
        makeWall("wall-overlap-a", {Meters{0}, Meters{0}}, {Meters{4}, Meters{0}}),
        makeWall("wall-overlap-b", {Meters{2}, Meters{0}}, {Meters{6}, Meters{0}}),
        makeWall("wall-duplicate", {Meters{0}, Meters{0}}, {Meters{4}, Meters{0}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(!graph.nodes.empty());
    assert(!graph.edges.empty());
    assert(!graph.integrity.is_valid);
    assert(hasIssue(graph, TopologyIssueCode::DuplicateSegment));
    assert(hasIssue(graph, TopologyIssueCode::CollinearOverlap));
}

void invalidWallsAreOmittedWithoutDroppingValidWalls() {
    const double nan = std::numeric_limits<double>::quiet_NaN();
    const Project project = makeProject({
        makeWall("wall-nan", {Meters{nan}, Meters{0}}, {Meters{1}, Meters{0}}),
        makeWall("wall-zero", {Meters{2}, Meters{2}}, {Meters{2}, Meters{2}}),
        makeWall("wall-good", {Meters{0}, Meters{4}}, {Meters{3}, Meters{4}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project);
    assert(graph.nodes.size() == 2U);
    assert(graph.edges.size() == 1U);
    assert(hasIssue(graph, TopologyIssueCode::InvalidWall));
    assert(!graph.integrity.is_valid);
}

void endpointSnapIsDeterministic() {
    const Project project = makeProject({
        makeWall("wall-a", {Meters{0}, Meters{0}}, {Meters{1}, Meters{0}}),
        makeWall("wall-b", {Meters{1.0005}, Meters{0}}, {Meters{2}, Meters{0}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project, 0.001);
    assert(graph.nodes.size() == 3U);
    const TopologyNode* snapped = nodeAt(graph, 1.0, 0.0);
    assert(snapped != nullptr);
    assert(snapped->degree == 2U);
    const TopologyJunction* join = junctionAt(graph, 1.0, 0.0);
    assert(join != nullptr && join->kind == TopologyJunctionKind::StraightJoin);
}

void invalidToleranceFallsBackAndReports() {
    const Project project = makeProject({makeWall("wall-a", {Meters{0}, Meters{0}}, {Meters{1}, Meters{0}})});
    const WallTopologyGraph graph = build_wall_topology_graph(project, -1.0);
    assert(graph.snapToleranceMeters == 0.001);
    assert(hasIssue(graph, TopologyIssueCode::InvalidSnapTolerance));
    assert(graph.nodes.size() == 2U);
}

void levelIsolationPreventsCrossLevelIntersectionsAndSnaps() {
    const Project project = makeProject({
        makeWall("level-a-horizontal", {Meters{0}, Meters{0}}, {Meters{2}, Meters{0}}, 0.2, ModelId{"level-a"}),
        makeWall("level-b-crossing", {Meters{1}, Meters{-1}}, {Meters{1}, Meters{1}}, 0.2, ModelId{"level-b"}),
        makeWall("level-b-near-end", {Meters{0.0005}, Meters{0}}, {Meters{0.0005}, Meters{1}}, 0.2, ModelId{"level-b"})
    });
    const WallTopologyGraph graph = build_wall_topology_graph(project, 0.001);
    assert(graph.nodes.size() == 6U);
    assert(graph.edges.size() == 3U);
    for (const TopologyNode& node : graph.nodes) {
        bool hasLevelA = false;
        bool hasLevelB = false;
        for (const ModelId& wallId : node.wallIds) {
            hasLevelA = hasLevelA || wallId.value == "level-a-horizontal";
            hasLevelB = hasLevelB || wallId.value == "level-b-crossing" || wallId.value == "level-b-near-end";
        }
        assert(!(hasLevelA && hasLevelB));
    }
}

void permutationDoesNotChangeIdsOrGraph() {
    const std::vector<Wall> walls{
        makeWall("wall-a", {Meters{0}, Meters{0}}, {Meters{4}, Meters{0}}),
        makeWall("wall-b", {Meters{2}, Meters{0}}, {Meters{2}, Meters{2}}),
        makeWall("wall-c", {Meters{0}, Meters{2}}, {Meters{4}, Meters{2}})};
    const Project first = makeProject(walls);
    const Project second = makeProject({walls[2], walls[0], walls[1]});
    const WallTopologyGraph lhs = build_wall_topology_graph(first);
    const WallTopologyGraph rhs = build_wall_topology_graph(second);
    assert(lhs.nodes.size() == rhs.nodes.size());
    assert(lhs.edges.size() == rhs.edges.size());
    assert(lhs.junctions.size() == rhs.junctions.size());
    assert(lhs.issues.size() == rhs.issues.size());
    for (std::size_t i = 0; i < lhs.nodes.size(); ++i) {
        assert(lhs.nodes[i].id == rhs.nodes[i].id);
        assert(lhs.nodes[i].point == rhs.nodes[i].point);
        assert(lhs.nodes[i].wallIds == rhs.nodes[i].wallIds);
        assert(lhs.nodes[i].degree == rhs.nodes[i].degree);
    }
    for (std::size_t i = 0; i < lhs.edges.size(); ++i) {
        assert(lhs.edges[i].id == rhs.edges[i].id);
        assert(lhs.edges[i].wallId == rhs.edges[i].wallId);
        assert(lhs.edges[i].startNodeId == rhs.edges[i].startNodeId);
        assert(lhs.edges[i].endNodeId == rhs.edges[i].endNodeId);
        assert(lhs.edges[i].tStart == rhs.edges[i].tStart);
        assert(lhs.edges[i].tEnd == rhs.edges[i].tEnd);
    }
    for (std::size_t i = 0; i < lhs.junctions.size(); ++i) {
        assert(lhs.junctions[i].nodeId == rhs.junctions[i].nodeId);
        assert(lhs.junctions[i].kind == rhs.junctions[i].kind);
        assert(lhs.junctions[i].wallIds == rhs.junctions[i].wallIds);
        assert(lhs.junctions[i].edgeIds == rhs.junctions[i].edgeIds);
    }
}

} // namespace

int main() {
    singleWallFreeEnds();
    rectangleCorners();
    tJunctionHasExactSplitParameter();
    xCrossingPreserved();
    thicknessDoesNotChangeTopology();
    overlapsAndDuplicatesKeepProjection();
    invalidWallsAreOmittedWithoutDroppingValidWalls();
    endpointSnapIsDeterministic();
    levelIsolationPreventsCrossLevelIntersectionsAndSnaps();
    invalidToleranceFallsBackAndReports();
    permutationDoesNotChangeIdsOrGraph();
    std::cout << "wall topology contract tests passed\n";
}
