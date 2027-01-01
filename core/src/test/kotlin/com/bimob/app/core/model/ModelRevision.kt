package com.bimob.app.core.model

import com.bimob.app.core.dependency.DependencyGraph
import com.bimob.app.core.dependency.DependencyNodeKey
import com.bimob.app.core.dependency.DerivedValue

/** Immutable revision snapshot used by the retained dependency/revision persistence contract. */
data class ModelRevision(
    val number: Long,
    val project: Project,
    val dependencyGraph: DependencyGraph = DependencyGraph.empty(),
    val derivedValues: Map<DependencyNodeKey, DerivedValue> = emptyMap()
)
