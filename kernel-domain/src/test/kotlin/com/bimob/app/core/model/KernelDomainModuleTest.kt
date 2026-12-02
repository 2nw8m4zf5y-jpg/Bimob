package com.bimob.app.core.model

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KernelDomainModuleTest {
    @Test
    fun generatedModelIdsUseCanonicalUuidFormat() {
        val ids = List(64) { ModelId.newId() }

        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { id ->
            assertEquals(id.value.lowercase(), UUID.fromString(id.value).toString())
        }
    }

    @Test
    fun validationIsDeterministicAndDoesNotMutateTheProject() {
        val invalidWall = WallElement(
            id = ModelId("wall-zero"),
            axis = WallAxis(Point2(0.0, 0.0), Point2(0.0, 0.0)),
            heightMeters = 2.7,
            thicknessMeters = 0.2
        )
        val project = Project(name = "Kernel domain contract", elements = listOf(invalidWall))
        val before = project

        val first = ModelValidator.validate(project)
        val second = ModelValidator.validate(project)

        assertEquals(first, second)
        assertEquals(before, project)
        assertTrue(first.any {
            it.code == "wall.axis.zero_length" && it.severity == ValidationSeverity.ERROR
        })
    }
}
