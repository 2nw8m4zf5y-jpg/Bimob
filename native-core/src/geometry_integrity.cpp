#include "bimob/geometry_integrity.hpp"
#include <algorithm>
#include <cmath>
#include <unordered_set>
namespace nagaplas::geometry {
namespace {
bool finite(Point2d p) noexcept { return std::isfinite(p.x) && std::isfinite(p.y); }
double cross(Point2d a,Point2d b,Point2d p) noexcept { return (b.x-a.x)*(p.y-a.y)-(b.y-a.y)*(p.x-a.x); }
double dot(Point2d a,Point2d b,Point2d p) noexcept { return (p.x-a.x)*(b.x-a.x)+(p.y-a.y)*(b.y-a.y); }
int orientation(Point2d a,Point2d b,Point2d p) noexcept {
 const double tolerance=kEpsilonMm*std::max(length({a,b}),1.0);
 const double value=cross(a,b,p);
 if(value>tolerance)return 1;
 if(value< -tolerance)return -1;
 return 0;
}
bool point_on_segment(Point2d p,Point2d a,Point2d b) noexcept {
 const double segment_length=length({a,b});
 if(segment_length<=kEpsilonMm)return std::hypot(p.x-a.x,p.y-a.y)<=kEpsilonMm;
 if(std::abs(cross(a,b,p))>kEpsilonMm*segment_length)return false;
 const double projection=dot(a,b,p),tolerance=kEpsilonMm*segment_length,squared=segment_length*segment_length;
 return projection>=-tolerance&&projection<=squared+tolerance;
}
IntegrityReport error(ErrorCode code,const char*message,std::vector<std::string>ids={}) { return {false,code,message,std::move(ids)}; }
bool valid_id(const std::string&id) noexcept { return !id.empty()&&id.find_first_of("\\r\\n\\t")==std::string::npos; }
}
double length(const Segment2d&s) noexcept { return std::hypot(s.b.x-s.a.x,s.b.y-s.a.y); }
IntersectionKind classify_intersection(const Segment2d&s,const Segment2d&t) noexcept {
 if(!finite(s.a)||!finite(s.b)||!finite(t.a)||!finite(t.b))return IntersectionKind::Disjoint;
 const double sl=length(s),tl=length(t);
 const bool s_point=sl<=kEpsilonMm,t_point=tl<=kEpsilonMm;
 if(s_point&&t_point)return std::hypot(s.a.x-t.a.x,s.a.y-t.a.y)<=kEpsilonMm?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 if(s_point)return point_on_segment(s.a,t.a,t.b)?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 if(t_point)return point_on_segment(t.a,s.a,s.b)?IntersectionKind::EndpointTouch:IntersectionKind::Disjoint;
 const int o1=orientation(s.a,s.b,t.a),o2=orientation(s.a,s.b,t.b),o3=orientation(t.a,t.b,s.a),o4=orientation(t.a,t.b,s.b);
 if(o1==0&&o2==0&&o3==0&&o4==0){
  const Segment2d&axis_segment=sl>=tl?s:t;
  const bool use_x=std::abs(axis_segment.b.x-axis_segment.a.x)>=std::abs(axis_segment.b.y-axis_segment.a.y);
  const double a1=use_x?s.a.x:s.a.y,a2=use_x?s.b.x:s.b.y,b1=use_x?t.a.x:t.a.y,b2=use_x?t.b.x:t.b.y;
  const double lo=std::max(std::min(a1,a2),std::min(b1,b2)),hi=std::min(std::max(a1,a2),std::max(b1,b2));
  if(hi<lo-kEpsilonMm)return IntersectionKind::Disjoint;
  if(hi-lo>kEpsilonMm)return IntersectionKind::CollinearOverlap;
  return IntersectionKind::EndpointTouch;
 }
 if(o1*o2<0&&o3*o4<0)return IntersectionKind::ProperIntersection;
 if((o1==0&&point_on_segment(t.a,s.a,s.b))||(o2==0&&point_on_segment(t.b,s.a,s.b))||(o3==0&&point_on_segment(s.a,t.a,t.b))||(o4==0&&point_on_segment(s.b,t.a,t.b)))return IntersectionKind::EndpointTouch;
 return IntersectionKind::Disjoint;
}
IntegrityReport validate_wall(const WallSegmentSpec&w) {
 if(!valid_id(w.id))return error(ErrorCode::InvalidId,"invalid wall ID",{w.id});
 if(!finite(w.axis.a)||!finite(w.axis.b)||!std::isfinite(w.thickness_mm)||!std::isfinite(w.height_mm))return error(ErrorCode::NonFinite,"non-finite",{w.id});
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
 for(auto p:points)if(!finite(p))return error(ErrorCode::NonFinite,"nonfinite point");
 const std::size_t edge_count=closed?points.size():points.size()-1;
 for(std::size_t i=0;i<edge_count;++i){
  Segment2d first{points[i],points[(i+1)%points.size()]};
  if(length(first)<kMinSegmentLengthMm)return error(ErrorCode::SegmentTooShort,"edge <1 mm");
  for(std::size_t j=i+1;j<edge_count;++j){
   if(j==i+1||(closed&&i==0&&j==edge_count-1))continue;
   if(classify_intersection(first,{points[j],points[(j+1)%points.size()]})!=IntersectionKind::Disjoint)return error(ErrorCode::SelfIntersection,"self crossing");
  }
 }
 return {};
}
}
