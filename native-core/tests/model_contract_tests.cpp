#include "bimob/engine.hpp"
#include "bimob/wall_topology.hpp"
#include <set>
#include "bimob/canonical_json.hpp"
#include <algorithm>
#include <cassert>
#include <chrono>
#include <cmath>
#include <iostream>
#include <limits>
#include <stdexcept>
using namespace bimob;
Project fixture(){return Project{ModelId{"p"},"Project",{Wall{ModelId{"w1"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},ModelId{}}}, {}, {}, {}, {}, {}};}
Mutation addWall(){return [](const Project&p){auto c=p;c.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{0},Meters{1}},Point2{Meters{1},Meters{1}}},Meters{2.7},Meters{.2},ModelId{}});return Result<Project>::success(std::move(c));};}
Mutation removeWall(){return [](const Project&p){auto c=p;c.walls.erase(std::remove_if(c.walls.begin(),c.walls.end(),[](const Wall&w){return w.id.value=="w2";}),c.walls.end());return Result<Project>::success(std::move(c));};}
void g1Contracts(){assert(ModelId{"project-1"}.valid());assert(!ModelId{"bad\nname"}.valid());auto p=fixture();assert(validate(p).empty());assert(p.walls[0].axis.length().value==2.0);assert(kCoordinateEpsilon==1e-9&&kMinWallLength==1e-6);p.walls[0].axis.end=p.walls[0].axis.start;assert(validate(p).front().code==ValidationCode::ZeroLengthWall);}
void commandHistoryAndRollback(){CommandBus bus(fixture());auto initial=bus.snapshot();auto added=bus.execute(addWall());assert(added.ok()&&added.value()->revision->number==1);assert(bus.snapshot()->project->walls.size()==2);assert(bus.snapshot()->wallEntities->front()==initial->wallEntities->front());assert(bus.execute(removeWall()).ok()&&bus.snapshot()->project->walls.size()==1);assert(bus.undo().ok()&&bus.snapshot()->project->walls.size()==2);assert(bus.undo().ok()&&bus.snapshot()->project->walls.size()==1);assert(bus.redo().ok()&&bus.snapshot()->project->walls.size()==2);auto before=bus.snapshot();auto invalid=bus.execute([](const Project&p){auto c=p;c.walls[0].thickness.value=-1;return Result<Project>::success(c);});assert(!invalid.ok()&&invalid.error()->code==ErrorCode::ValidationFailed);assert(bus.snapshot()==before);}
void gestureCoalescing(){CommandBus bus(fixture());for(int i=0;i<20;i++){auto update=[i](const Project&p){auto c=p;c.walls[0].axis.start.x.value=i;c.walls[0].axis.end.x.value=i+2;return Result<Project>::success(c);};auto r=bus.execute(update,{},"drag-1");assert(r.ok());}assert(bus.undoDepth()==1&&bus.snapshot()->number==20);assert(bus.undo().ok()&&bus.snapshot()->project->walls[0].axis.start.x.value==0);assert(bus.redo().ok()&&bus.snapshot()->project->walls[0].axis.start.x.value==19);}
void budgets(){EngineLimits l;auto g=admitEdges({},{{"a","b"}},l);assert(g.ok());l.graph_nodes=1;auto r=admitEdges({},{{"a","b"}},l);assert(!r.ok()&&r.error()->code==ErrorCode::EngineLimitExceeded&&r.error()->budget=="graph_nodes"&&r.error()->actual==2&&r.error()->limit==1&&r.error()->nodeId.empty());l=EngineLimits{};l.graph_edges=0;r=admitEdges({},{{"a","b"}},l);assert(!r.ok()&&r.error()->budget=="graph_edges"&&r.error()->actual==1&&r.error()->limit==0);l=EngineLimits{};l.dependency_depth=1;r=admitEdges({},{{"a","b"}},l);assert(!r.ok()&&r.error()->budget=="dependency_depth"&&r.error()->actual==2&&r.error()->limit==1&&r.error()->nodeId.empty());l=EngineLimits{};l.fan_out=1;g=admitEdges({},{{"s","a"},{"s","b"}},l);assert(g.ok());auto e=recompute(*g.value(),{"s"},fixture(),{},EvaluatorRegistry{},l);assert(!e.ok()&&e.error()->budget=="fan_out"&&e.error()->actual==2&&e.error()->limit==1&&e.error()->nodeId=="s");l=EngineLimits{};l.dirty_nodes=1;g=admitEdges({},{{"a","b"}},l);e=recompute(*g.value(),{"a"},fixture(),{},EvaluatorRegistry{},l);assert(!e.ok()&&e.error()->budget=="dirty_nodes"&&e.error()->actual==2&&e.error()->limit==1&&e.error()->nodeId=="b");l=EngineLimits{};l.evaluations=0;g=admitEdges({},{{"a","b"}},l);EvaluatorRegistry registry({{"a",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{1.0});}}});e=recompute(*g.value(),{"a"},fixture(),{},registry,l);assert(!e.ok()&&e.error()->budget=="evaluations"&&e.error()->actual==1&&e.error()->limit==0&&e.error()->nodeId=="a");}
void graphCycleAndEvaluatorFailure(){auto g=admitEdges({},{{"a","b"},{"b","c"}},EngineLimits{});assert(g.ok());auto cyc=admitEdges(*g.value(),{{"c","a"}},EngineLimits{});assert(!cyc.ok()&&cyc.error()->code==ErrorCode::DependencyCycle);auto exact=admitEdges({},{{"A","B"},{"B","C"},{"C","A"}},EngineLimits{});assert(!exact.ok()&&exact.error()->message=="Dependency cycle detected: A -> B -> C -> A"&&exact.error()->nodeId=="A");EvaluatorRegistry bad({{"a",[](const Project&,const DerivedMap&){return Result<DerivedValue>::failure({ErrorCode::CommandFailed,"fixture failure",{}, {},0,0});}}});auto result=recompute(*g.value(),{"a"},fixture(),{},bad,EngineLimits{});assert(!result.ok()&&result.error()->code==ErrorCode::EvaluationFailed);}
void goldenParity(){auto graph=admitEdges({},{{"A","B"},{"B","C"}},EngineLimits{});assert(graph.ok());EvaluatorRegistry base({{"A",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{2.0});}},{"B",[](const Project&,const DerivedMap&in){auto it=in.find("A");if(it==in.end())return Result<DerivedValue>::failure({ErrorCode::EvaluationFailed,"missing direct input",{}, {},0,0});return Result<DerivedValue>::success(DerivedValue{std::get<double>(it->second.data)+3.0});}},{"C",[](const Project&,const DerivedMap&in){return Result<DerivedValue>::success(DerivedValue{std::get<double>(in.at("B").data)*2.0});}}});auto r=recompute(*graph.value(),{"A"},fixture(),{},base,EngineLimits{});assert(r.ok()&&(r.value()->order==std::vector<NodeId>{"A","B","C"}));assert(std::get<double>(r.value()->values.at("A").data)==2&&std::get<double>(r.value()->values.at("B").data)==5&&std::get<double>(r.value()->values.at("C").data)==10);auto local=base.withOverride("B",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{9.0});});auto overrideResult=recompute(*graph.value(),{"A"},fixture(),{},local,EngineLimits{});assert(overrideResult.ok()&&std::get<double>(overrideResult.value()->values.at("C").data)==18);auto unchanged=recompute(*graph.value(),{"A"},fixture(),{},base,EngineLimits{});assert(unchanged.ok()&&std::get<double>(unchanged.value()->values.at("C").data)==10);}
void atomicEngineRollback(){EngineLimits l;l.graph_nodes=1;CommandBus bus(fixture(),l);auto before=bus.snapshot();auto r=bus.transact(addWall(),{{"x","y"}},{"x"});assert(!r.ok()&&r.error()->code==ErrorCode::EngineLimitExceeded&&r.error()->budget=="graph_nodes");assert(bus.snapshot()==before&&bus.undoDepth()==0);}
void stress10k(){constexpr int count=10000;EngineLimits l;l.dependency_depth=10001;std::vector<DependencyEdge>edges;edges.reserve(count+50);for(int i=0;i<count-1;++i)edges.push_back({"n"+std::to_string(i),"n"+std::to_string(i+1)});for(int i=0;i<50;++i)edges.push_back({"n0","f"+std::to_string(i)});auto g=admitEdges({},edges,l);assert(g.ok());std::size_t calls=0;std::map<NodeId,Evaluator>evals;for(const auto&node:g.value()->nodes)evals[node]=[&calls](const Project&,const DerivedMap&){++calls;return Result<DerivedValue>::success(DerivedValue{static_cast<double>(calls)});};auto start=std::chrono::steady_clock::now();auto r=recompute(*g.value(),{"n0"},fixture(),{},EvaluatorRegistry(evals),l);auto ms=std::chrono::duration_cast<std::chrono::milliseconds>(std::chrono::steady_clock::now()-start).count();assert(r.ok()&&r.value()->evaluations==g.value()->nodes.size()&&calls==g.value()->nodes.size()&&r.value()->order.size()==g.value()->nodes.size());std::cout<<"STRESS nodes="<<g.value()->nodes.size()<<" edges="<<g.value()->edges.size()<<" evaluations="<<calls<<" elapsed_ms="<<ms<<"\\n";}
void hostedDeleteCascadeUndo(){Project p=fixture();p.levels.push_back(Level{ModelId{"L1"},"Ground",Meters{0},Meters{3}});p.walls[0].levelId=ModelId{"L1"};p.openings.push_back(Opening{ModelId{"O1"},ModelId{"w1"},OpeningKind::Door,Meters{.1},Meters{.8},Meters{2},Meters{0}});p.catalogInstances.push_back(CatalogInstance{ModelId{"C1"},"fixture",Point2{Meters{1},Meters{1}},0,ModelId{"L1"},ModelId{"w1"},Meters{.5},Meters{.5},Meters{.5},ScalingMode::FreeStretch,DimensionBounds{Meters{.1},Meters{1}},DimensionBounds{Meters{.1},Meters{1}},DimensionBounds{Meters{.1},Meters{1}},"equipment","X"});CommandBus bus(p);auto deleted=bus.execute([](const Project&src){return deleteWallCascade(src,ModelId{"w1"});});assert(deleted.ok()&&bus.snapshot()->project->walls.empty()&&bus.snapshot()->project->openings.empty()&&bus.snapshot()->project->catalogInstances.empty());assert(bus.undo().ok());assert(bus.snapshot()->project->walls.size()==1&&bus.snapshot()->project->openings.size()==1&&bus.snapshot()->project->catalogInstances.size()==1);auto delLevel=bus.execute([](const Project&src){return deleteLevelCascade(src,ModelId{"L1"});});assert(delLevel.ok()&&bus.snapshot()->project->levels.empty()&&bus.snapshot()->project->walls.empty()&&bus.snapshot()->project->openings.empty()&&bus.snapshot()->project->catalogInstances.empty());assert(bus.undo().ok()&&bus.snapshot()->project->levels.size()==1&&bus.snapshot()->project->walls.size()==1);}
void cowStress10k(){Project p=fixture();p.walls.clear();for(int i=0;i<10000;++i)p.walls.push_back(Wall{ModelId{"wall-"+std::to_string(i)},WallAxis{Point2{Meters{static_cast<double>(i)},Meters{0}},Point2{Meters{static_cast<double>(i)+1},Meters{0}}},Meters{2.7},Meters{.2},ModelId{}});Project edited=p;assert(p.walls.sharesStorageWith(edited.walls));edited.walls[5000].height=Meters{3.0};assert(!p.walls.sharesStorageWith(edited.walls)&&p.walls.size()==10000&&p.walls[5000].height.value==2.7&&edited.walls[5000].height.value==3.0);}
void wallJoinMiterClampRegression(){for(double degrees:{15.0,25.0,45.0}){Project p=fixture();const double angle=degrees*std::acos(-1.0)/180.0;p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2+std::cos(angle)},Meters{std::sin(angle)}}},Meters{2.7},Meters{.2},ModelId{}});p.joins.push_back(WallJoin{ModelId{"acute"},ModelId{"w1"},false,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}});auto g=solveWallJoinGeometry(p,p.joins.back());assert(g.ok());for(const auto&v:g.value()->vertices){assert(std::isfinite(v.x.value)&&std::isfinite(v.y.value));assert(std::hypot(v.x.value-2.0,v.y.value)<=.35+1e-9);}}}
void wallJoinCollinearAndNearParallelRegression(){
 constexpr double maxThickness=.2,limit=maxThickness*1.25;
 for(double degrees:{10.0,0.2,179.8,180.0}){
  Project p=fixture();const double radians=degrees*std::acos(-1.0)/180.0;
  p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2+std::cos(radians)},Meters{std::sin(radians)}}},Meters{2.7},Meters{maxThickness},ModelId{}});
  WallJoin join{ModelId{"parallel-hotfix"},ModelId{"w1"},true,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}};
  auto geometry=solveWallJoinGeometry(p,join);assert(geometry.ok());
  for(const auto&vertex:geometry.value()->vertices){
   assert(std::isfinite(vertex.x.value)&&std::isfinite(vertex.y.value));
   assert(std::hypot(vertex.x.value-2.0,vertex.y.value)<=limit+1e-9);
   for(const auto&wall:p.walls){double ax=wall.axis.start.x.value,ay=wall.axis.start.y.value,bx=wall.axis.end.x.value,by=wall.axis.end.y.value,dx=bx-ax,dy=by-ay,denom=dx*dx+dy*dy,t=((vertex.x.value-ax)*dx+(vertex.y.value-ay)*dy)/denom;t=std::clamp(t,0.0,1.0);double ex=ax+t*dx,ey=ay+t*dy;assert(std::hypot(vertex.x.value-ex,vertex.y.value-ey)<=limit+1e-9);}
  }
 }
}
void wallJoinRejectsHostedOpening(){Project p=fixture();p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2},Meters{2}}},Meters{2.7},Meters{.2},ModelId{}});p.joins.push_back(WallJoin{ModelId{"j1"},ModelId{"w1"},true,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}});p.openings.push_back(Opening{ModelId{"O2"},ModelId{"w2"},OpeningKind::Window,Meters{1.4},Meters{.5},Meters{1},Meters{.8}});auto rejected=solveWallJoin(p,ModelId{"w1"},false,Point2{Meters{2},Meters{1.5}});assert(!rejected.ok()&&rejected.error()->code==ErrorCode::ValidationFailed);assert((p.walls[1].axis.start==Point2{Meters{2},Meters{0}}));}
void projectCowSharing(){Project original=fixture();Project candidate=original;assert(original.walls.sharesStorageWith(candidate.walls));candidate.walls[0].height=Meters{3.1};assert(!original.walls.sharesStorageWith(candidate.walls));assert(original.walls[0].height.value==2.7&&candidate.walls[0].height.value==3.1);Project more=original;more.openings.push_back(Opening{ModelId{"new"},ModelId{"w1"},OpeningKind::Door,Meters{0},Meters{.5},Meters{2},Meters{0}});assert(original.openings.empty()&&more.openings.size()==1&&!original.openings.sharesStorageWith(more.openings));}
void historyLimitAndCancel(){CommandBus bus(fixture(),EngineLimits{},EvaluatorRegistry{},HistoryLimits{3});for(int i=0;i<8;++i){auto m=[i](const Project&p){auto c=p;c.name="Project"+std::to_string(i);return Result<Project>::success(std::move(c));};assert(bus.execute(m).ok());}assert(bus.undoDepth()==3);CancellationToken token;token.cancel();auto before=bus.snapshot();auto r=bus.execute(addWall(),{}, {},&token);assert(!r.ok()&&r.error()->code==ErrorCode::Cancelled&&bus.snapshot()==before);auto graph=admitEdges({},{{"a","b"},{"b","c"}},EngineLimits{});assert(graph.ok());EvaluatorRegistry reg({{"a",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{1.});}},{"b",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{2.});}},{"c",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{3.});}}});auto cancelled=recompute(*graph.value(),{"a"},fixture(),{},reg,EngineLimits{},&token);assert(!cancelled.ok()&&cancelled.error()->code==ErrorCode::Cancelled);}
 void wallJoinLevelIsolation(){Project p=fixture();p.levels.push_back(Level{ModelId{"L1"},"Ground",Meters{0},Meters{3}});p.levels.push_back(Level{ModelId{"L2"},"Upper",Meters{3},Meters{3}});p.walls[0].levelId=ModelId{"L1"};p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2},Meters{2}}},Meters{2.7},Meters{.2},ModelId{"L2"}});WallJoin join{ModelId{"j-cross-level"},ModelId{"w1"},true,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}};p.joins.push_back(join);auto issues=validate(p);assert(std::any_of(issues.begin(),issues.end(),[](const auto&i){return i.code==ValidationCode::InvalidWallJoin;}));auto geometry=solveWallJoinGeometry(p,join);assert(!geometry.ok()&&geometry.error()->code==ErrorCode::InvalidArgument);auto moved=solveWallJoin(p,ModelId{"w1"},false,Point2{Meters{3},Meters{0}});assert(!moved.ok()&&moved.error()->code==ErrorCode::ValidationFailed);assert((p.walls[1].axis.start==Point2{Meters{2},Meters{0}}));}
