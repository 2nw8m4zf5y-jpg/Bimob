#include "bimob/native_session.hpp"
#include <cassert>
#include <string>
#include <cstdint>
#include <cstring>
#include <cmath>
#include <algorithm>
#include <stdexcept>
#include <thread>
#include <atomic>
int main(){using namespace bimob::bridge;
 auto identified=createSessionWithIdentity("nas-project-001","HOUSE \"A\" План");assert(identified);
 auto identifiedSnapshot=exportCanonicalSnapshot(identified);
 assert(identifiedSnapshot.find("\"projectId\":\"nas-project-001\"")!=std::string::npos);
 assert(identifiedSnapshot.find("HOUSE \\\"A\\\" План")!=std::string::npos);
 auto identifiedCall=[&](const char*j){return dispatchCommandJson(identified,j);};
 assert(identifiedCall(R"({"type":"CreateLevel","id":"identified-level","name":"Ground","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(identifiedCall(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);
 auto afterUndo=exportCanonicalSnapshot(identified);assert(afterUndo.find("nas-project-001")!=std::string::npos&&afterUndo.find("HOUSE \\\"A\\\" План")!=std::string::npos);
 assert(identifiedCall(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);
 assert(exportCanonicalSnapshot(identified).find("nas-project-001")!=std::string::npos);
 assert(destroySession(identified));
 bool invalidIdentityRejected=false;try{(void)createSessionWithIdentity("","Invalid");}catch(const std::invalid_argument&){invalidIdentityRejected=true;}assert(invalidIdentityRejected);
 auto fresh=createSession();assert(fresh);
 auto freshCall=[&](const char*j){return dispatchCommandJson(fresh,j);};
 assert(freshCall(R"({"type":"CreateWall","id":"W0","levelId":"","startX":0,"startY":0,"endX":2,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":false")!=std::string::npos);
 assert(freshCall(R"({"type":"CreateWall","id":"Wunknown","levelId":"missing","startX":0,"startY":0,"endX":2,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":false")!=std::string::npos);
 assert(freshCall(R"({"type":"CreateLevel","id":"LF","name":"Ground","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(freshCall(R"({"type":"CreateWall","id":"Wnan","levelId":"LF","startX":1e999,"startY":0,"endX":2,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":false")!=std::string::npos);
 assert(freshCall(R"({"type":"CreateWall","id":"Wshort","levelId":"LF","startX":0,"startY":0,"endX":0.01,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":false")!=std::string::npos);
 assert(freshCall(R"({"type":"CreateWall","id":"Wfirst","levelId":"LF","startX":0,"startY":0,"endX":3,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 auto firstGeometry=exportRenderGeometry(fresh);assert(firstGeometry.size()>=88&&std::memcmp(firstGeometry.data(),"BGR2",4)==0);
 auto firstU32=[&](std::size_t o){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(firstGeometry[o+i])<<(8*i);return v;};
 assert(firstU32(16)==1&&firstU32(20)==0&&firstU32(24)==0&&firstU32(28)==0);
 for(std::size_t i=32;i<88;i+=4){auto bits=firstU32(i);float value;std::memcpy(&value,&bits,sizeof(value));assert(std::isfinite(value));}
 assert(destroySession(fresh));
 auto nodeSession=createSession();assert(nodeSession);
 auto nodeCall=[&](const char*j){return dispatchCommandJson(nodeSession,j);};
 assert(nodeCall(R"({"type":"CreateLevel","id":"NL","name":"Node","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(nodeCall(R"({"type":"CreateWall","id":"N0","levelId":"NL","startX":10,"startY":10,"endX":12,"endY":10,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 assert(nodeCall(R"({"type":"CreateWall","id":"N1","levelId":"NL","startX":10,"startY":10,"endX":11.8126156,"endY":10.8452365,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 assert(nodeCall(R"({"type":"CreateWall","id":"N2","levelId":"NL","startX":10,"startY":10,"endX":11.4142136,"endY":11.4142136,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 auto nodeGeometry=exportRenderGeometry(nodeSession);assert(nodeGeometry.size()>=32&&std::memcmp(nodeGeometry.data(),"BGR2",4)==0);
 auto nodeU32=[&](std::size_t o){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(nodeGeometry[o+i])<<(8*i);return v;};
 auto nodeF=[&](std::size_t o){auto bits=nodeU32(o);float value;std::memcpy(&value,&bits,sizeof(value));return value;};
 assert(nodeU32(16)==3&&nodeU32(20)==3);
 for(std::size_t record=0;record<3;record++){const std::size_t off=32+record*56;for(std::size_t corner:{0ULL,3ULL})assert(std::hypot(nodeF(off+corner*8)-10.0,nodeF(off+corner*8+4)-10.0)<=.35+1e-5);}
 assert(destroySession(nodeSession));
  auto levelRender=createSession();assert(levelRender);auto levelCall=[&](const char*j){return dispatchCommandJson(levelRender,j);};
  assert(levelCall(R"({"type":"CreateLevel","id":"RA","name":"Lower","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
  assert(levelCall(R"({"type":"CreateLevel","id":"RB","name":"Upper","elevationMeters":3,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
  assert(levelCall(R"({"type":"CreateWall","id":"RA-H","levelId":"RA","startX":0,"startY":0,"endX":2,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
  assert(levelCall(R"({"type":"CreateWall","id":"RB-V","levelId":"RB","startX":1,"startY":-1,"endX":1,"endY":1,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
  assert(levelCall(R"({"type":"CreateWall","id":"RB-near","levelId":"RB","startX":0.0005,"startY":0,"endX":0.0005,"endY":1,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
  auto levelGeometry=exportRenderGeometry(levelRender);auto levelU32=[&](std::size_t o){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(levelGeometry[o+i])<<(8*i);return v;};
  assert(levelU32(16)==3&&levelU32(20)==0);
  assert(levelCall(R"({"type":"CreateWall","id":"RB-cross","levelId":"RB","startX":0,"startY":0.5,"endX":2,"endY":0.5,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
  levelGeometry=exportRenderGeometry(levelRender);assert(levelU32(16)==4&&levelU32(20)==2);
  assert(destroySession(levelRender));

 auto tSession=createSession();assert(tSession);
 auto tCall=[&](const char*j){return dispatchCommandJson(tSession,j);};
 assert(tCall(R"({"type":"CreateLevel","id":"TL","name":"Ground","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(tCall(R"({"type":"CreateWall","id":"T-main","levelId":"TL","startX":0,"startY":0,"endX":3,"endY":0,"heightMeters":2.7,"thicknessMeters":0.3})").find("\"ok\":true")!=std::string::npos);
 assert(tCall(R"({"type":"CreateWall","id":"T-branch","levelId":"TL","startX":1.5,"startY":0,"endX":1.5,"endY":1,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 auto tGeometry=exportRenderGeometry(tSession);assert(std::memcmp(tGeometry.data(),"BGR2",4)==0);
 auto tU32=[&](std::size_t o){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(tGeometry[o+i])<<(8*i);return v;};
 auto tF=[&](std::size_t o){auto bits=tU32(o);float value;std::memcpy(&value,&bits,sizeof(value));return value;};
 assert(tU32(16)==2&&tU32(20)==1);
 const std::size_t branchAxis=32+10*4;
 assert(std::abs(tF(branchAxis)-1.5f)<1e-6f&&std::abs(tF(branchAxis+4)-0.0f)<1e-6f);
 assert(std::abs(tF(branchAxis+8)-1.5f)<1e-6f&&std::abs(tF(branchAxis+12)-1.0f)<1e-6f);
 assert(std::abs(std::hypot(tF(branchAxis+8)-tF(branchAxis),tF(branchAxis+12)-tF(branchAxis+4))-1.0f)<1e-6f);
 const std::size_t mainAxis=32+56+10*4;
 assert(std::abs(std::hypot(tF(mainAxis+8)-tF(mainAxis),tF(mainAxis+12)-tF(mainAxis+4))-3.0f)<1e-6f);
 // T-junction render: branch endpoint meets the host's near face symmetrically.
 assert(std::abs(tF(32)-1.4f)<1e-6f&&std::abs(tF(32+4)-0.15f)<1e-6f);
 assert(std::abs(tF(32+24)-1.6f)<1e-6f&&std::abs(tF(32+28)-0.15f)<1e-6f);
 const auto tSnapshot=exportCanonicalSnapshot(tSession);const auto tGraph=exportWallTopologyJson(tSession);assert(tGraph.find(R"("degree":3)")!=std::string::npos);
 assert(tCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportWallTopologyJson(tSession).find(R"("degree":3)")==std::string::npos);
 assert(tCall(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(tSession)==tSnapshot);
 auto tRestored=createSession();assert(tRestored);assert(importCanonicalSnapshot(tRestored,tSnapshot).find(R"("ok":true)")!=std::string::npos);assert(exportWallTopologyJson(tRestored).find(R"("degree":3)")!=std::string::npos&&exportCanonicalSnapshot(tRestored)==tSnapshot);assert(destroySession(tRestored));
 assert(destroySession(tSession));

 auto h=createSession();assert(h);assert(exportCanonicalSnapshot(h).find("Native Engine Session")!=std::string::npos);
 auto call=[&](const char*j){return dispatchCommandJson(h,j);};
 assert(call(R"({"type":"CreateLevel","id":"L1","name":"Ground","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"CreateWall","id":"W1","levelId":"L1","startX":0,"startY":0,"endX":4,"endY":0,"heightMeters":3,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"CreateOpening","id":"O1","hostWallId":"W1","openingKind":"DOOR","offsetAlongWallMeters":0.5,"widthMeters":0.9,"heightMeters":2.1,"sillHeightMeters":0})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"CreateWall","id":"W2","levelId":"L1","startX":4,"startY":0,"endX":4,"endY":3,"heightMeters":3,"thicknessMeters":0.2})") .find("ok")!=std::string::npos);
 assert(call(R"({"type":"CreateCatalogInstance","id":"C1","assetId":"asset","levelId":"L1","x":2,"y":1,"widthMeters":1,"depthMeters":0.5,"heightMeters":1.2})") .find("ok")!=std::string::npos);
 auto geometry=exportRenderGeometry(h);assert(geometry.size()>=32);assert(std::memcmp(geometry.data(),"BGR2",4)==0);
 auto readU32=[&](std::size_t offset){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(geometry[offset+i])<<(8*i);return v;};
 auto readU64=[&](std::size_t offset){std::uint64_t v=0;for(int i=0;i<8;i++)v|=static_cast<std::uint64_t>(geometry[offset+i])<<(8*i);return v;};
 assert(readU32(4)==2);assert(readU64(8)>=3);
 const auto exportRevision=readU64(8);assert(exportRenderGeometry(h)==geometry);
 auto wc=readU32(16),jc=readU32(20),oc=readU32(24),cc=readU32(28);assert(wc==2&&jc==1&&oc==1&&cc==1);
 assert(geometry.size()>=32ULL+wc*56ULL+jc*36ULL+oc*32ULL+cc*32ULL);
 auto idOffset=32ULL+wc*56ULL+jc*36ULL+oc*32ULL+cc*32ULL;
 auto readId=[&](){auto n=readU32(idOffset);idOffset+=4;assert(n<=geometry.size()-idOffset);std::string id(reinterpret_cast<const char*>(geometry.data()+idOffset),n);idOffset+=n;return id;};
 assert(readId()=="W1"&&readId()=="W2");assert(readId()=="auto:W1:W2");assert(readId()=="O1");assert(readId()=="C1");assert(idOffset==geometry.size());
 auto readF=[&](std::size_t offset){auto bits=readU32(offset);float v;std::memcpy(&v,&bits,sizeof(v));return v;};
 for(std::size_t i=32;i<32+wc*56;i+=4)assert(std::isfinite(readF(i)));
 assert(std::abs(readF(32+8)-3.9f)<1e-4f&&std::abs(readF(32+3*4)-0.1f)<1e-4f);
 assert(std::abs(readF(32+4*4)-4.1f)<1e-4f&&std::abs(readF(32+5*4)+0.1f)<1e-4f);
 assert(std::abs(readF(32+56)-3.9f)<1e-4f&&std::abs(readF(32+56+4)-0.1f)<1e-4f);
 assert(std::abs(readF(32+56+6*4)-4.1f)<1e-4f&&std::abs(readF(32+56+7*4)+0.1f)<1e-4f);
 const std::size_t joinOff=32+wc*56;for(int i=0;i<9;i++)assert(std::isfinite(readF(joinOff+i*4)));assert(readF(joinOff+32)==3.0f);
 const std::size_t openingOff=joinOff+jc*36;assert(readF(openingOff+12)==0.9f&&readF(openingOff+16)==2.1f);
 const std::size_t catalogOff=openingOff+oc*32;assert(readF(catalogOff)==2.0f&&readF(catalogOff+12)==1.0f);
 
 assert(call(R"({"type":"UpdateOpening","id":"O1","offsetAlongWallMeters":1,"widthMeters":1,"heightMeters":2.2,"sillHeightMeters":0})").find("\"ok\":true")!=std::string::npos);
 auto changedGeometry=exportRenderGeometry(h);assert(changedGeometry.size()>=32&&std::memcmp(changedGeometry.data(),"BGR2",4)==0);
 std::uint64_t changedRevision=0;for(int i=0;i<8;i++)changedRevision|=static_cast<std::uint64_t>(changedGeometry[8+i])<<(8*i);assert(changedRevision>exportRevision);
 assert(call(R"({"type":"MoveWall","id":"W1","deltaX":1,"deltaY":0})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"ResizeWall","id":"W1","lengthMeters":5})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"UpdateWallHeight","id":"W1","heightMeters":3.4})").find("\"ok\":true")!=std::string::npos);
 assert(exportCanonicalSnapshot(h).find("\"heightMeters\":3.4")!=std::string::npos);
 assert(call(R"({"type":"MoveLevel","id":"L1","elevationMeters":0.25})").find("\"ok\":true")!=std::string::npos);
 assert(exportCanonicalSnapshot(h).find("\"elevationMeters\":0.25")!=std::string::npos);
 assert(call(R"({"type":"CreateCatalogInstance","id":"C2","assetId":"asset","levelId":"L1","x":0,"y":0,"widthMeters":1,"depthMeters":1,"heightMeters":1})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"UpdateCatalogInstance","id":"C2","x":2,"y":1,"widthMeters":2,"depthMeters":1,"heightMeters":1})").find("\"ok\":true")!=std::string::npos);
 geometry=exportRenderGeometry(h);auto catalogResizeOff=32ULL+readU32(16)*56ULL+readU32(20)*36ULL+readU32(24)*32ULL+32ULL;
 assert(std::abs(readF(catalogResizeOff)-2.0f)<1e-5f&&std::abs(readF(catalogResizeOff+4)-1.0f)<1e-5f);
 assert(std::abs(readF(catalogResizeOff+12)-2.0f)<1e-5f&&std::abs(readF(catalogResizeOff+16)-1.0f)<1e-5f);
 assert(call(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);
 geometry=exportRenderGeometry(h);assert(std::abs(readF(catalogResizeOff)-0.0f)<1e-5f&&std::abs(readF(catalogResizeOff+4)-0.0f)<1e-5f);
 assert(std::abs(readF(catalogResizeOff+12)-1.0f)<1e-5f&&std::abs(readF(catalogResizeOff+16)-1.0f)<1e-5f);
 assert(call(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);
 geometry=exportRenderGeometry(h);assert(std::abs(readF(catalogResizeOff)-2.0f)<1e-5f&&std::abs(readF(catalogResizeOff+4)-1.0f)<1e-5f);
 assert(std::abs(readF(catalogResizeOff+12)-2.0f)<1e-5f&&std::abs(readF(catalogResizeOff+16)-1.0f)<1e-5f);
 assert(call(R"({"type":"Batch","commands":[{"type":"MoveWall","id":"W1","deltaX":1,"deltaY":0},{"type":"ResizeWall","id":"W1","lengthMeters":6}]})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"UpdateCatalogInstance","id":"C2","x":2,"y":1,"widthMeters":2,"depthMeters":1,"heightMeters":1,"rotationRadians":1.25})").find("\"ok\":true")!=std::string::npos);
 auto rotatedCatalog=exportRenderGeometry(h);auto rotatedCatalogOffset=32ULL+readU32(16)*56ULL+readU32(20)*36ULL+readU32(24)*32ULL;auto readRotatedF=[&](std::size_t offset){std::uint32_t bits=0;for(int i=0;i<4;i++)bits|=static_cast<std::uint32_t>(rotatedCatalog[offset+i])<<(8*i);float value;std::memcpy(&value,&bits,sizeof(value));return value;};assert(std::abs(readRotatedF(rotatedCatalogOffset+32+8)-1.25f)<1e-5f);
 assert(call(R"({"type":"CreateWall","id":"W9","levelId":"L1","startX":10,"startY":0,"endX":12,"endY":0,"heightMeters":3,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"RotateWall","id":"W9","startX":10,"startY":0,"endX":10,"endY":2})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);assert(call(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);

 assert(beginGesture(h,"g1"));assert(call(R"({"type":"MoveWall","id":"W1","deltaX":1,"deltaY":0})").find("\"ok\":true")!=std::string::npos);assert(call(R"({"type":"MoveWall","id":"W1","deltaX":1,"deltaY":0})").find("\"ok\":true")!=std::string::npos);assert(commitGesture(h,"g1"));assert(call(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);assert(call(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);
 auto beforeEmptyCancel=exportCanonicalSnapshot(h);assert(beginGesture(h,"empty"));assert(cancelGesture(h,"empty"));assert(exportCanonicalSnapshot(h)==beforeEmptyCancel);
 auto beforeEditCancel=exportCanonicalSnapshot(h);assert(beginGesture(h,"cancel-edit"));assert(call(R"({"type":"MoveWall","id":"W1","deltaX":3,"deltaY":0})").find("\"ok\":true")!=std::string::npos);assert(cancelGesture(h,"cancel-edit"));assert(exportCanonicalSnapshot(h)==beforeEditCancel);
 assert(call(R"({"type":"DeleteWall","id":"W1"})").find("\"ok\":true")!=std::string::npos);auto snap=exportCanonicalSnapshot(h);assert(snap.find("\"id\":\"W1\"")==std::string::npos&&snap.find("\"id\":\"O1\"")==std::string::npos);
 auto stable=exportCanonicalSnapshot(h);assert(call(R"({"type":"MoveWall","id":"W1","deltaX":0,"deltaY":0} trailing)").find("\"ok\":false")!=std::string::npos);assert(exportCanonicalSnapshot(h)==stable);assert(call(R"([{"type":"Undo"}])").find("\"ok\":false")!=std::string::npos);assert(call(R"({"type":"Undo","type":"Redo"})").find("\"ok\":false")!=std::string::npos);assert(call(R"({"type":"MoveWall","id":"W1","deltaX":1e999,"deltaY":0})").find("\"ok\":false")!=std::string::npos);assert(exportCanonicalSnapshot(h)==stable);

 assert(call(R"({"type":"CreateLevel","id":"L2","name":"Upper","elevationMeters":3,"heightMeters":2.8})").find("\"ok\":true")!=std::string::npos);
 assert(call(R"({"type":"CreateWall","id":"W3","levelId":"L2","startX":0,"startY":0,"endX":3,"endY":0,"heightMeters":2.8,"thicknessMeters":0.18})").find("\"ok\":true")!=std::string::npos);
 const auto canonical=exportCanonicalSnapshot(h);auto restored=createSession();assert(restored);
 assert(importCanonicalSnapshot(restored,canonical).find("\"ok\":true")!=std::string::npos);
 assert(exportCanonicalSnapshot(restored)==canonical);
 const auto beforeBad=exportCanonicalSnapshot(restored);
 assert(importCanonicalSnapshot(restored,R"({"schemaVersion":1,"projectId":"broken"})").find("\"ok\":false")!=std::string::npos);
 assert(exportCanonicalSnapshot(restored)==beforeBad);
 // Optimistic generation check: two imports based on the same session generation cannot both replace it.
 const auto concurrentJson=exportCanonicalSnapshot(h);std::atomic<int> successfulImports{0};
 std::thread t1([&]{if(importCanonicalSnapshot(h,concurrentJson).find("\"ok\":true")!=std::string::npos)++successfulImports;});
 std::thread t2([&]{if(importCanonicalSnapshot(h,concurrentJson).find("\"ok\":true")!=std::string::npos)++successfulImports;});t1.join();t2.join();assert(successfulImports==1);assert(exportCanonicalSnapshot(h)==concurrentJson);
 auto removedDuringImport=createSession();std::thread t3([&]{assert(importCanonicalSnapshot(removedDuringImport,concurrentJson).find("\"ok\":true")==std::string::npos);});assert(destroySession(removedDuringImport));t3.join();
 assert(destroySession(restored));
  auto roomSession=createSession();assert(roomSession);auto roomCall=[&](const char*j){return dispatchCommandJson(roomSession,j);};
 assert(roomCall(R"({"type":"CreateLevel","id":"RL","name":"Room","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 const char*roomBatch=R"({"type":"Batch","commands":[
  {"type":"CreateWall","id":"RB","levelId":"RL","startX":0,"startY":0,"endX":4,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"RR","levelId":"RL","startX":4,"startY":0,"endX":4,"endY":3,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"RT","levelId":"RL","startX":4,"startY":3,"endX":0,"endY":3,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"RLW","levelId":"RL","startX":0,"startY":3,"endX":0,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWallJoin","id":"RJ0","wallA":"RB","endA":true,"wallB":"RR","endB":false,"x":4,"y":0},
  {"type":"CreateWallJoin","id":"RJ1","wallA":"RR","endA":true,"wallB":"RT","endB":false,"x":4,"y":3},
  {"type":"CreateWallJoin","id":"RJ2","wallA":"RT","endA":true,"wallB":"RLW","endB":false,"x":0,"y":3},
  {"type":"CreateWallJoin","id":"RJ3","wallA":"RLW","endA":true,"wallB":"RB","endB":false,"x":0,"y":0}
 ]})";
 assert(roomCall(roomBatch).find("\"ok\":true")!=std::string::npos);
 const auto roomBefore=exportCanonicalSnapshot(roomSession);assert(roomBefore.find("\"id\":\"RJ0\"")!=std::string::npos&&roomBefore.find("\"id\":\"RJ3\"")!=std::string::npos);
 const auto roomGeometryBefore=exportRenderGeometry(roomSession);
 auto roomRecordValue=[](const auto&bytes,std::size_t wallIndex,std::size_t field){const std::size_t offset=32+wallIndex*56+field*4;std::uint32_t bits=0;for(std::size_t i=0;i<4;i++)bits|=static_cast<std::uint32_t>(bytes[offset+i])<<(8*i);float value=0;std::memcpy(&value,&bits,sizeof(value));return value;};
 auto roomAxisValue=[&](const auto&bytes,std::size_t wallIndex,std::size_t field){return roomRecordValue(bytes,wallIndex,10+field);};
 auto roomAxisLength=[&](const auto&bytes,std::size_t wallIndex){return std::hypot(roomAxisValue(bytes,wallIndex,2)-roomAxisValue(bytes,wallIndex,0),roomAxisValue(bytes,wallIndex,3)-roomAxisValue(bytes,wallIndex,1));};
 auto assertRoomAxesEqual=[&](const auto&left,const auto&right){for(std::size_t wallIndex=0;wallIndex<4;wallIndex++)for(std::size_t field=0;field<4;field++)assert(roomAxisValue(left,wallIndex,field)==roomAxisValue(right,wallIndex,field));};
 auto assertRoomWallRecordsEqual=[&](const auto&left,const auto&right){for(std::size_t wallIndex=0;wallIndex<4;wallIndex++)for(std::size_t field=0;field<14;field++)assert(roomRecordValue(left,wallIndex,field)==roomRecordValue(right,wallIndex,field));};
 assert(roomCall(R"({"type":"ResizeWall","id":"RB","lengthMeters":5})").find(R"("ok":true)")!=std::string::npos);
 const auto roomResized=exportCanonicalSnapshot(roomSession);assert(roomResized.find("RJ0")==std::string::npos&&roomResized.find("RJ3")!=std::string::npos&&roomResized.find(R"("end":{"xMeters":5,"yMeters":0})")!=std::string::npos);
 const auto roomResizeGeometry=exportRenderGeometry(roomSession);assert(roomAxisLength(roomResizeGeometry,0)==5.0&&roomAxisLength(roomResizeGeometry,1)==3.0&&roomAxisLength(roomResizeGeometry,2)==3.0&&roomAxisLength(roomResizeGeometry,3)==4.0);
 for(std::size_t wallIndex=1;wallIndex<4;wallIndex++)for(std::size_t field=0;field<4;field++)assert(roomAxisValue(roomGeometryBefore,wallIndex,field)==roomAxisValue(roomResizeGeometry,wallIndex,field));
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomBefore);const auto roomResizeUndoGeometry=exportRenderGeometry(roomSession);assertRoomAxesEqual(roomGeometryBefore,roomResizeUndoGeometry);
 assert(roomCall(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomResized);const auto roomResizeRedoGeometry=exportRenderGeometry(roomSession);assertRoomAxesEqual(roomResizeGeometry,roomResizeRedoGeometry);
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomBefore);
 assert(roomCall(R"({"type":"DetachWall","id":"RB"})").find("\"ok\":true")!=std::string::npos);
 const auto roomDetached=exportCanonicalSnapshot(roomSession);assert(roomDetached.find("\"id\":\"RJ0\"")==std::string::npos&&roomDetached.find("\"id\":\"RJ3\"")==std::string::npos);
 assert(roomCall(R"({"type":"MoveWall","id":"RB","deltaX":0,"deltaY":1})").find("\"ok\":true")!=std::string::npos);
 const auto roomMoved=exportCanonicalSnapshot(roomSession);assert(roomMoved.find("\"id\":\"RJ0\"")==std::string::npos&&roomMoved.find("\"id\":\"RJ3\"")==std::string::npos);
 assert(roomMoved.find(R"("axis":{"end":{"xMeters":4,"yMeters":1},"start":{"xMeters":0,"yMeters":1}})")!=std::string::npos);
 assert(roomMoved.find(R"("axis":{"end":{"xMeters":0,"yMeters":0},"start":{"xMeters":0,"yMeters":3}})")!=std::string::npos);
 assert(roomMoved.find(R"("axis":{"end":{"xMeters":4,"yMeters":3},"start":{"xMeters":4,"yMeters":0}})")!=std::string::npos);
 assert(roomMoved.find("\"id\":\"RJ1\"")!=std::string::npos&&roomMoved.find("\"id\":\"RJ2\"")!=std::string::npos);
 auto roomGeometry=exportRenderGeometry(roomSession);auto roomU32=[](const auto&bytes,std::size_t o){std::uint32_t v=0;for(std::size_t i=0;i<4;i++)v|=static_cast<std::uint32_t>(bytes[o+i])<<(8*i);return v;};
 assert(roomU32(roomGeometry,16)==4&&roomU32(roomGeometry,20)==2);
 assert(std::memcmp(roomGeometryBefore.data(),"BGR2",4)==0&&std::memcmp(roomGeometry.data(),"BGR2",4)==0);
 // Render export sorts wall IDs: RB, RLW, RR, RT. Verify the unaffected three axes are bit-exact.
 // The moved bottom wall now meets the left/right walls at interior T-joints.
 // Its footprint must terminate at each neighbor's face without diagonal corner loss.
 assert(std::abs(roomRecordValue(roomGeometry,0,0)-0.0f)<1e-6f);
 assert(std::abs(roomRecordValue(roomGeometry,0,6)-0.0f)<1e-6f);
 assert(std::abs(roomRecordValue(roomGeometry,0,2)-4.0f)<1e-6f);
 assert(std::abs(roomRecordValue(roomGeometry,0,4)-4.0f)<1e-6f);
 assert(roomAxisValue(roomGeometryBefore,1,0)==0.0f&&roomAxisValue(roomGeometryBefore,1,1)==3.0f&&roomAxisValue(roomGeometryBefore,1,2)==0.0f&&roomAxisValue(roomGeometryBefore,1,3)==0.0f);
 assert(roomAxisValue(roomGeometryBefore,2,0)==4.0f&&roomAxisValue(roomGeometryBefore,2,1)==0.0f&&roomAxisValue(roomGeometryBefore,2,2)==4.0f&&roomAxisValue(roomGeometryBefore,2,3)==3.0f);
 assert(roomAxisValue(roomGeometryBefore,3,0)==4.0f&&roomAxisValue(roomGeometryBefore,3,1)==3.0f&&roomAxisValue(roomGeometryBefore,3,2)==0.0f&&roomAxisValue(roomGeometryBefore,3,3)==3.0f);
 for(std::size_t wallIndex=1;wallIndex<4;wallIndex++)for(std::size_t field=0;field<4;field++)assert(roomAxisValue(roomGeometryBefore,wallIndex,field)==roomAxisValue(roomGeometry,wallIndex,field));
 assert(std::abs(roomAxisLength(roomGeometryBefore,0)-4.0)<1e-6&&std::abs(roomAxisLength(roomGeometry,0)-4.0)<1e-6);
 assert(std::abs(std::abs(roomRecordValue(roomGeometry,0,1)-roomRecordValue(roomGeometry,0,7))-0.2)<1e-6);
 assert(std::abs(roomAxisLength(roomGeometry,1)-3.0)<1e-6&&std::abs(roomAxisLength(roomGeometry,2)-3.0)<1e-6&&std::abs(roomAxisLength(roomGeometry,3)-4.0)<1e-6);
 assert(roomCall(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomDetached);
 const auto roomUndoGeometry=exportRenderGeometry(roomSession);assertRoomAxesEqual(roomGeometryBefore,roomUndoGeometry);
 assert(roomCall(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomBefore);
 assert(roomCall(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomDetached);
 assert(roomCall(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomMoved);
 const auto roomRedoGeometry=exportRenderGeometry(roomSession);assertRoomAxesEqual(roomGeometry,roomRedoGeometry);
 // Move the detached wall back, then explicitly recreate the two endpoint joins.
 assert(roomCall(R"({"type":"MoveWall","id":"RB","deltaX":0,"deltaY":-1})").find(R"("ok":true)")!=std::string::npos);
 const auto roomAtOriginalCoordinates=exportCanonicalSnapshot(roomSession);assert(roomAtOriginalCoordinates.find("\"id\":\"RJ0\"")==std::string::npos&&roomAtOriginalCoordinates.find("\"id\":\"RJ3\"")==std::string::npos);
 assert(roomCall(R"({"type":"Batch","commands":[{"type":"CreateWallJoin","id":"RJ0","wallA":"RB","endA":true,"wallB":"RR","endB":false,"x":4,"y":0},{"type":"CreateWallJoin","id":"RJ3","wallA":"RLW","endA":true,"wallB":"RB","endB":false,"x":0,"y":0}]})").find(R"("ok":true)")!=std::string::npos);
 const auto roomReattached=exportCanonicalSnapshot(roomSession);const auto roomReattachedGeometry=exportRenderGeometry(roomSession);
 assert(roomU32(roomReattachedGeometry,16)==4&&roomU32(roomReattachedGeometry,20)==4);
 assert(roomReattached.find("\"id\":\"RJ0\"")!=std::string::npos&&roomReattached.find("\"id\":\"RJ3\"")!=std::string::npos);
 assert(roomReattached.find("\"detachedWallEndpoints\":[]")!=std::string::npos);
 assertRoomAxesEqual(roomGeometryBefore,roomReattachedGeometry);assertRoomWallRecordsEqual(roomGeometryBefore,roomReattachedGeometry);
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomAtOriginalCoordinates);
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomMoved);
 assert(roomCall(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomAtOriginalCoordinates);
 assert(roomCall(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomReattached);
 const auto roomReattachRedoGeometry=exportRenderGeometry(roomSession);assertRoomWallRecordsEqual(roomReattachedGeometry,roomReattachRedoGeometry);
 assert(roomCall(R"({"type":"DeleteWall","id":"RB"})").find(R"("ok":true)")!=std::string::npos);
 const auto roomDeleted=exportCanonicalSnapshot(roomSession);assert(roomDeleted.find("RB")==std::string::npos&&roomDeleted.find("RJ1")!=std::string::npos&&roomDeleted.find("RJ2")!=std::string::npos);
 const auto deletedGeometry=exportRenderGeometry(roomSession);auto deletedU32=[&](std::size_t o){std::uint32_t v=0;for(int i=0;i<4;i++)v|=static_cast<std::uint32_t>(deletedGeometry[o+i])<<(8*i);return v;};assert(deletedU32(16)==3&&deletedU32(20)==2);
 assert(std::abs(roomAxisLength(deletedGeometry,1)-3.0)<1e-6&&roomAxisValue(deletedGeometry,1,0)==4.0f&&roomAxisValue(deletedGeometry,1,1)==0.0f&&roomAxisValue(deletedGeometry,1,2)==4.0f&&roomAxisValue(deletedGeometry,1,3)==3.0f);
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomReattached);const auto deleteUndoGeometry=exportRenderGeometry(roomSession);assertRoomWallRecordsEqual(roomReattachedGeometry,deleteUndoGeometry);
 assert(roomCall(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomDeleted);
 assert(roomCall(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(roomSession)==roomReattached);
  auto roomRestored=createSession();assert(roomRestored);assert(importCanonicalSnapshot(roomRestored,roomReattached).find("\"ok\":true")!=std::string::npos);assert(exportCanonicalSnapshot(roomRestored)==roomReattached);
 const auto roomReopenedGeometry=exportRenderGeometry(roomRestored);assertRoomWallRecordsEqual(roomReattachedGeometry,roomReopenedGeometry);
 assert(destroySession(roomRestored));assert(destroySession(roomSession));
auto topologySession=createSession();assert(topologySession);
 auto topologyCall=[&](const char*j){return dispatchCommandJson(topologySession,j);};
 assert(topologyCall(R"({"type":"CreateLevel","id":"NL","name":"Nodes","elevationMeters":0,"heightMeters":3})").find("\"ok\":true")!=std::string::npos);
 assert(topologyCall(R"({"type":"CreateWall","id":"NW1","levelId":"NL","startX":0,"startY":0,"endX":3,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find("\"ok\":true")!=std::string::npos);
 auto nativeNodes=exportWallTopologyJson(topologySession);assert(nativeNodes.find("\"ok\":true")!=std::string::npos&&nativeNodes.find("\"revision\":2")!=std::string::npos);
 assert(nativeNodes.find("\"id\":\"node-1\"")!=std::string::npos&&nativeNodes.find("\"xMeters\":0")!=std::string::npos&&nativeNodes.find("\"degree\":1")!=std::string::npos&&nativeNodes.find("\"wallIds\":[\"NW1\"]")!=std::string::npos);
 assert(topologyCall(R"({"type":"MoveWall","id":"NW1","deltaX":1,"deltaY":0})").find("\"ok\":true")!=std::string::npos);
 nativeNodes=exportWallTopologyJson(topologySession);assert(nativeNodes.find("\"xMeters\":1")!=std::string::npos&&nativeNodes.find("\"revision\":3")!=std::string::npos);
 assert(topologyCall(R"({"type":"DeleteWall","id":"NW1"})").find("\"ok\":true")!=std::string::npos);assert(exportWallTopologyJson(topologySession).find("\"nodes\":[]")!=std::string::npos);
 assert(topologyCall(R"({"type":"Undo"})").find("\"ok\":true")!=std::string::npos);assert(exportWallTopologyJson(topologySession).find("\"nodes\":[")!=std::string::npos);
 assert(topologyCall(R"({"type":"Redo"})").find("\"ok\":true")!=std::string::npos);assert(exportWallTopologyJson(topologySession).find("\"nodes\":[]")!=std::string::npos);
 assert(exportWallTopologyJson(999999).find("Invalid native handle")!=std::string::npos);assert(destroySession(topologySession));

 // Explicit 1000 mm wall-axis invariant: free placement, T, L, X, history and persistence.
 auto assert1000AxisLength=[&](const auto&bytes,std::size_t wallIndex,double expected){assert(std::abs(roomAxisLength(bytes,wallIndex)-expected)<1e-6);};
 auto assert1000WallRecordsEqualN=[&](const auto&left,const auto&right,std::size_t count){for(std::size_t wallIndex=0;wallIndex<count;wallIndex++)for(std::size_t field=0;field<14;field++)assert(roomRecordValue(left,wallIndex,field)==roomRecordValue(right,wallIndex,field));};

 auto t1000Session=createSession();assert(t1000Session);
 auto t1000Call=[&](const char*j){return dispatchCommandJson(t1000Session,j);};
 assert(t1000Call(R"({"type":"CreateLevel","id":"TL","name":"T level","elevationMeters":0,"heightMeters":3})").find(R"("ok":true)")!=std::string::npos);
 assert(t1000Call(R"({"type":"CreateWall","id":"TW1","levelId":"TL","startX":0,"startY":0,"endX":1,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 const auto t1000FreeGeometry=exportRenderGeometry(t1000Session);assert(roomU32(t1000FreeGeometry,16)==1);assert1000AxisLength(t1000FreeGeometry,0,1.0);
 assert(t1000Call(R"({"type":"CreateWall","id":"TW2","levelId":"TL","startX":0.5,"startY":-1,"endX":0.5,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 const auto t1000Topology=exportWallTopologyJson(t1000Session);const auto t1000Node=R"node("xMeters":0.5,"yMeters":0,"degree":3,"wallIds":["TW1","TW2"])node";assert(t1000Topology.find(t1000Node)!=std::string::npos);
 const auto t1000Geometry=exportRenderGeometry(t1000Session);assert(roomU32(t1000Geometry,16)==2);assert1000AxisLength(t1000Geometry,0,1.0);assert1000AxisLength(t1000Geometry,1,1.0);
 const auto t1000Snapshot=exportCanonicalSnapshot(t1000Session);
 assert(t1000Call(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportWallTopologyJson(t1000Session).find(R"("degree":3)") == std::string::npos);
 assert(t1000Call(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(t1000Session)==t1000Snapshot);assert1000WallRecordsEqualN(t1000Geometry,exportRenderGeometry(t1000Session),2);
 auto t1000Restored=createSession();assert(t1000Restored);assert(importCanonicalSnapshot(t1000Restored,t1000Snapshot).find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(t1000Restored)==t1000Snapshot);
 const auto t1000RestoredTopology=exportWallTopologyJson(t1000Restored);assert(t1000RestoredTopology.find(t1000Node)!=std::string::npos);
 const auto t1000RestoredGeometry=exportRenderGeometry(t1000Restored);assert1000AxisLength(t1000RestoredGeometry,0,1.0);assert1000AxisLength(t1000RestoredGeometry,1,1.0);assert1000WallRecordsEqualN(t1000Geometry,t1000RestoredGeometry,2);
 assert(destroySession(t1000Restored));assert(destroySession(t1000Session));

 auto l1000Session=createSession();assert(l1000Session);
 auto l1000Call=[&](const char*j){return dispatchCommandJson(l1000Session,j);};
 assert(l1000Call(R"({"type":"CreateLevel","id":"LL","name":"L level","elevationMeters":0,"heightMeters":3})").find(R"("ok":true)")!=std::string::npos);
 const char*l1000Batch=R"({"type":"Batch","commands":[
  {"type":"CreateWall","id":"LRW0","levelId":"LL","startX":0,"startY":0,"endX":1,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"LRW1","levelId":"LL","startX":1,"startY":0,"endX":1,"endY":1,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"LRW2","levelId":"LL","startX":1,"startY":1,"endX":0,"endY":1,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWall","id":"LRW3","levelId":"LL","startX":0,"startY":1,"endX":0,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2},
  {"type":"CreateWallJoin","id":"LJ0","wallA":"LRW0","endA":true,"wallB":"LRW1","endB":false,"x":1,"y":0},
  {"type":"CreateWallJoin","id":"LJ1","wallA":"LRW1","endA":true,"wallB":"LRW2","endB":false,"x":1,"y":1},
  {"type":"CreateWallJoin","id":"LJ2","wallA":"LRW2","endA":true,"wallB":"LRW3","endB":false,"x":0,"y":1},
  {"type":"CreateWallJoin","id":"LJ3","wallA":"LRW3","endA":true,"wallB":"LRW0","endB":false,"x":0,"y":0}
 ]})";
 assert(l1000Call(l1000Batch).find(R"("ok":true)")!=std::string::npos);
 const auto l1000Snapshot=exportCanonicalSnapshot(l1000Session);const auto l1000Topology=exportWallTopologyJson(l1000Session);assert(l1000Topology.find(R"("degree":2)")!=std::string::npos);
 const auto l1000Geometry=exportRenderGeometry(l1000Session);assert(roomU32(l1000Geometry,16)==4&&roomU32(l1000Geometry,20)==4);for(std::size_t wallIndex=0;wallIndex<4;wallIndex++)assert1000AxisLength(l1000Geometry,wallIndex,1.0);
 assert(l1000Call(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(roomU32(exportRenderGeometry(l1000Session),16)==0);
 assert(l1000Call(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(l1000Session)==l1000Snapshot);assert1000WallRecordsEqualN(l1000Geometry,exportRenderGeometry(l1000Session),4);
 auto l1000Restored=createSession();assert(l1000Restored);assert(importCanonicalSnapshot(l1000Restored,l1000Snapshot).find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(l1000Restored)==l1000Snapshot);const auto l1000RestoredGeometry=exportRenderGeometry(l1000Restored);assert1000WallRecordsEqualN(l1000Geometry,l1000RestoredGeometry,4);for(std::size_t wallIndex=0;wallIndex<4;wallIndex++)assert1000AxisLength(l1000RestoredGeometry,wallIndex,1.0);
 assert(destroySession(l1000Restored));assert(destroySession(l1000Session));

 auto x1000Session=createSession();assert(x1000Session);
 auto x1000Call=[&](const char*j){return dispatchCommandJson(x1000Session,j);};
 assert(x1000Call(R"({"type":"CreateLevel","id":"XL","name":"X level","elevationMeters":0,"heightMeters":3})").find(R"("ok":true)")!=std::string::npos);
 assert(x1000Call(R"({"type":"CreateWall","id":"XW1","levelId":"XL","startX":-0.5,"startY":0,"endX":0.5,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 assert(x1000Call(R"({"type":"CreateWall","id":"XW2","levelId":"XL","startX":0,"startY":-0.5,"endX":0,"endY":0.5,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 const auto x1000Topology=exportWallTopologyJson(x1000Session);const auto x1000Node=R"node("xMeters":0,"yMeters":0,"degree":4,"wallIds":["XW1","XW2"])node";assert(x1000Topology.find(x1000Node)!=std::string::npos);
 const auto x1000Geometry=exportRenderGeometry(x1000Session);assert(roomU32(x1000Geometry,16)==2);assert1000AxisLength(x1000Geometry,0,1.0);assert1000AxisLength(x1000Geometry,1,1.0);const auto x1000Snapshot=exportCanonicalSnapshot(x1000Session);
 assert(x1000Call(R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);assert(exportWallTopologyJson(x1000Session).find(R"("degree":4)") == std::string::npos);
 assert(x1000Call(R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(x1000Session)==x1000Snapshot);assert1000WallRecordsEqualN(x1000Geometry,exportRenderGeometry(x1000Session),2);
 auto x1000Restored=createSession();assert(x1000Restored);assert(importCanonicalSnapshot(x1000Restored,x1000Snapshot).find(R"("ok":true)")!=std::string::npos);assert(exportCanonicalSnapshot(x1000Restored)==x1000Snapshot);const auto x1000RestoredTopology=exportWallTopologyJson(x1000Restored);assert(x1000RestoredTopology.find(x1000Node)!=std::string::npos);
 const auto x1000RestoredGeometry=exportRenderGeometry(x1000Restored);assert1000AxisLength(x1000RestoredGeometry,0,1.0);assert1000AxisLength(x1000RestoredGeometry,1,1.0);assert1000WallRecordsEqualN(x1000Geometry,x1000RestoredGeometry,2);
 assert(destroySession(x1000Restored));assert(destroySession(x1000Session));

 auto interiorJoinSession=createSession();assert(interiorJoinSession);
 const char* interiorJoinSnapshot=R"json({"schemaVersion":1,"projectId":"interior-project","name":"Interior","levels":[{"id":"level","name":"Ground","elevationMeters":0,"heightMeters":3}],"joins":[{"id":"interior-join","wallA":"host","endA":false,"wallB":"branch","endB":true,"point":{"xMeters":2,"yMeters":0}}],"elements":[{"kind":"wall","id":"host","axis":{"start":{"xMeters":0,"yMeters":0},"end":{"xMeters":4,"yMeters":0}},"heightMeters":2.7,"thicknessMeters":0.2,"levelId":"level"},{"kind":"wall","id":"branch","axis":{"start":{"xMeters":2,"yMeters":1},"end":{"xMeters":2,"yMeters":0}},"heightMeters":2.7,"thicknessMeters":0.2,"levelId":"level"}]})json";
 assert(importCanonicalSnapshot(interiorJoinSession,interiorJoinSnapshot).find(R"("ok":true)")!=std::string::npos);
 const auto interiorBefore=exportCanonicalSnapshot(interiorJoinSession);
 const auto interiorMove=dispatchCommandJson(interiorJoinSession,R"({"type":"RotateWall","id":"host","startX":0,"startY":0.5,"endX":4,"endY":0})");
 assert(interiorMove.find(R"("ok":false)")!=std::string::npos);
 assert(exportCanonicalSnapshot(interiorJoinSession)==interiorBefore);
 assert(destroySession(interiorJoinSession));
 auto autoJoinSession=createSessionWithIdentity("auto-t-project","Auto T");assert(autoJoinSession);
 auto autoJoinCall=[&](const char*j){return dispatchCommandJson(autoJoinSession,j);};
 assert(autoJoinCall(R"({"type":"CreateLevel","id":"auto-level","name":"Ground","elevationMeters":0,"heightMeters":3})").find(R"("ok":true)")!=std::string::npos);
 assert(autoJoinCall(R"({"type":"CreateWall","id":"host","levelId":"auto-level","startX":0,"startY":0,"endX":4,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 assert(autoJoinCall(R"({"type":"CreateWall","autoJoin":true,"id":"branch","levelId":"auto-level","startX":2,"startY":1,"endX":2,"endY":0,"heightMeters":2.7,"thicknessMeters":0.2})").find(R"("ok":true)")!=std::string::npos);
 const auto autoJoinGeometry=exportRenderGeometry(autoJoinSession);assert(autoJoinGeometry.size()>=144);
 auto autoJoinU32=[&](const auto&bytes,std::size_t offset){std::uint32_t value=0;for(int i=0;i<4;i++)value|=static_cast<std::uint32_t>(bytes[offset+i])<<(8*i);return value;};
 auto autoJoinF=[&](const auto&bytes,std::size_t offset){const auto bits=autoJoinU32(bytes,offset);float value=0;std::memcpy(&value,&bits,sizeof(value));return value;};
 auto autoJoinAxisLength=[&](const auto&bytes,std::size_t wallIndex){const std::size_t offset=32+wallIndex*56+10*4;return std::hypot(autoJoinF(bytes,offset+8)-autoJoinF(bytes,offset),autoJoinF(bytes,offset+12)-autoJoinF(bytes,offset+4));};
 assert(autoJoinU32(autoJoinGeometry,16)==2);
 // Render records are sorted by ID: branch (1m) precedes host (4m).
 assert(std::abs(autoJoinAxisLength(autoJoinGeometry,0)-1.0f)<1e-5f);
 assert(std::abs(autoJoinAxisLength(autoJoinGeometry,1)-4.0f)<1e-5f);
 const auto autoJoinSnapshot=exportCanonicalSnapshot(autoJoinSession);
 assert(autoJoinSnapshot.find(R"("wallA":"branch")")!=std::string::npos&&autoJoinSnapshot.find(R"("wallB":"host")")!=std::string::npos);
 assert(autoJoinSnapshot.find(R"("xMeters":2)")!=std::string::npos&&autoJoinSnapshot.find(R"("yMeters":0)")!=std::string::npos);
 assert(exportWallTopologyJson(autoJoinSession).find(R"("degree":3)")!=std::string::npos);
 auto autoJoinRestored=createSession();assert(autoJoinRestored);
 assert(importCanonicalSnapshot(autoJoinRestored,autoJoinSnapshot).find(R"("ok":true)")!=std::string::npos);
 assert(exportCanonicalSnapshot(autoJoinRestored)==autoJoinSnapshot);
 assert(dispatchCommandJson(autoJoinRestored,R"({"type":"MoveWall","id":"branch","deltaX":0.5,"deltaY":0})").find(R"("ok":true)")!=std::string::npos);
 const auto autoMovedGeometry=exportRenderGeometry(autoJoinRestored);
 assert(std::abs(autoJoinAxisLength(autoMovedGeometry,0)-1.0f)<1e-5f);
 assert(std::abs(autoJoinAxisLength(autoMovedGeometry,1)-4.0f)<1e-5f);
 const auto autoMoved=exportCanonicalSnapshot(autoJoinRestored);
 assert(autoMoved.find(R"("xMeters":2.5,"yMeters":0)")!=std::string::npos);
 assert(exportWallTopologyJson(autoJoinRestored).find(R"("degree":3)")!=std::string::npos);
 // MoveWall must be reversible and survive canonical snapshot save/reopen.
 assert(dispatchCommandJson(autoJoinRestored,R"({"type":"Undo"})").find(R"("ok":true)")!=std::string::npos);
 assert(exportCanonicalSnapshot(autoJoinRestored)==autoJoinSnapshot);
 assert(dispatchCommandJson(autoJoinRestored,R"({"type":"Redo"})").find(R"("ok":true)")!=std::string::npos);
 assert(exportCanonicalSnapshot(autoJoinRestored)==autoMoved);
 auto movedSave=exportCanonicalSnapshot(autoJoinRestored);
 auto movedReopened=createSession();assert(movedReopened);
 assert(importCanonicalSnapshot(movedReopened,movedSave).find(R"("ok":true)")!=std::string::npos);
 assert(exportCanonicalSnapshot(movedReopened)==movedSave);
 assert(destroySession(movedReopened));
 assert(destroySession(autoJoinRestored));assert(destroySession(autoJoinSession));
 assert(destroySession(h));assert(!destroySession(h));assert(exportCanonicalSnapshot(h).find("Invalid native handle")!=std::string::npos);return 0;}
