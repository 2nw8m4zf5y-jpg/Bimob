package com.bimob.app.core.model
data class CreateWallMutation(val wall: Wall) : ModelMutation {
 override val label="Create wall"
 override fun apply(before:Project):Project { require(before.elements.none{it.id==wall.id}){"Entity ID already exists: ${wall.id.value}"};return before.copy(elements=before.elements+WallElement(wall.id,levelId=wall.levelId,axis=wall.axis,heightMeters=wall.height,thicknessMeters=wall.thickness)) }
}
/** Creates a persistent endpoint-to-endpoint wall corner in one project mutation. */
data class CreateWallJoinMutation(val join:WallJoin):ModelMutation {
 override val label="Create wall join"
 override fun apply(before:Project):Project {
  require(join.id.value.isNotBlank()&&join.wallA.value.isNotBlank()&&join.wallB.value.isNotBlank()&&join.wallA!=join.wallB){"Wall join identifiers must be valid and distinct."}
  require(before.joins.none{it.id==join.id}){"Wall join ID already exists: ${join.id.value}"}
  val a=before.walls.firstOrNull{it.id==join.wallA}?:error("Wall join references missing wall: ${join.wallA.value}")
  val b=before.walls.firstOrNull{it.id==join.wallB}?:error("Wall join references missing wall: ${join.wallB.value}")
  require((a.levelId?.value.orEmpty())==(b.levelId?.value.orEmpty())){"WallJoin cannot connect different levels."}
  val expectedA=if(join.endA)a.axis.end else a.axis.start
  val expectedB=if(join.endB)b.axis.end else b.axis.start
  fun close(p:Point2,q:Point2)=kotlin.math.hypot(p.xMeters-q.xMeters,p.yMeters-q.yMeters)<=1e-6
  require(close(expectedA,join.point)&&close(expectedB,join.point)){"Persistent corner join requires matching wall endpoints."}
  require(before.joins.none{((it.wallA==join.wallA&&it.wallB==join.wallB)||(it.wallA==join.wallB&&it.wallB==join.wallA))&&close(it.point,join.point)}){"Duplicate wall join relation."}
  return before.copy(joins=before.joins+join,detachedWallEndpoints=before.detachedWallEndpoints.filterNot{(it.wallId==join.wallA&&it.atEnd==join.endA)||(it.wallId==join.wallB&&it.atEnd==join.endB)})
 }
}
data class UpdateWallMutation(val wall:Wall):ModelMutation {
 override val label="Update wall"
 override fun apply(before:Project):Project { val old=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==wall.id}?:error("Wall does not exist: ${wall.id.value}");return before.copy(elements=before.elements.map{if(it.id==wall.id)old.copy(axis=wall.axis,heightMeters=wall.height,thicknessMeters=wall.thickness,levelId=wall.levelId)else it}) }
}
data class CreateLevelMutation(val level: Level) : ModelMutation {
 override val label="Create level"
 override fun apply(before:Project):Project { require(before.levels.none{it.id==level.id}){"Level ID already exists: ${level.id.value}"};require(before.elements.none{it.id==level.id}){"Entity ID already exists: ${level.id.value}"};return before.copy(levels=before.levels+level) }
}
/** Resize along the existing axis direction, anchored at its start point. */
data class ResizeWallMutation(val wallId: ModelId,val targetLengthMeters:Double):ModelMutation {
 override val label="Resize wall"
 override fun apply(before:Project):Project {
  require(targetLengthMeters.isFinite()&&targetLengthMeters>0.0){"Target wall length must be positive and finite."}
  val w=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==wallId}?:error("Wall does not exist: ${wallId.value}")
  val dx=w.axis.end.xMeters-w.axis.start.xMeters;val dy=w.axis.end.yMeters-w.axis.start.yMeters;val old=w.axis.lengthMeters
  require(old.isFinite()&&old>0.0){"Wall axis must have positive finite length."}
  val scale=targetLengthMeters/old
  val axis=WallAxis(w.axis.start,Point2(w.axis.start.xMeters+dx*scale,w.axis.start.yMeters+dy*scale))
  val movedEnd=w.axis.end
  val endpointChanged=kotlin.math.hypot(axis.end.xMeters-movedEnd.xMeters,axis.end.yMeters-movedEnd.yMeters)>1e-12
  fun atMovedEnd(p:Point2)=kotlin.math.hypot(p.xMeters-movedEnd.xMeters,p.yMeters-movedEnd.yMeters)<=1e-6
  val joins=if(endpointChanged)before.joins.filterNot{(it.wallA==wallId&&it.endA&&atMovedEnd(it.point))||(it.wallB==wallId&&it.endB&&atMovedEnd(it.point))}else before.joins
  return before.copy(elements=before.elements.map{if(it.id==wallId)w.copy(axis=axis)else it},joins=joins,detachedWallEndpoints=if(endpointChanged)(before.detachedWallEndpoints+WallEndpointDetach(wallId,true)).distinct()else before.detachedWallEndpoints)
 }
}
data class CreateOpeningMutation(val opening:Opening):ModelMutation {
 override val label="Create opening"
 override fun apply(before:Project):Project { require(before.elements.none{it.id==opening.id}){"Entity ID already exists: ${opening.id.value}"};return before.copy(elements=before.elements+OpeningElement(opening)) }
}
data class UpdateOpeningMutation(val opening:Opening):ModelMutation {
 override val label="Update opening"
 override fun apply(before:Project):Project { require(before.openings.any{it.id==opening.id}){"Opening does not exist: ${opening.id.value}"};return before.copy(elements=before.elements.map{if(it is OpeningElement&&it.opening.id==opening.id)it.copy(opening=opening)else it}) }
}
data class DeleteOpeningMutation(val openingId:ModelId):ModelMutation {
 override val label="Delete opening"
 override fun apply(before:Project):Project { require(before.openings.any{it.id==openingId}){"Opening does not exist: ${openingId.value}"};return before.copy(elements=before.elements.filterNot{it is OpeningElement&&it.opening.id==openingId}) }
}
data class CreateCatalogInstanceMutation(val instance:CatalogInstance):ModelMutation {
 override val label="Create catalog instance"
 override fun apply(before:Project):Project { require(before.elements.none{it.id==instance.id}){"Entity ID already exists: ${instance.id.value}"};return before.copy(elements=before.elements+CatalogInstanceElement(instance)) }
}
data class UpdateCatalogInstanceMutation(val instance:CatalogInstance):ModelMutation {
 override val label="Update catalog instance"
 override fun apply(before:Project):Project { require(before.catalogInstances.any{it.id==instance.id}){"Catalog instance does not exist: ${instance.id.value}"};return before.copy(elements=before.elements.map{if(it is CatalogInstanceElement&&it.instance.id==instance.id)it.copy(instance=instance)else it}) }
}
data class DeleteCatalogInstanceMutation(val instanceId:ModelId):ModelMutation {
 override val label="Delete catalog instance"
 override fun apply(before:Project):Project { require(before.catalogInstances.any{it.id==instanceId}){"Catalog instance does not exist: ${instanceId.value}"};return before.copy(elements=before.elements.filterNot{it is CatalogInstanceElement&&it.instance.id==instanceId}) }
}