void wallJoinAnchored(){Project p=fixture();p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2},Meters{2}}},Meters{2.7},Meters{.2},ModelId{}});p.joins.push_back(WallJoin{ModelId{"j1"},ModelId{"w1"},true,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}});auto solved=solveWallJoin(p,ModelId{"w1"},false,Point2{Meters{3},Meters{0}});assert(solved.ok());assert((solved.value()->walls[0].axis.end==Point2{Meters{3},Meters{0}}));assert((solved.value()->walls[1].axis.start==Point2{Meters{3},Meters{0}}));assert((solved.value()->walls[1].axis.end==Point2{Meters{2},Meters{2}}));}
void bimEntities(){Project p=fixture();p.levels.push_back(Level{ModelId{"L1"},"Ground",Meters{0},Meters{3}});p.walls[0].levelId=ModelId{"L1"};p.openings.push_back(Opening{ModelId{"O1"},ModelId{"w1"},OpeningKind::Door,Meters{.2},Meters{.8},Meters{2.1},Meters{0}});p.catalogInstances.push_back(CatalogInstance{ModelId{"C1"},"door-asset",Point2{Meters{1},Meters{2}},0,ModelId{"L1"},{},Meters{.9},Meters{.2},Meters{2.1},ScalingMode::Uniform,DimensionBounds{Meters{.5},Meters{1.2}},DimensionBounds{Meters{.1},Meters{.4}},DimensionBounds{Meters{1.8},Meters{2.4}},"door","D-01"});assert(validate(p).empty());p.openings[0].offsetAlongWall=Meters{1.5};auto openingIssues=validate(p);assert(std::any_of(openingIssues.begin(),openingIssues.end(),[](const auto&i){return i.code==ValidationCode::OpeningOutOfBounds;}));p.openings[0].offsetAlongWall=Meters{.2};p.catalogInstances[0].targetWidth=Meters{2};auto catalogIssues=validate(p);assert(std::any_of(catalogIssues.begin(),catalogIssues.end(),[](const auto&i){return i.code==ValidationCode::InvalidCatalogInstance;}));}


