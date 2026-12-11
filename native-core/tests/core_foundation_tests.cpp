#include "bimob/unit_system.hpp"
#include "bimob/geometry_integrity.hpp"
#include "bimob/command_dispatcher.hpp"
#include <cassert>
#include <cmath>
#include <limits>
#include <type_traits>
#include <iostream>
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::None)==0);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::InvalidId)==1);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::NonFinite)==2);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::SegmentTooShort)==3);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::InvalidThickness)==4);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::InvalidHeight)==5);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::DuplicateId)==6);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::SelfIntersection)==7);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::DuplicateSegment)==8);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::CollinearOverlap)==9);
static_assert(static_cast<int32_t>(nagaplas::geometry::ErrorCode::CoordinateOutOfBounds)==10);
static_assert(!std::is_convertible_v<nagaplas::units::Millimeters,nagaplas::units::Degrees>);
static_assert(!std::is_convertible_v<nagaplas::units::Degrees,nagaplas::units::Millimeters>);
namespace {
using namespace nagaplas::geometry;
void expect_valid(const IntegrityReport&r){assert(r.is_valid);assert(r.error_code==ErrorCode::None);assert(r.diagnostic.empty());assert(r.problem_ids.empty());assert(r.is_valid==(r.error_code==ErrorCode::None));}
void expect_invalid(const IntegrityReport&r,ErrorCode e,std::vector<std::string>ids={}){if(r.is_valid||r.error_code!=e||r.diagnostic.empty()||r.problem_ids!=ids)std::cerr<<"Mismatch expected "<<static_cast<int>(e)<<" actual "<<static_cast<int>(r.error_code)<<" valid "<<r.is_valid<<" diagnostic "<<r.diagnostic<<" ids "<<r.problem_ids.size()<<"\\n";assert(!r.is_valid);assert(r.error_code==e);assert(!r.diagnostic.empty());assert(r.problem_ids==ids);assert(r.is_valid==(r.error_code==ErrorCode::None));}
WallSegmentSpec wall(std::string id,Segment2d s){return {std::move(id),s,200,2700};}
void t1(){using namespace nagaplas::units;assert(mm_to_m(Millimeters(2500))==2.5);assert(m_to_mm(2.5).value()==2500);assert(area_mm2_to_m2(1e6).value()==1);assert(volume_mm3_to_m3(1e9).value()==1);assert(std::abs(deg_to_rad(Degrees(180)).value()-std::acos(-1.))<1e-12);assert(std::abs(rad_to_deg(Radians(std::acos(-1.))).value()-180)<1e-12);assert(normalize_0_360(Degrees(-90)).value()==270);assert(normalize_minus180_180(Degrees(270)).value()==-90);bool e=false;try{Millimeters(std::numeric_limits<double>::quiet_NaN());}catch(const std::invalid_argument&){e=true;}assert(e);e=false;try{Degrees(std::numeric_limits<double>::infinity());}catch(const std::invalid_argument&){e=true;}assert(e);}
void t2(){expect_valid(validate_wall(wall("wall-1",{{0,0},{100,0}})));
 expect_invalid(validate_wall(wall("",{{0,0},{100,0}})),ErrorCode::InvalidId,{""});
 expect_invalid(validate_wall(wall("bad id",{{0,0},{100,0}})),ErrorCode::InvalidId,{"bad id"});
 expect_invalid(validate_wall(wall("control\x01",{{0,0},{100,0}})),ErrorCode::InvalidId,{"control\x01"});
 expect_invalid(validate_wall(wall(std::string("ab\0cd",5),{{0,0},{100,0}})),ErrorCode::InvalidId,{std::string("ab\0cd",5)});
 expect_invalid(validate_wall(wall(std::string(129,'x'),{{0,0},{100,0}})),ErrorCode::InvalidId,{std::string(129,'x')});
 expect_valid(validate_wall(wall(std::string(128,'x'),{{0,0},{100,0}})));
 expect_invalid(validate_wall(wall("oversize",{{1e12+1,0},{1e12+101,0}})),ErrorCode::CoordinateOutOfBounds,{"oversize"});
 expect_valid(validate_wall(wall("large",{{1e9,1e9},{1e9+100,1e9}})));
 expect_valid(validate_wall(wall("micro",{{0,0},{1.0001,0}})));
 expect_invalid(validate_wall(wall("short",{{0,0},{.9999,0}})),ErrorCode::SegmentTooShort,{"short"});
 expect_invalid(validate_wall(wall("nan",{{NAN,0},{100,0}})),ErrorCode::NonFinite,{"nan"});
 expect_invalid(validate_wall({"thickness",{{0,0},{100,0}},0,2700}),ErrorCode::InvalidThickness,{"thickness"});
 expect_invalid(validate_wall({"height",{{0,0},{100,0}},200,99}),ErrorCode::InvalidHeight,{"height"});
 expect_invalid(validate_segments({wall("dup",{{0,0},{100,0}}),wall("dup",{{0,10},{100,10}})}),ErrorCode::DuplicateId,{"dup"});}
void t2geom(){assert(classify_intersection({{0,0},{2,2}},{{0,2},{2,0}})==IntersectionKind::ProperIntersection);
 assert(classify_intersection({{0,0},{2,0}},{{1,0},{3,0}})==IntersectionKind::CollinearOverlap);
 assert(classify_intersection({{0,0},{1,0}},{{1,0},{1,1}})==IntersectionKind::EndpointTouch);
 assert(classify_intersection({{0,0},{1,0}},{{2,0},{3,0}})==IntersectionKind::Disjoint);
 assert(classify_intersection({{2,1},{2,1}},{{2,0},{2,3}})==IntersectionKind::EndpointTouch);
 assert(classify_intersection({{2,4},{2,4}},{{2,0},{2,3}})==IntersectionKind::Disjoint);
 assert(classify_intersection({{2,1},{2,1}},{{2,1},{2,1}})==IntersectionKind::EndpointTouch);
 assert(classify_intersection({{2,1},{2,1}},{{2,1.01},{2,1.01}})==IntersectionKind::Disjoint);
 for(double deg:{15.,37.,73.}){double r=deg*std::acos(-1.)/180.,c=std::cos(r),s=std::sin(r);Segment2d a{{-10*c,-10*s},{10*c,10*s}},b{{-10*s,10*c},{10*s,-10*c}};assert(classify_intersection(a,b)==IntersectionKind::ProperIntersection);Segment2d separated{{-10*c+3,-10*s+3},{10*c+3,10*s+3}};assert(classify_intersection(a,separated)==IntersectionKind::Disjoint);}
 assert(classify_intersection({{0,0},{10000,0}},{{0,.5e-6},{10000,.5e-6}})==IntersectionKind::CollinearOverlap);
 assert(classify_intersection({{0,0},{10000,0}},{{0,2e-6},{10000,2e-6}})==IntersectionKind::Disjoint);}
void t3(){expect_valid(validate_contour({{0,0},{100,0}} ,false));expect_valid(validate_contour({{0,0},{100,0},{100,100},{0,100}}));expect_valid(validate_contour({{0,0},{100,0},{120,100},{0,100}}));expect_invalid(validate_contour({{0,0},{100,100},{0,100},{100,0}}),ErrorCode::SelfIntersection);expect_invalid(validate_contour({{0,0},{100,0},{50,0}},false),ErrorCode::CollinearOverlap);expect_invalid(validate_contour({{0,0},{100,0},{50,0},{50,100}},false),ErrorCode::CollinearOverlap);expect_invalid(validate_contour({{0,0},{100,0},{50,0},{50,100}},true),ErrorCode::CollinearOverlap);expect_invalid(validate_contour({{0,0},{100,0},{100,100},{150,0}},true),ErrorCode::CollinearOverlap);expect_valid(validate_contour({{0,0},{100,0},{100,100},{0,100}}));expect_invalid(validate_contour({{0,0},{100,0},{50,0},{50,100}},false),ErrorCode::CollinearOverlap);expect_invalid(validate_contour({{0,0},{1e12+1,0},{0,100}}),ErrorCode::CoordinateOutOfBounds);expect_invalid(validate_segments({wall("a",{{0,0},{100,0}}),wall("b",{{50,0},{150,0}})}),ErrorCode::CollinearOverlap,{"a","b"});expect_invalid(validate_segments({wall("a",{{0,0},{100,0}}),wall("b",{{50,-50},{50,50}})}),ErrorCode::SelfIntersection,{"a","b"});expect_valid(validate_segments({wall("a",{{0,0},{100,0}}),wall("b",{{0,10},{100,10}})}));}
void t4(){using namespace nagaplas::transactions;CommandDispatcher d;auto f=[](const std::string&,const std::string&p,std::string&o){o=p;return true;};assert(d.dispatch("p","r1","s1",f,0).scene_revision==1);assert(d.dispatch("p","r2","s2",f,0).code==ResultCode::RevisionMismatch);auto du=d.dispatch("p","r1","s1",f);assert(du.code==ResultCode::Duplicate&&du.is_duplicate);assert(d.dispatch("p","r1","different",f).code==ResultCode::IdempotencyConflict);assert(d.dispatch("p","r2","s2",f,1).scene_revision==2);d.reset("new");assert(d.revision()==0&&d.state()=="new");assert(d.dispatch("p","r1","s1",f,0).code==ResultCode::Applied);}
}
int main(){t1();t2();t2geom();t3();t4();std::cout<<"core foundation tests passed\\n";}