/** Moves a wall endpoint and propagates the edit through persistent endpoint joins atomically. */
data class MoveWallEndpointMutation(val wallId:ModelId,val movedStart:Boolean,val point:Point2):ModelMutation {
 override val label="Move wall endpoint"
 override fun apply(before:Project):Project {
  require(point.xMeters.isFinite()&&point.yMeters.isFinite()){"Endpoint coordinates must be finite."}
  val invalidSourceJoin=ModelValidator.validate(before).firstOrNull{it.code.startsWith("wall.join.")}
  require(invalidSourceJoin==null){invalidSourceJoin?.message?:"Persistent wall join is invalid."}
  val wall=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==wallId}?:error("Wall does not exist: ${wallId.value}")
  val selectedEndpointBefore=if(movedStart)wall.axis.start else wall.axis.end
  val affectedAxes=mutableMapOf<ModelId,WallAxis>()
  affectedAxes[wallId]=if(movedStart)wall.axis.copy(start=point)else wall.axis.copy(end=point)
  val updatedJoins=before.joins.map{join->
   val isA=join.wallA==wallId&&join.endA==!movedStart
   val isB=join.wallB==wallId&&join.endB==!movedStart
   if(!isA&&!isB)join else {
    val otherId=if(isA)join.wallB else join.wallA
    require(otherId!=wallId){"A wall join must connect distinct walls."}
    val other=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==otherId}?:error("WallJoin references missing adjacent wall: ${otherId.value}")
    require((wall.levelId?.value.orEmpty())==(other.levelId?.value.orEmpty())){"WallJoin cannot propagate an endpoint across levels."}
    val otherStart=if(isA)!join.endB else !join.endA
    val otherEndpointBefore=if(otherStart)other.axis.start else other.axis.end
    fun close(a:Point2,b:Point2)=kotlin.math.hypot(a.xMeters-b.xMeters,a.yMeters-b.yMeters)<=1e-6
    // A persistent T/X attachment is not an endpoint pair. Keep the join and
    // neighboring canonical axis unchanged unless both selected endpoints meet it.
    if(!close(selectedEndpointBefore,join.point)||!close(otherEndpointBefore,join.point))join else {
     val currentAxis=affectedAxes[otherId]?:other.axis
     affectedAxes[otherId]=if(otherStart)currentAxis.copy(start=point)else currentAxis.copy(end=point)
     join.copy(point=point)
    }
   }
  }
  val elements=before.elements.map{element->
   if(element is WallElement)affectedAxes[element.id]?.let{element.copy(axis=it)}?:element else element
  }
  val result=before.copy(elements=elements,joins=updatedJoins)
  val invalidResultJoin=ModelValidator.validate(result).firstOrNull{it.code.startsWith("wall.join.")}
  require(invalidResultJoin==null){invalidResultJoin?.message?:"Endpoint mutation would invalidate persistent wall topology."}
  return result
 }
}