void typedGestureCoalescingAcrossEntityKinds(){
 Project p=fixture();
 p.openings.push_back(Opening{ModelId{"G1"},ModelId{"w1"},OpeningKind::Window,Meters{.2},Meters{.5},Meters{1},Meters{.8}});
 p.catalogInstances.push_back(CatalogInstance{ModelId{"G2"},"asset",Point2{Meters{0},Meters{0}},0,ModelId{},ModelId{},Meters{.5},Meters{.5},Meters{.5},ScalingMode::FreeStretch,DimensionBounds{Meters{.1},Meters{1}},DimensionBounds{Meters{.1},Meters{1}},DimensionBounds{Meters{.1},Meters{1}},"furniture",""});
 CommandBus bus(p);
 const auto initial=bus.snapshot();

 // Wall move: multiple updates coalesce; Undo/Redo restores exact states.
 for(int i=1;i<=5;++i)assert(bus.execute(commands::moveWall(ModelId{"w1"},Point2{Meters{1},Meters{0}}),{}, "wall-drag").ok());
 assert(bus.undoDepth()==1);
 assert(bus.undo().ok()&&bus.snapshot()->project->walls[0].axis.start.x.value==0);
 assert(bus.redo().ok()&&bus.snapshot()->project->walls[0].axis.start.x.value==5);

 // Opening move: one history item for the gesture.
 const auto openingBeforeMove=bus.snapshot()->project->openings[0];
 assert(bus.execute(commands::moveOpening(ModelId{"G1"},Meters{.3},Meters{.8}),{}, "opening-drag").ok());
 assert(bus.execute(commands::moveOpening(ModelId{"G1"},Meters{.4},Meters{.8}),{}, "opening-drag").ok());
 assert(bus.undoDepth()==2);
 assert(bus.undo().ok()&&bus.snapshot()->project->openings[0]==openingBeforeMove);
 assert(bus.redo().ok()&&bus.snapshot()->project->openings[0].offsetAlongWall.value==.4);

 // Catalog move: Undo/Redo must restore the position, not just stack depth.
 const auto catalogBeforeMove=bus.snapshot()->project->catalogInstances[0];
 assert(bus.execute(commands::moveCatalogInstance(ModelId{"G2"},Point2{Meters{1},Meters{1}}),{}, "catalog-drag").ok());
 assert(bus.execute(commands::moveCatalogInstance(ModelId{"G2"},Point2{Meters{2},Meters{2}}),{}, "catalog-drag").ok());
 assert(bus.undoDepth()==3);
 assert(bus.undo().ok()&&bus.snapshot()->project->catalogInstances[0]==catalogBeforeMove);
 assert((bus.redo().ok()&&bus.snapshot()->project->catalogInstances[0].position==Point2{Meters{2},Meters{2}}));

 // Wall resize coalesces; Undo restores original length and Redo the final length.
 const double wallLengthBefore=bus.snapshot()->project->walls[0].axis.length().value;
 for(double length:{1.6,1.7,1.8})assert(bus.execute(commands::resizeWall(ModelId{"w1"},Meters{length}),{}, "wall-resize-gesture").ok());
 assert(bus.undoDepth()==4);
 assert(bus.undo().ok()&&bus.snapshot()->project->walls[0].axis.length().value==wallLengthBefore);
 assert(bus.redo().ok()&&std::abs(bus.snapshot()->project->walls[0].axis.length().value-1.8)<1e-9);

 // Opening resize coalesces independently and restores exact width.
 const double openingWidthBefore=bus.snapshot()->project->openings[0].width.value;
 for(double width:{.6,.65,.7})assert(bus.execute(commands::resizeOpening(ModelId{"G1"},Meters{width},Meters{1}),{}, "opening-resize-gesture").ok());
 assert(bus.undoDepth()==5);
 assert(bus.undo().ok()&&bus.snapshot()->project->openings[0].width.value==openingWidthBefore);
 assert(bus.redo().ok()&&bus.snapshot()->project->openings[0].width.value==.7);

 // Catalog resize coalesces independently and restores all target dimensions.
 const auto catalogBeforeResize=bus.snapshot()->project->catalogInstances[0];
 for(double width:{.6,.65,.7})assert(bus.execute(commands::resizeCatalogInstance(ModelId{"G2"},Meters{width},Meters{.5},Meters{.5}),{}, "catalog-resize-gesture").ok());
 assert(bus.undoDepth()==6);
 assert(bus.undo().ok()&&bus.snapshot()->project->catalogInstances[0]==catalogBeforeResize);
 assert(bus.redo().ok()&&bus.snapshot()->project->catalogInstances[0].targetWidth.value==.7);

 // Two separate gestures on the same entity must remain two Undo entries.
 const auto beforeSeparate=bus.snapshot()->project->walls[0];
 assert(bus.execute(commands::moveWall(ModelId{"w1"},Point2{Meters{1},Meters{0}}),{}, "wall-drag-2").ok());
 assert(bus.execute(commands::moveWall(ModelId{"w1"},Point2{Meters{1},Meters{0}}),{}, "wall-drag-3").ok());
 assert(bus.undoDepth()==8);
 assert(bus.undo().ok());
 assert(bus.snapshot()->project->walls[0].axis.start.x.value==beforeSeparate.axis.start.x.value+1);
 assert(bus.undo().ok());
 assert(bus.snapshot()->project->walls[0].axis.start.x.value==beforeSeparate.axis.start.x.value);

 // A rejected command between valid updates must not corrupt the gesture/history.
 const auto openingBeforeInvalidGesture=bus.snapshot()->project->openings[0];
 const auto undoBeforeInvalidGesture=bus.undoDepth();
 assert(bus.execute(commands::resizeOpening(ModelId{"G1"},Meters{.75},Meters{1}),{}, "opening-invalid-gesture").ok());
 const auto beforeInvalid=bus.snapshot();
 const auto undoBeforeInvalid=bus.undoDepth();
 const auto redoBeforeInvalid=bus.redoDepth();
 auto rejected=bus.execute(commands::resizeOpening(ModelId{"G1"},Meters{99},Meters{1}),{}, "opening-invalid-gesture");
 assert(!rejected.ok());
 assert(bus.snapshot()==beforeInvalid&&bus.undoDepth()==undoBeforeInvalid&&bus.redoDepth()==redoBeforeInvalid);
 assert(bus.execute(commands::resizeOpening(ModelId{"G1"},Meters{.8},Meters{1}),{}, "opening-invalid-gesture").ok());
 assert(bus.undoDepth()==undoBeforeInvalidGesture+1);
 assert(bus.undo().ok()&&bus.snapshot()->project->openings[0]==openingBeforeInvalidGesture);
 assert(bus.redo().ok()&&bus.snapshot()->project->openings[0].width.value==.8);
 (void)initial;
}
void typedCommandsAndBatchAtomicity(){
 Project p=fixture();
 CommandBus bus(p);
 auto level=Level{ModelId{"L2"},"Upper",Meters{3},Meters{2.8}};
 auto wall=Wall{ModelId{"w3"},WallAxis{Point2{Meters{0},Meters{3}},Point2{Meters{4},Meters{3}}},Meters{2.8},Meters{.2},ModelId{"L2"}};
 auto opening=Opening{ModelId{"O3"},ModelId{"w3"},OpeningKind::Window,Meters{1},Meters{1},Meters{1},Meters{.8}};
 auto instance=CatalogInstance{ModelId{"C3"},"window-asset",Point2{Meters{1},Meters{3}},0,ModelId{"L2"},ModelId{"w3"},Meters{.5},Meters{.2},Meters{1},ScalingMode::FreeStretch,DimensionBounds{Meters{.1},Meters{1}},DimensionBounds{Meters{.1},Meters{.5}},DimensionBounds{Meters{.5},Meters{2}},"window","W-01"};
 auto success=commands::batch({commands::createLevel(level),commands::createWall(wall),commands::createOpening(opening),commands::createCatalogInstance(instance)});
 auto committed=bus.execute(success);
 assert(committed.ok()&&committed.value()->revision->number==1&&bus.undoDepth()==1);
 assert(bus.snapshot()->project->levels.size()==1&&bus.snapshot()->project->walls.size()==2&&bus.snapshot()->project->openings.size()==1&&bus.snapshot()->project->catalogInstances.size()==1);
 auto failed=commands::batch({commands::moveLevel(ModelId{"L2"},Meters{4}),commands::resizeOpening(ModelId{"O3"},Meters{5},Meters{1})});
 auto before=bus.snapshot();auto rejected=bus.execute(failed);
 assert(!rejected.ok()&&rejected.error()->code==ErrorCode::ValidationFailed&&bus.snapshot()==before&&bus.undoDepth()==1);
 assert(bus.execute(commands::moveCatalogInstance(ModelId{"C3"},Point2{Meters{2},Meters{3}}),{}, "catalog-drag").ok());
 assert(bus.execute(commands::resizeCatalogInstance(ModelId{"C3"},Meters{.6},Meters{.3},Meters{1.2}),{}, "catalog-size").ok());
 assert(bus.execute(commands::moveOpening(ModelId{"O3"},Meters{1.2},Meters{.9}),{}, "opening-drag").ok());
 assert(bus.execute(commands::resizeOpening(ModelId{"O3"},Meters{.8},Meters{1.1}),{}, "opening-size").ok());
 assert(bus.execute(commands::moveWall(ModelId{"w3"},Point2{Meters{1},Meters{0}}),{}, "wall-drag").ok());
 assert(bus.execute(commands::resizeWall(ModelId{"w3"},Meters{3}),{}, "wall-resize").ok());
 assert(bus.execute(commands::moveLevel(ModelId{"L2"},Meters{3.2})).ok());
 assert(bus.execute(commands::resizeLevel(ModelId{"L2"},Meters{3.1})).ok());
 assert(bus.execute(commands::deleteOpening(ModelId{"O3"})).ok());
 assert(bus.execute(commands::deleteCatalogInstance(ModelId{"C3"})).ok());
 assert(bus.execute(commands::deleteWall(ModelId{"w3"})).ok());
 assert(bus.undo().ok()&&bus.snapshot()->project->walls.size()==2);
 assert(bus.execute(commands::deleteLevel(ModelId{"L2"})).ok());
 assert(bus.snapshot()->project->levels.empty());
 assert(bus.undo().ok()&&bus.snapshot()->project->levels.size()==1);
}
void wallThicknessUndoRedoAndValidation(){Project p=fixture();CommandBus bus(p);const double original=bus.snapshot()->project->walls[0].thickness.value;auto changed=bus.execute(commands::setWallThickness(ModelId{"w1"},Meters{0.35}));assert(changed.ok()&&bus.snapshot()->project->walls[0].thickness.value==0.35);assert(bus.undo().ok()&&bus.snapshot()->project->walls[0].thickness.value==original);assert(bus.redo().ok()&&bus.snapshot()->project->walls[0].thickness.value==0.35);auto before=bus.snapshot();assert(!bus.execute(commands::setWallThickness(ModelId{"w1"},Meters{0.01})).ok());assert(bus.snapshot()==before);assert(!bus.execute(commands::setWallThickness(ModelId{"w1"},Meters{5.01})).ok());assert(bus.snapshot()==before);assert(!bus.execute(commands::setWallThickness(ModelId{"missing"},Meters{0.2})).ok());assert(bus.snapshot()==before);}
void wallJoinCommandBusDependencyIntegration(){
 Project p=fixture();
 p.walls.push_back(Wall{ModelId{"w2"},WallAxis{Point2{Meters{2},Meters{0}},Point2{Meters{2},Meters{2}}},Meters{2.7},Meters{.2},ModelId{}});
 p.joins.push_back(WallJoin{ModelId{"j1"},ModelId{"w1"},true,ModelId{"w2"},false,Point2{Meters{2},Meters{0}}});
 p.openings.push_back(Opening{ModelId{"O2"},ModelId{"w2"},OpeningKind::Window,Meters{1.4},Meters{.5},Meters{1},Meters{.8}});
 EvaluatorRegistry registry({
  {"wall:w1:geometry",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{2.0});}},
  {"wall:w2:geometry",[](const Project&,const DerivedMap&){return Result<DerivedValue>::success(DerivedValue{3.0});}},
  {"join:j1:geometry",[](const Project&,const DerivedMap&in){return Result<DerivedValue>::success(DerivedValue{std::get<double>(in.at("wall:w1:geometry").data)+std::get<double>(in.at("wall:w2:geometry").data)});}}
 });
 CommandBus bus(p,EngineLimits{},registry);
 auto moved=bus.execute(commands::moveWallEndpoint(ModelId{"w1"},false,Point2{Meters{3},Meters{0}}));
 assert(moved.ok());
 const auto&project=*bus.snapshot()->project;
 assert((project.walls[0].axis.end==Point2{Meters{3},Meters{0}}));
 assert((project.walls[1].axis.start==Point2{Meters{3},Meters{0}}));
 assert((project.walls[1].axis.end==Point2{Meters{2},Meters{2}}));
 assert(std::get<double>(bus.snapshot()->derived->at("join:j1:geometry").data)==5.0);
 assert(bus.undoDepth()==1);
 assert(bus.undo().ok()&&bus.undoDepth()==0&&bus.redoDepth()==1);
 const auto&restored=*bus.snapshot()->project;
 assert((restored.walls[0].axis.end==Point2{Meters{2},Meters{0}}));
 assert((restored.walls[1].axis.start==Point2{Meters{2},Meters{0}}));
 assert(bus.redo().ok()&&bus.undoDepth()==1&&bus.redoDepth()==0);
 assert((bus.snapshot()->project->walls[0].axis.end==Point2{Meters{3},Meters{0}}));
 assert((bus.snapshot()->project->walls[1].axis.start==Point2{Meters{3},Meters{0}}));
 auto before=bus.snapshot();
 auto rejected=bus.execute(commands::moveWallEndpoint(ModelId{"w1"},false,Point2{Meters{2},Meters{1.5}}));
 assert(!rejected.ok()&&bus.snapshot()==before);
}

