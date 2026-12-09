package com.bimob.app.core.model

import com.bimob.app.core.dependency.WallGeometry
import com.bimob.app.core.dependency.OpeningCut
import com.bimob.app.core.dependency.EntityProperty
import com.bimob.app.core.dependency.PropertyAspect

/** Typed wall mutations intended to be portable across Kotlin and the future native command ABI. */
data class AddWallCommand(val wall: WallElement) : ModelMutation {
    override val label = "Add wall"
    override fun apply(before: Project): Project {
        require(before.elements.none { it.id == wall.id }) { "Wall ID already exists: ${wall.id.value}" }
        return before.copy(elements = before.elements + wall)
    }
}

private fun wallPointsClose(a:Point2,b:Point2)=kotlin.math.hypot(a.xMeters-b.xMeters,a.yMeters-b.yMeters)<=1e-6
private fun wallPointOnFiniteAxis(point:Point2,axis:WallAxis):Boolean{
 val dx=axis.end.xMeters-axis.start.xMeters;val dy=axis.end.yMeters-axis.start.yMeters;val l2=dx*dx+dy*dy
 if(!l2.isFinite()||l2<=1e-18)return false
 val t=((point.xMeters-axis.start.xMeters)*dx+(point.yMeters-axis.start.yMeters)*dy)/l2
 if(!t.isFinite()||t < -1e-6||t > 1.0+1e-6)return false
 return kotlin.math.hypot(point.xMeters-(axis.start.xMeters+t*dx),point.yMeters-(axis.start.yMeters+t*dy))<=1e-6
}
private fun intersectWallAxesWithinMovedSegment(moved:WallAxis,other:WallAxis):Point2?{
 val rx=moved.end.xMeters-moved.start.xMeters;val ry=moved.end.yMeters-moved.start.yMeters
 val sx=other.end.xMeters-other.start.xMeters;val sy=other.end.yMeters-other.start.yMeters
 val qx=other.start.xMeters-moved.start.xMeters;val qy=other.start.yMeters-moved.start.yMeters
 val den=rx*sy-ry*sx;if(!den.isFinite()||kotlin.math.abs(den)<=1e-12)return null
 val t=(qx*sy-qy*sx)/den;if(!t.isFinite()||t < -1e-6||t > 1.0+1e-6)return null
 return Point2(moved.start.xMeters+t*rx,moved.start.yMeters+t*ry)
}
data class MoveWallCommand(val wallId: ModelId, val deltaX: Double, val deltaY: Double) : ModelMutation {
 override val label="Move wall"
 override fun apply(before:Project):Project{
  require(deltaX.isFinite()&&deltaY.isFinite())
  val wall=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==wallId}?:error("Wall does not exist: ${wallId.value}")
  val translated=WallAxis(Point2(wall.axis.start.xMeters+deltaX,wall.axis.start.yMeters+deltaY),Point2(wall.axis.end.xMeters+deltaX,wall.axis.end.yMeters+deltaY))
  val changedAxes=mutableMapOf(wallId to translated)
  val joins=before.joins.map{join->
   if(join.wallA!=wallId&&join.wallB!=wallId)return@map join
   val otherId=if(join.wallA==wallId)join.wallB else join.wallA
   val other=before.elements.filterIsInstance<WallElement>().firstOrNull{it.id==otherId}?:error("WallJoin references missing adjacent wall: ${otherId.value}")
   require(wall.levelId==other.levelId){"WallJoin cannot propagate across levels."}
   require(wallPointOnFiniteAxis(join.point,wall.axis)){"WallJoin is not on the moved wall axis."}
   val otherAxis=changedAxes[otherId]?:other.axis
   val newJoint=intersectWallAxesWithinMovedSegment(translated,otherAxis)?:run{
    require(wallPointsClose(otherAxis.start,join.point)||wallPointsClose(otherAxis.end,join.point)){"Parallel interior WallJoin cannot move without changing its host axis."}
    Point2(join.point.xMeters+deltaX,join.point.yMeters+deltaY)
   }
   val atStart=wallPointsClose(otherAxis.start,join.point);val atEnd=wallPointsClose(otherAxis.end,join.point)
   if(atStart||atEnd)changedAxes[otherId]=otherAxis.copy(start=if(atStart)newJoint else otherAxis.start,end=if(atEnd)newJoint else otherAxis.end)
   else require(wallPointOnFiniteAxis(newJoint,otherAxis)){"Moved WallJoin would leave the adjacent finite axis."}
   join.copy(point=newJoint)
  }
  val result=before.copy(elements=before.elements.map{e->if(e is WallElement)changedAxes[e.id]?.let{e.copy(axis=it)}?:e else e},joins=joins)
  val invalid=ModelValidator.validate(result).firstOrNull{it.code.startsWith("wall.join.")}
  require(invalid==null){invalid?.message?:"Moved wall would invalidate persistent topology."}
  return result
 }
}

/** Explicit detach preserves canonical axes and removes only relations incident to the wall. */
data class DetachWallCommand(val wallId:ModelId):ModelMutation{
 override val label="Detach wall"
 override fun apply(before:Project):Project{
  require(before.elements.any{it is WallElement&&it.id==wallId}){"Wall does not exist: ${wallId.value}"}
  val markers=(before.detachedWallEndpoints+WallEndpointDetach(wallId,false)+WallEndpointDetach(wallId,true)).distinct()
  return before.copy(joins=before.joins.filterNot{it.wallA==wallId||it.wallB==wallId},detachedWallEndpoints=markers)
 }
}

data class DeleteWallCommand(val wallId: ModelId) : ModelMutation {
    override val label = "Delete wall"
    override fun apply(before: Project): Project = cascade(before)
    override fun stage(before: Project, context: TransactionContext): Project {
        before.openings.filter { it.hostWallId == wallId }.forEach { context.removeDependencyNode(OpeningCut(it.id)) }
        before.catalogInstances.filter { it.hostWallId == wallId }.forEach { context.removeDependencyNode(EntityProperty(it.id, PropertyAspect.HOST)) }
        context.removeDependencyNode(WallGeometry(wallId))
        return cascade(before)
    }
    private fun cascade(before: Project): Project {
        require(before.elements.any { it is WallElement && it.id == wallId }) { "Wall does not exist: ${wallId.value}" }
        return before.copy(
            elements = before.elements.filterNot { e ->
                e.id == wallId || (e is OpeningElement && e.opening.hostWallId == wallId) ||
                    (e is CatalogInstanceElement && e.instance.hostWallId == wallId)
            },
            // Joins are project relations, not wall-owned child elements. Remove every
            // relation touching the deleted wall in the same candidate transaction.
            joins = before.joins.filterNot { it.wallA == wallId || it.wallB == wallId },
            detachedWallEndpoints = before.detachedWallEndpoints.filterNot { it.wallId == wallId }
        )
    }
}

data class SetWallThicknessCommand(val wallId: ModelId, val thicknessMeters: Double) : ModelMutation {
    override val label = "Change wall thickness"
    override fun apply(before: Project): Project {
        require(thicknessMeters.isFinite() && thicknessMeters > 0.0)
        return before.copy(elements = before.elements.map { element ->
            if (element is WallElement && element.id == wallId) element.copy(thicknessMeters = thicknessMeters) else element
        })
    }
}