/** Removes a topology connection without changing either wall's geometric endpoints. */
data class DeleteWallJoinMutation(val joinId:ModelId):ModelMutation {
 override val label="Delete wall join"
 override fun apply(before:Project):Project {
  val join=before.joins.firstOrNull{it.id==joinId}?:error("Wall join does not exist: ${joinId.value}")
  val wallA=before.walls.firstOrNull{it.id==join.wallA};val wallB=before.walls.firstOrNull{it.id==join.wallB}
  val markers=before.detachedWallEndpoints.toMutableList()
  fun close(a:Point2,b:Point2)=kotlin.math.hypot(a.xMeters-b.xMeters,a.yMeters-b.yMeters)<=1e-6
  if(wallA!=null){if(close(wallA.axis.start,join.point))markers+=WallEndpointDetach(join.wallA,false);if(close(wallA.axis.end,join.point))markers+=WallEndpointDetach(join.wallA,true)}
  if(wallB!=null){if(close(wallB.axis.start,join.point))markers+=WallEndpointDetach(join.wallB,false);if(close(wallB.axis.end,join.point))markers+=WallEndpointDetach(join.wallB,true)}
  return before.copy(joins=before.joins.filterNot{it.id==joinId},detachedWallEndpoints=markers.distinct())
 }
}
data class DeleteWallJoinMutation(val joinId:ModelId):ModelMutation {
 override val label="Delete wall join"
 override fun apply(before:Project):Project {require(before.joins.any{it.id==joinId}){"Wall join does not exist: ${joinId.value}"};return before.copy(joins=before.joins.filterNot{it.id==joinId})}
}