void explicitDetachPreservesNeighborAxes(){
 Project p{ModelId{"room-project"},"Room",{},{},{},{},{} ,{}};
 const ModelId level{"L"};
 auto wall=[&](const char*id,Point2 a,Point2 b){return Wall{ModelId{id},WallAxis{a,b},Meters{2.7},Meters{.2},level};};
 p.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 p.walls.push_back(wall("bottom",Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}));
 p.walls.push_back(wall("right",Point2{Meters{4},Meters{0}},Point2{Meters{4},Meters{3}}));
 p.walls.push_back(wall("top",Point2{Meters{4},Meters{3}},Point2{Meters{0},Meters{3}}));
 p.walls.push_back(wall("left",Point2{Meters{0},Meters{3}},Point2{Meters{0},Meters{0}}));
 const std::vector<WallJoin> corners{
  WallJoin{ModelId{"j-br"},ModelId{"bottom"},true,ModelId{"right"},false,Point2{Meters{4},Meters{0}}},
  WallJoin{ModelId{"j-tr"},ModelId{"right"},true,ModelId{"top"},false,Point2{Meters{4},Meters{3}}},
  WallJoin{ModelId{"j-tl"},ModelId{"top"},true,ModelId{"left"},false,Point2{Meters{0},Meters{3}}},
  WallJoin{ModelId{"j-bl"},ModelId{"left"},true,ModelId{"bottom"},false,Point2{Meters{0},Meters{0}}}
 };
 CommandBus bus(p);
 for(const auto&join:corners)assert(bus.execute(commands::createWallJoin(join)).ok());
 const auto before=bus.snapshot()->project;
 assert(before->joins.size()==4);
 assert(bus.execute(commands::detachWall(ModelId{"bottom"})).ok());
 const Project&detached=*bus.snapshot()->project;assert(detached.detachedWallEndpoints.size()==2);
 const auto detachedGraph=build_wall_topology_graph(detached,1e-6);assert(detachedGraph.nodes.size()==6&&detachedGraph.edges.size()==4);
 for(const Point2 corner:{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}}){std::vector<const TopologyNode*>at;for(const auto&node:detachedGraph.nodes)if(std::hypot(node.point.x.value-corner.x.value,node.point.y.value-corner.y.value)<=1e-9)at.push_back(&node);assert(at.size()==2&&at[0]->id!=at[1]->id);assert(std::any_of(at.begin(),at.end(),[](const TopologyNode*n){return n->wallIds.size()==1&&n->wallIds.front().value=="bottom";}));}
 assert(bus.execute(commands::moveWall(ModelId{"bottom"},Point2{Meters{0},Meters{-1}})).ok());
 const auto after=bus.snapshot()->project;
 auto find=[&](const Project&project,const char*id)->const Wall&{auto it=std::find_if(project.walls.begin(),project.walls.end(),[&](const Wall&w){return w.id.value==id;});assert(it!=project.walls.end());return *it;};
 assert(find(*after,"bottom").axis.length().value==4.0);
 assert((find(*after,"bottom").axis.start==Point2{Meters{0},Meters{-1}}));
 for(const char*id:{"right","top","left"}){assert(find(*after,id).axis.start==find(*before,id).axis.start);assert(find(*after,id).axis.end==find(*before,id).axis.end);}
 assert(find(*after,"right").axis.length().value==3.0&&find(*after,"left").axis.length().value==3.0);
 assert(after->joins.size()==2);
 assert(std::any_of(after->joins.begin(),after->joins.end(),[](const WallJoin&j){return j.id.value=="j-tr";}));
 assert(std::any_of(after->joins.begin(),after->joins.end(),[](const WallJoin&j){return j.id.value=="j-tl";}));
 assert(bus.undo().ok());
 const auto undoneMove=bus.snapshot()->project;
 assert(undoneMove->joins.size()==2&&find(*undoneMove,"bottom").axis.start==find(*before,"bottom").axis.start);
 assert(bus.undo().ok());
 const auto undoneDetach=bus.snapshot()->project;
 assert(undoneDetach->joins.size()==4&&undoneDetach->walls.size()==before->walls.size());
 for(std::size_t i=0;i<before->walls.size();++i){assert(undoneDetach->walls[i].axis.start==before->walls[i].axis.start);assert(undoneDetach->walls[i].axis.end==before->walls[i].axis.end);}
 assert(bus.redo().ok());assert(bus.snapshot()->project->joins.size()==2);
 assert(bus.redo().ok());
 const auto redone=bus.snapshot()->project;
 assert(redone->joins.size()==2&&find(*redone,"bottom").axis.length().value==4.0);
 for(const char*id:{"right","top","left"}){assert(find(*redone,id).axis.start==find(*before,id).axis.start);assert(find(*redone,id).axis.end==find(*before,id).axis.end);}
}
void connectedSquareMoveBy1000mmPreservesAxisAndSharedNodeIds(){
 Project p{ModelId{"connected-room"},"Connected room",{},{},{},{},{} ,{}};
 const ModelId level{"L"};p.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 auto wall=[&](const char*id,Point2 a,Point2 b){return Wall{ModelId{id},WallAxis{a,b},Meters{2.7},Meters{.2},level};};
 p.walls.push_back(wall("bottom",Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}));
 p.walls.push_back(wall("right",Point2{Meters{4},Meters{0}},Point2{Meters{4},Meters{4}}));
 p.walls.push_back(wall("top",Point2{Meters{4},Meters{4}},Point2{Meters{0},Meters{4}}));
 p.walls.push_back(wall("left",Point2{Meters{0},Meters{4}},Point2{Meters{0},Meters{0}}));
 const std::vector<WallJoin> corners{
  WallJoin{ModelId{"j-br"},ModelId{"bottom"},true,ModelId{"right"},false,Point2{Meters{4},Meters{0}}},
  WallJoin{ModelId{"j-tr"},ModelId{"right"},true,ModelId{"top"},false,Point2{Meters{4},Meters{4}}},
  WallJoin{ModelId{"j-tl"},ModelId{"top"},true,ModelId{"left"},false,Point2{Meters{0},Meters{4}}},
  WallJoin{ModelId{"j-bl"},ModelId{"left"},true,ModelId{"bottom"},false,Point2{Meters{0},Meters{0}}}
 };
 CommandBus bus(p);for(const auto&join:corners)assert(bus.execute(commands::createWallJoin(join)).ok());
 assert(bus.execute(commands::moveWall(ModelId{"bottom"},Point2{Meters{0},Meters{-1}})).ok());
 const Project&after=*bus.snapshot()->project;
 auto find=[&](const char*id)->const Wall&{auto it=std::find_if(after.walls.begin(),after.walls.end(),[&](const Wall&w){return w.id.value==id;});assert(it!=after.walls.end());return *it;};
 assert(find("bottom").axis.length().value*1000.0==4000.0);
 assert(find("right").axis.length().value*1000.0==5000.0&&find("left").axis.length().value*1000.0==5000.0);
 assert(find("top").axis.length().value*1000.0==4000.0&&after.joins.size()==4);
 assert((find("bottom").axis.start==Point2{Meters{0},Meters{-1}}));
 assert((find("bottom").axis.end==Point2{Meters{4},Meters{-1}}));
 assert((find("right").axis.start==Point2{Meters{4},Meters{-1}}));
 assert((find("left").axis.end==Point2{Meters{0},Meters{-1}}));
 assert(validate(after).empty());
 const auto graph=build_wall_topology_graph(after,1e-6);assert(graph.issues.empty());assert(graph.nodes.size()==4&&graph.edges.size()==4);
 struct CornerExpectation{Point2 point;std::vector<std::string> walls;};
 const std::vector<CornerExpectation> expected{
  {Point2{Meters{0},Meters{-1}},{"bottom","left"}},
  {Point2{Meters{4},Meters{-1}},{"bottom","right"}},
  {Point2{Meters{4},Meters{4}},{"right","top"}},
  {Point2{Meters{0},Meters{4}},{"top","left"}}
 };
 std::set<std::string> nodeIds;
 for(const auto&corner:expected){
  auto node=std::find_if(graph.nodes.begin(),graph.nodes.end(),[&](const TopologyNode&n){return n.point==corner.point;});
  assert(node!=graph.nodes.end()&&node->id.valid()&&node->degree==2&&node->wallIds.size()==2);
  std::vector<std::string> actualWalls;for(const auto&id:node->wallIds)actualWalls.push_back(id.value);
  auto expectedWalls=corner.walls;std::sort(actualWalls.begin(),actualWalls.end());std::sort(expectedWalls.begin(),expectedWalls.end());
  assert(actualWalls==expectedWalls);
  std::size_t incidentEdges=0;
  for(const auto&edge:graph.edges)if(edge.startNodeId==node->id||edge.endNodeId==node->id){
   ++incidentEdges;assert(std::find(expectedWalls.begin(),expectedWalls.end(),edge.wallId.value)!=expectedWalls.end());
  }
  assert(incidentEdges==2);
  assert(nodeIds.insert(node->id.value).second);
 }
 assert(nodeIds.size()==4);
}
void nativeAutoJoinCreatesCollinearAndInteriorTConnections(){
 Project collinear{ModelId{"auto-collinear"},"Auto collinear",{},{},{},{},{},{}};
 const ModelId level{"L"};collinear.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 collinear.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},level});
 Wall next{ModelId{"next"},WallAxis{Point2{Meters{4},Meters{0}},Point2{Meters{8},Meters{0}}},Meters{2.7},Meters{.2},level};
 CommandBus collinearBus(collinear);assert(collinearBus.execute(commands::createWallAutoJoin(next)).ok());
 const auto collinearProject=collinearBus.snapshot()->project;assert(collinearProject->joins.size()==1);
 assert(collinearProject->joins.front().wallA==ModelId{"next"}&&collinearProject->joins.front().wallB==ModelId{"host"});
 assert(collinearProject->joins.front().endA==false&&collinearProject->joins.front().endB==true);
 assert((collinearProject->joins.front().joint==Point2{Meters{4},Meters{0}}));
 assert(validate(*collinearProject).empty());
 Project t{ModelId{"auto-t"},"Auto T",{},{},{},{},{},{}};
 t.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 t.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},level});
 Wall branch{ModelId{"branch"},WallAxis{Point2{Meters{2},Meters{1}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},level};
 CommandBus tBus(t);assert(tBus.execute(commands::createWallAutoJoin(branch)).ok());
 const auto tProject=tBus.snapshot()->project;assert(tProject->joins.size()==1);
 const auto&join=tProject->joins.front();assert(join.wallA==ModelId{"branch"}&&join.wallB==ModelId{"host"});
 assert((join.endA&& !join.endB&&join.joint==Point2{Meters{2},Meters{0}}));
 assert(validate(*tProject).empty());
 auto graph=build_wall_topology_graph(*tProject,1e-6);assert(graph.issues.empty());
 auto node=std::find_if(graph.nodes.begin(),graph.nodes.end(),[](const TopologyNode&n){return n.point==Point2{Meters{2},Meters{0}};});
 assert((node!=graph.nodes.end()&&node->degree==3U));
 const double selectedLength=branch.axis.length().value;
 assert(tBus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{.5},Meters{0}})).ok());
 const auto moved=tBus.snapshot()->project;
 auto movedBranch=std::find_if(moved->walls.begin(),moved->walls.end(),[](const Wall&w){return w.id==ModelId{"branch"};});
 auto movedHost=std::find_if(moved->walls.begin(),moved->walls.end(),[](const Wall&w){return w.id==ModelId{"host"};});
 assert(movedBranch!=moved->walls.end()&&movedHost!=moved->walls.end());
 assert(std::abs(movedBranch->axis.length().value-selectedLength)<=1e-9);
 assert((movedHost->axis.start==Point2{Meters{0},Meters{0}}&&movedHost->axis.end==Point2{Meters{4},Meters{0}}));
 assert((moved->joins.size()==1&&moved->joins.front().joint==Point2{Meters{2.5},Meters{0}}));
 assert(validate(*moved).empty());
}
void wallAxisLengthIsIndependentFromJoinThickness(){
 Project p{ModelId{"length-project"},"Length",{},{},{},{},{} ,{}};
 p.walls.push_back(Wall{ModelId{"main"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{3},Meters{0}}},Meters{2.7},Meters{.3},ModelId{}});
 p.walls.push_back(Wall{ModelId{"branch"},WallAxis{Point2{Meters{1.5},Meters{0}},Point2{Meters{1.5},Meters{1}}},Meters{2.7},Meters{.2},ModelId{}});
 WallJoin t{ModelId{"t-join"},ModelId{"main"},false,ModelId{"branch"},true,Point2{Meters{1.5},Meters{0}}};
 auto geometry=solveWallJoinGeometry(p,t);assert(geometry.ok());
 assert(p.walls[0].axis.length().value==3.0&&p.walls[1].axis.length().value==1.0);
 assert(p.walls[0].thickness.value==.3&&p.walls[1].thickness.value==.2);
}
void canonicalJsonContracts(){Project p{ModelId{"p"},"P",{},{},{},{},{} ,{}};p.walls.push_back(Wall{ModelId{"z-wall"},WallAxis{Point2{Meters{-0.0},Meters{1.2345675}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.200000},ModelId{}});p.walls.push_back(Wall{ModelId{"a-wall"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{1},Meters{0}}},Meters{2.7},Meters{.1234567},ModelId{}});const auto json=canonicalProjectJson(p);assert(json.find("\"a-wall\"")<json.find("\"z-wall\""));assert(json.find("1.234568")!=std::string::npos);assert(json.find("0.123457")!=std::string::npos);assert(json.find("-0")==std::string::npos);assert(json.find("\n")==std::string::npos);bool threw=false;try{auto invalid=p;invalid.walls[0].height.value=std::numeric_limits<double>::infinity();(void)canonicalProjectJson(invalid);}catch(const std::invalid_argument&){threw=true;}assert(threw);}
void persistentInteriorJoinMutationIsRejectedAtomically(){
 Project p{ModelId{"interior-project"},"Interior",{},{},{},{},{} ,{}};
 p.levels.push_back(Level{ModelId{"level"},"Ground",Meters{0},Meters{3}});
 p.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},ModelId{"level"}});
 p.walls.push_back(Wall{ModelId{"branch"},WallAxis{Point2{Meters{2},Meters{1}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},ModelId{"level"}});
 p.joins.push_back(WallJoin{ModelId{"interior-join"},ModelId{"host"},false,ModelId{"branch"},true,Point2{Meters{2},Meters{0}}});
 assert(validate(p).empty());
 const double offAxisDistance=std::abs((2.0-0.0)*(-0.5)-(0.0-0.5)*4.0)/std::hypot(4.0,-0.5);
 assert(offAxisDistance>1e-6);
 const auto moved=solveWallJoin(p,ModelId{"host"},true,Point2{Meters{0},Meters{0.5}});
 assert(!moved.ok());
 assert(p.walls[0].axis.start.x.value==0.0&&p.walls[0].axis.start.y.value==0.0);
 assert(p.walls[0].axis.end.x.value==4.0&&p.walls[0].axis.end.y.value==0.0);
 assert(p.walls[1].axis.start.x.value==2.0&&p.walls[1].axis.start.y.value==1.0);
 assert(p.walls[1].axis.end.x.value==2.0&&p.walls[1].axis.end.y.value==0.0);
 assert(p.joins[0].joint.x.value==2.0&&p.joins[0].joint.y.value==0.0);
 CommandBus bus(p);
 assert(bus.execute(commands::setWallThickness(ModelId{"branch"},Meters{0.3})).ok());
 assert(bus.undo().ok());
 const auto beforeRejected=bus.snapshot();
 const auto undoBefore=bus.undoDepth(),redoBefore=bus.redoDepth();
 const auto rejected=bus.execute(commands::moveWallEndpoint(ModelId{"host"},true,Point2{Meters{0},Meters{0.5}}));
 assert(!rejected.ok());
 assert(bus.snapshot()==beforeRejected&&bus.undoDepth()==undoBefore&&bus.redoDepth()==redoBefore);
 assert(bus.redo().ok());
 assert(bus.snapshot()->project->walls[1].thickness.value==0.3);
}


