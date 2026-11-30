#include "bimob/geometry_integrity.hpp"
#include <algorithm>
#include <cmath>
#include <unordered_set>
namespace nagaplas::geometry {
namespace {
bool finite(Point2d p) noexcept { return std::isfinite(p.x) && std::isfinite(p.y); }
bool in_domain(Point2d p) noexcept { return finite(p)&&std::abs(p.x)<=kMaxCoordinateMm&&std::abs(p.y)<=kMaxCoordinateMm; }
double cross(Point2d a,Point2d b,Point2d p) noexcept { return (b.x-a.x)*(p.y-a.y)-(b.y-a.y)*(p.x-a.x); }
double perpendicular_distance(Point2d a,Point2d b,Point2d p) noexcept {
 const double len=std::hypot(b.x-a.x,b.y-a.y);
 if(len<=kEpsilonMm)return std::hypot(p.x-a.x,p.y-a.y);
 return std::abs(cross(a,b,p))/len;
}
int orientation(Point2d a,Point2d b,Point2d p) noexcept {
 const double distance=perpendicular_distance(a,b,p);
 if(distance<=kEpsilonMm)return 0;
 return cross(a,b,p)>0?1:-1;
}
bool point_on_segment(Point2d p,Point2d a,Point2d b) noexcept {
 const double dx=b.x-a.x,dy=b.y-a.y,segment_length=std::hypot(dx,dy);
 if(segment_length<=kEpsilonMm)return std::hypot(p.x-a.x,p.y-a.y)<=kEpsilonMm;
 if(perpendicular_distance(a,b,p)>kEpsilonMm)return false;
 const double scale=std::max(std::abs(dx),std::abs(dy));
 const double ux=dx/scale,uy=dy/scale,vx=(p.x-a.x)/scale,vy=(p.y-a.y)/scale;
 const double t=(vx*ux+vy*uy)/(ux*ux+uy*uy),tolerance=kEpsilonMm/segment_length;
 return t>=-tolerance&&t<=1.0+tolerance;
}
struct Aabb { double min_x,min_y,max_x,max_y; };
Aabb bounds(const Segment2d&s) noexcept { return {std::min(s.a.x,s.b.x),std::min(s.a.y,s.b.y),std::max(s.a.x,s.b.x),std::max(s.a.y,s.b.y)}; }
bool same_point(Point2d a,Point2d b) noexcept { return std::hypot(a.x-b.x,a.y-b.y)<=kEpsilonMm; }
bool disjoint_aabb(const Aabb&a,const Aabb&b) noexcept {
 return a.max_x+kEpsilonMm<b.min_x||b.max_x+kEpsilonMm<a.min_x||a.max_y+kEpsilonMm<b.min_y||b.max_y+kEpsilonMm<a.min_y;
}
IntegrityReport error(ErrorCode code,const char*message,std::vector<std::string>ids={}) { return {false,code,message,std::move(ids)}; }
bool valid_id(const std::string&id) noexcept {
 if(id.empty()||id.size()>128)return false;
 for(unsigned char c:id) {
  if(!((c>='A'&&c<='Z')||(c>='a'&&c<='z')||(c>='0'&&c<='9')||c=='.'||c=='_'||c==':'||c=='-'))return false;
 }
 return true;
}
bool coordinates_valid(const Segment2d&s) noexcept { return in_domain(s.a)&&in_domain(s.b); }
}
double length(const Segment2d&s) noexcept { return std::hypot(s.b.x-s.a.x,s.b.y-s.a.y); }
IntersectionKind classify_intersection(const Segment2d&s,const Segment2d&t) noexcept {
 if(!coordinates_valid(s)||!coordinates_valid(t))return IntersectionKind::Disjoint;
 const double sl=length(s),tl=length(t);
 const bool s_point=sl<=kEpsilonMm,t_point=tl<=kEpsilonMm;
 if(s_point&&t_point)return std::hypot(s.a.x-t.a.x,s.a.y-t.a.y)<=kEpsilonMm?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 if(s_point)return point_on_segment(s.a,t.a,t.b)?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 if(t_point)return point_on_segment(t.a,s.a,s.b)?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 if(perpendicular_distance(s.a,s.b,t.a)<=kEpsilonMm&&perpendicular_distance(s.a,s.b,t.b)<=kEpsilonMm&&perpendicular_distance(t.a,t.b,s.a)<=kEpsilonMm&&perpendicular_distance(t.a,t.b,s.b)<=kEpsilonMm){
  const Segment2d&axis_segment=sl>=tl?s:t;
  const bool use_x=std::abs(axis_segment.b.x-axis_segment.a.x)>=std::abs(axis_segment.b.y-axis_segment.a.y);
  const double a1=use_x?s.a.x:s.a.y,a2=use_x?s.b.x:s.b.y,b1=use_x?t.a.x:t.a.y,b2=use_x?t.b.x:t.b.y;
  const double lo=std::max(std::min(a1,a2),std::min(b1,b2)),hi=std::min(std::max(a1,a2),std::max(b1,b2));
  if(hi<lo-kEpsilonMm)return IntersectionKind::Disjoint;
  if(hi-lo>kEpsilonMm)return IntersectionKind::CollinearOverlap;
  return IntersectionKind::EndpointTouch;
 }
 const int o1=orientation(s.a,s.b,t.a),o2=orientation(s.a,s.b,t.b),o3=orientation(t.a,t.b,s.a),o4=orientation(t.a,t.b,s.b);
 if(o1*o2<0&&o3*o4<0)return IntersectionKind::ProperIntersection;
 if(o1==0&&point_on_segment(t.a,s.a,s.b))return IntersectionKind::EndpointTouch;
 if(o2==0&&point_on_segment(t.b,s.a,s.b))return IntersectionKind::EndpointTouch;
 if(o3==0&&point_on_segment(s.a,t.a,t.b))return IntersectionKind::EndpointTouch;
 if(o4==0&&point_on_segment(s.b,t.a,t.b))return IntersectionKind::EndpointTouch;
 return IntersectionKind::Disjoint;
}
IntegrityReport validate_wall(const WallSegmentSpec&w) {
 if(!valid_id(w.id))return error(ErrorCode::InvalidId,"invalid wall ID",{w.id});
 if(!finite(w.axis.a)||!finite(w.axis.b)||!std::isfinite(w.thickness_mm)||!std::isfinite(w.height_mm))return error(ErrorCode::NonFinite,"non-finite",{w.id});
 if(!coordinates_valid(w.axis))return error(ErrorCode::CoordinateOutOfBounds,"coordinate outside supported domain",{w.id});
 if(length(w.axis)<kMinSegmentLengthMm)return error(ErrorCode::SegmentTooShort,"length < 1 mm",{w.id});
 if(w.thickness_mm<10||w.thickness_mm>5000)return error(ErrorCode::InvalidThickness,"thickness bounds",{w.id});
 if(w.height_mm<100||w.height_mm>100000)return error(ErrorCode::InvalidHeight,"height bounds",{w.id});
 return {};
}
IntegrityReport validate_segments(const std::vector<WallSegmentSpec>&walls) {
 std::unordered_set<std::string>ids;
 for(const auto&w:walls){auto report=validate_wall(w);if(!report.is_valid)return report;if(!ids.insert(w.id).second)return error(ErrorCode::DuplicateId,"duplicate ID",{w.id});}
 for(std::size_t i=0;i<walls.size();++i)for(std::size_t j=i+1;j<walls.size();++j){
  const auto&a=walls[i].axis;const auto&b=walls[j].axis;
  if(disjoint_aabb(bounds(a),bounds(b)))continue;
  const bool duplicate=(std::hypot(a.a.x-b.a.x,a.a.y-b.a.y)<=kEpsilonMm&&std::hypot(a.b.x-b.b.x,a.b.y-b.b.y)<=kEpsilonMm)||(std::hypot(a.a.x-b.b.x,a.a.y-b.b.y)<=kEpsilonMm&&std::hypot(a.b.x-b.a.x,a.b.y-b.a.y)<=kEpsilonMm);
  if(duplicate)return error(ErrorCode::DuplicateSegment,"duplicate",{walls[i].id,walls[j].id});
  const auto kind=classify_intersection(a,b);
  if(kind==IntersectionKind::CollinearOverlap)return error(ErrorCode::CollinearOverlap,"overlap",{walls[i].id,walls[j].id});
  if(kind==IntersectionKind::ProperIntersection)return error(ErrorCode::SelfIntersection,"crossing",{walls[i].id,walls[j].id});
 }
 return {};
}
IntegrityReport validate_contour(const std::vector<Point2d>&points,bool closed) {
 if(points.size()<(closed?3u:2u))return error(ErrorCode::SegmentTooShort,"too few points");
 for(auto p:points){if(!finite(p))return error(ErrorCode::NonFinite,"nonfinite point");if(!in_domain(p))return error(ErrorCode::CoordinateOutOfBounds,"point outside supported domain");}
 const std::size_t edge_count=closed?points.size():points.size()-1;
 for(std::size_t i=0;i<edge_count;++i){
  Segment2d first{points[i],points[(i+1)%points.size()]};
  if(length(first)<kMinSegmentLengthMm)return error(ErrorCode::SegmentTooShort,"edge <1 mm");
  const Aabb first_box=bounds(first);
  for(std::size_t j=i+1;j<edge_count;++j){
   Segment2d second{points[j],points[(j+1)%points.size()]};
   if(disjoint_aabb(first_box,bounds(second)))continue;
   const bool adjacent=(j==i+1)||(closed&&i==0&&j==edge_count-1);
   const Point2d shared=closed&&i==0&&j==edge_count-1?points[0]:points[i+1];
   const auto kind=classify_intersection(first,second);
   if(!adjacent){if(kind!=IntersectionKind::Disjoint)return error(ErrorCode::SelfIntersection,"self crossing");continue;}
   const bool expected_shared=closed&&i==0&&j==edge_count-1
       ? same_point(first.a,shared)&&same_point(second.b,shared)
       : same_point(first.b,shared)&&same_point(second.a,shared);
   const Point2d first_other=closed&&i==0&&j==edge_count-1?first.b:first.a;
   const Point2d second_other=closed&&i==0&&j==edge_count-1?second.a:second.b;
   const bool extra_contact=point_on_segment(first_other,second.a,second.b)||point_on_segment(second_other,first.a,first.b);
   if(kind!=IntersectionKind::EndpointTouch||!expected_shared||extra_contact)
       return error(kind==IntersectionKind::CollinearOverlap?ErrorCode::CollinearOverlap:ErrorCode::SelfIntersection,"invalid adjacent edge contact");
  }
 }
 return {};
}
}