void persistentJoinFiniteAxisToleranceIsMeasuredInMeters(){
 auto makeProject=[](double jointX){
  Project p{ModelId{"short-axis-project"},"Short axis",{},{},{},{},{} ,{}};
  p.levels.push_back(Level{ModelId{"level"},"Ground",Meters{0},Meters{3}});
  p.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{0.001},Meters{0}}},Meters{2.7},Meters{0.2},ModelId{"level"}});
  p.walls.push_back(Wall{ModelId{"branch"},WallAxis{Point2{Meters{jointX},Meters{0}},Point2{Meters{jointX},Meters{1}}},Meters{2.7},Meters{0.2},ModelId{"level"}});
  p.joins.push_back(WallJoin{ModelId{"join"},ModelId{"host"},false,ModelId{"branch"},false,Point2{Meters{jointX},Meters{0}}});
  return p;
 };
 const auto within=makeProject(-0.5e-6);
 assert(validate(within).empty());
 const auto outside=makeProject(-2.0e-6);
 const auto issues=validate(outside);
 assert(std::any_of(issues.begin(),issues.end(),[](const ValidationIssue&i){return i.code==ValidationCode::InvalidWallJoin;}));
}
void moveWallRejectsTJoinEndpointRoleLoss(){
 Project p{ModelId{"t-move-role-project"},"T move role",{},{},{},{},{},{}};
 const ModelId level{"L"};
 p.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 p.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},level});
 Wall branch{ModelId{"branch"},WallAxis{Point2{Meters{2},Meters{1}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},level};
 auto created=commands::createWallAutoJoin(branch)(p);
 assert(created.ok());
 const Project joined=*created.value();
 assert(joined.joins.size()==1);
 const auto&join=joined.joins.front();
 assert(join.wallA==ModelId{"branch"}&&join.endA);
 assert(join.wallB==ModelId{"host"}&&!join.endB);
 assert((join.joint==Point2{Meters{2},Meters{0}}));
 assert(validate(joined).empty());
 CommandBus bus(joined);
 const auto before=bus.snapshot();
 const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0},Meters{-1}}),{},"move-t-branch");
 // A retained endpoint-to-interior T join must not become a stale endpoint flag.
 // Reject atomically until the move can preserve or explicitly change its join role.
 assert(!moved.ok());
 assert(bus.snapshot()==before);
}

Project makeMoveWallTJoinProject(const std::string&projectId){
 Project p{ModelId{projectId},"MoveWall T join",{},{},{},{},{},{}};
 const ModelId level{"L"};
 p.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
 p.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},level});
 Wall branch{ModelId{"branch"},WallAxis{Point2{Meters{2},Meters{1}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},level};
 auto created=commands::createWallAutoJoin(branch)(p);
 assert(created.ok());
 return *created.value();
}
void moveWallPreservesPersistentJoinAttachmentRole(){
 {
  CommandBus bus(makeMoveWallTJoinProject("branch-cross-host"));
  const auto before=bus.snapshot();
  const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0},Meters{-1}}),{},"move-t-branch");
  assert(!moved.ok()&&bus.snapshot()==before);
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("branch-interiorized"));
  const auto before=bus.snapshot();
  const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0},Meters{-2e-6}}),{},"move-t-branch");
  assert(!moved.ok()&&bus.snapshot()==before);
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("branch-tolerance"));
  const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0},Meters{-0.5e-6}}),{},"move-t-branch");
  assert(moved.ok());
  const auto project=bus.snapshot()->project;
  const auto branch=std::find_if(project->walls.begin(),project->walls.end(),[](const Wall&w){return w.id==ModelId{"branch"};});
  assert(branch!=project->walls.end()&&project->joins.size()==1);
  assert(std::hypot(project->joins.front().joint.x.value-branch->axis.end.x.value,
                     project->joins.front().joint.y.value-branch->axis.end.y.value)<=1e-6);
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("host-endpoint-role"));
  const auto before=bus.snapshot();
  const auto moved=bus.execute(commands::moveWall(ModelId{"host"},Point2{Meters{0},Meters{1}}),{},"move-t-host");
  assert(!moved.ok()&&bus.snapshot()==before);
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("branch-away"));
  const auto before=bus.snapshot();
  const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0},Meters{1}}),{},"move-t-branch");
  assert(!moved.ok()&&bus.snapshot()==before);
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("branch-diagonal-role"));
  const auto before=bus.snapshot();
  const auto moved=bus.execute(commands::moveWall(ModelId{"branch"},Point2{Meters{0.5},Meters{-1}}),{},"move-t-branch");
  assert(!moved.ok()&&bus.snapshot()==before);
 }
 {
  // Characterization: moving the host shifts the connected branch endpoint,
  // so its axis length changes. Contract acceptance of this behavior is pending owner decision.
  CommandBus bus(makeMoveWallTJoinProject("host-perpendicular-interior"));
  const auto moved=bus.execute(commands::moveWall(ModelId{"host"},Point2{Meters{0},Meters{0.5}}),{},"move-t-host");
  assert(moved.ok());
  const auto project=bus.snapshot()->project;
  const auto host=std::find_if(project->walls.begin(),project->walls.end(),[](const Wall&w){return w.id==ModelId{"host"};});
  const auto branch=std::find_if(project->walls.begin(),project->walls.end(),[](const Wall&w){return w.id==ModelId{"branch"};});
  assert(host!=project->walls.end()&&branch!=project->walls.end());
  assert((host->axis.start==Point2{Meters{0},Meters{0.5}}&&host->axis.end==Point2{Meters{4},Meters{0.5}}));
  assert(std::abs(branch->axis.length().value-0.5)<=1e-9);
  assert((project->joins.front().joint==Point2{Meters{2},Meters{0.5}}));
  assert(validate(*project).empty());
 }
 {
  // Same host-endpoint relocation under a diagonal host translation.
  CommandBus bus(makeMoveWallTJoinProject("host-diagonal-role"));
  const auto moved=bus.execute(commands::moveWall(ModelId{"host"},Point2{Meters{1},Meters{0.5}}),{},"move-t-host");
  assert(moved.ok());
  const auto project=bus.snapshot()->project;
  const auto branch=std::find_if(project->walls.begin(),project->walls.end(),[](const Wall&w){return w.id==ModelId{"branch"};});
  assert(branch!=project->walls.end()&&std::abs(branch->axis.length().value-0.5)<=1e-9);
  assert((project->joins.front().joint==Point2{Meters{2},Meters{0.5}}));
  assert(validate(*project).empty());
 }
 {
  CommandBus bus(makeMoveWallTJoinProject("host-parallel"));
  const auto moved=bus.execute(commands::moveWall(ModelId{"host"},Point2{Meters{1},Meters{0}}),{},"move-t-host");
  assert(moved.ok());
  const auto project=bus.snapshot()->project;
  assert(project->joins.size()==1&&validate(*project).empty());
  const auto branch=std::find_if(project->walls.begin(),project->walls.end(),[](const Wall&w){return w.id==ModelId{"branch"};});
  assert(branch!=project->walls.end()&&std::abs(branch->axis.length().value-1.0)<=1e-9);
 }
}


void moveWallThreeInteriorJoinNodeCharacterization(){
 // Characterization only: common-node preservation after moving one wall is
 // not specified by the available approved contract. This records the current
 // per-join intersection behavior for owner review, not product acceptance.
 Project p{ModelId{"three-wall-move"},"Three wall move",{},{},{},{},{},{}};
 p.walls.push_back(Wall{ModelId{"moved"},WallAxis{Point2{Meters{-2},Meters{0}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},ModelId{}});
 p.walls.push_back(Wall{ModelId{"vertical"},WallAxis{Point2{Meters{0},Meters{-2}},Point2{Meters{0},Meters{2}}},Meters{2.7},Meters{.2},ModelId{}});
 p.walls.push_back(Wall{ModelId{"diagonal"},WallAxis{Point2{Meters{-2},Meters{-2}},Point2{Meters{2},Meters{2}}},Meters{2.7},Meters{.2},ModelId{}});
 p.joins.push_back(WallJoin{ModelId{"join-vertical"},ModelId{"moved"},false,ModelId{"vertical"},false,Point2{Meters{0},Meters{0}}});
 p.joins.push_back(WallJoin{ModelId{"join-diagonal"},ModelId{"moved"},false,ModelId{"diagonal"},false,Point2{Meters{0},Meters{0}}});
 assert(validate(p).empty());
 CommandBus bus(p);
 const auto moved=bus.execute(commands::moveWall(ModelId{"moved"},Point2{Meters{0},Meters{1}}),{},"move-three-wall-node");
 assert(moved.ok());
 const auto project=bus.snapshot()->project;
 assert(project->joins.size()==2&&validate(*project).empty());
 assert((project->joins[0].joint==Point2{Meters{0},Meters{1}}));
 assert((project->joins[1].joint==Point2{Meters{1},Meters{1}}));
 assert(project->joins[0].joint!=project->joins[1].joint);
}
void resizeWallJoinRoleCharacterization(){
 // Characterization only: endpoint branch resize detaches its end join;
 // host resize through an interior T joint can leave the host role at End
 // while the legacy bool remains false. Contract acceptance requires owner decision.
 const ModelId level{"L"};
 auto makeT=[&](const std::string&id){
  Project p{ModelId{id},"Resize T",{},{},{},{},{},{}};
  p.levels.push_back(Level{level,"Ground",Meters{0},Meters{3}});
  p.walls.push_back(Wall{ModelId{"host"},WallAxis{Point2{Meters{0},Meters{0}},Point2{Meters{4},Meters{0}}},Meters{2.7},Meters{.2},level});
  Wall branch{ModelId{"branch"},WallAxis{Point2{Meters{2},Meters{1}},Point2{Meters{2},Meters{0}}},Meters{2.7},Meters{.2},level};
  auto created=commands::createWallAutoJoin(branch)(p);assert(created.ok());return *created.value();
 };
 {
  CommandBus bus(makeT("resize-branch"));
  assert(bus.execute(commands::resizeWall(ModelId{"branch"},Meters{1.5})).ok());
  const auto project=bus.snapshot()->project;
  assert(project->joins.empty());
  assert(std::any_of(project->detachedWallEndpoints.begin(),project->detachedWallEndpoints.end(),[](const DetachedWallEndpoint&d){return d.wallId==ModelId{"branch"}&&d.atEnd;}));
  assert((project->walls[0].axis.start==Point2{Meters{0},Meters{0}}&&project->walls[0].axis.end==Point2{Meters{4},Meters{0}}));
 }
 {
  CommandBus bus(makeT("resize-host"));
  assert(bus.execute(commands::resizeWall(ModelId{"host"},Meters{2})).ok());
  const auto project=bus.snapshot()->project;
  assert(project->joins.size()==1&&validate(*project).empty());
  assert((project->walls[0].axis.end==Point2{Meters{2},Meters{0}}));
  assert((project->joins.front().joint==Point2{Meters{2},Meters{0}}));
  assert(!project->joins.front().endB);
 }
}
int main(){moveWallThreeInteriorJoinNodeCharacterization();resizeWallJoinRoleCharacterization();moveWallPreservesPersistentJoinAttachmentRole();moveWallRejectsTJoinEndpointRoleLoss();nativeAutoJoinCreatesCollinearAndInteriorTConnections();persistentJoinFiniteAxisToleranceIsMeasuredInMeters();persistentInteriorJoinMutationIsRejectedAtomically();explicitDetachPreservesNeighborAxes();connectedSquareMoveBy1000mmPreservesAxisAndSharedNodeIds();wallAxisLengthIsIndependentFromJoinThickness();canonicalJsonContracts();typedGestureCoalescingAcrossEntityKinds();typedCommandsAndBatchAtomicity();wallThicknessUndoRedoAndValidation();wallJoinCommandBusDependencyIntegration();cowStress10k();wallJoinCollinearAndNearParallelRegression();wallJoinRejectsHostedOpening();wallJoinMiterClampRegression();wallJoinLevelIsolation();hostedDeleteCascadeUndo();projectCowSharing();historyLimitAndCancel();wallJoinAnchored();bimEntities();g1Contracts();commandHistoryAndRollback();gestureCoalescing();budgets();graphCycleAndEvaluatorFailure();goldenParity();atomicEngineRollback();stress10k();std::cout<<"Native G1/G2 contracts PASS\\n";}
