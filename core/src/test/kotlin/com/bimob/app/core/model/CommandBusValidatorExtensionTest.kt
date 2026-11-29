package com.bimob.app.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandBusValidatorExtensionTest {
    private fun rename(name: String) = object : ModelMutation {
        override val label = "Rename project"
        override fun apply(before: Project): Project = before.copy(name = name)
    }

    @Test
    fun extensionErrorsRejectCandidateWithoutPublishingOrHistory() {
        val extension = object : ModelValidatorExtension {
            override val id = "com.example.architecture:project-name"
            override fun validate(project: Project): List<ValidationIssue> =
                if (project.name == "blocked") listOf(
                    ValidationIssue("extension.project_name.blocked", ValidationSeverity.ERROR, "Name is blocked.")
                ) else emptyList()
        }
        val bus = CommandBus(Project(name = "initial"), validationExtensions = listOf(extension))

        val result = bus.execute(rename("blocked")) as CommandResult.Rejected

        assertEquals(CommandFailureCode.VALIDATION_FAILED, result.code)
        assertEquals("extension.project_name.blocked", result.issues.single().code)
        assertEquals(0L, bus.snapshot().number)
        assertEquals("initial", bus.snapshot().project.name)
        assertEquals(0, bus.undoDepth())
    }

    @Test
    fun warningsAreReturnedOnCommitUndoAndRedoWithoutDuplicateValidation() {
        var invocations = 0
        val extension = object : ModelValidatorExtension {
            override val id = "com.example.architecture:review"
            override fun validate(project: Project): List<ValidationIssue> {
                invocations++
                return if (project.name == "review") listOf(
                    ValidationIssue("extension.project.review", ValidationSeverity.WARNING, "Review requested.")
                ) else emptyList()
            }
        }
        val bus = CommandBus(Project(name = "initial"), validationExtensions = listOf(extension))
        assertEquals(1, invocations)

        val commit = bus.execute(rename("review")) as CommandResult.Committed
        assertEquals(2, invocations)
        assertEquals("extension.project.review", commit.issues.single().code)

        val undo = bus.undo() as CommandResult.Committed
        assertEquals(3, invocations)
        assertTrue(undo.issues.isEmpty())
        assertEquals("initial", undo.revision.project.name)

        val redo = bus.redo() as CommandResult.Committed
        assertEquals(4, invocations)
        assertEquals("extension.project.review", redo.issues.single().code)
        assertEquals(3L, redo.revision.number)
        assertFalse(redo.issues.any { it.severity == ValidationSeverity.ERROR })
    }

    @Test
    fun extensionExceptionRejectsCandidateAndPreservesCurrentRevision() {
        val extension = object : ModelValidatorExtension {
            override val id = "com.example.architecture:throwing"
            override fun validate(project: Project): List<ValidationIssue> {
                if (project.name == "broken") throw IllegalStateException("provider unavailable")
                return emptyList()
            }
        }
        val bus = CommandBus(Project(name = "initial"), validationExtensions = listOf(extension))

        val result = bus.execute(rename("broken")) as CommandResult.Rejected

        assertEquals(CommandFailureCode.VALIDATOR_FAILED, result.code)
        assertEquals("extension.validator.execution_failed", result.issues.single().code)
        assertTrue(result.issues.single().message.contains("provider unavailable"))
        assertEquals(0L, bus.snapshot().number)
        assertEquals("initial", bus.snapshot().project.name)
        assertEquals(0, bus.undoDepth())
    }

    @Test
    fun validatorIdsMustBeUniqueAndStableFormat() {
        val first = object : ModelValidatorExtension {
            override val id = "com.example.architecture:review"
            override fun validate(project: Project) = emptyList<ValidationIssue>()
        }
        val duplicate = object : ModelValidatorExtension {
            override val id = "com.example.architecture:review"
            override fun validate(project: Project) = emptyList<ValidationIssue>()
        }
        assertTrue(runCatching { CommandBus(Project(name = "validator-id-test"), validationExtensions = listOf(first, duplicate)) }.isFailure)
        val malformed = object : ModelValidatorExtension {
            override val id = "Bad ID"
            override fun validate(project: Project) = emptyList<ValidationIssue>()
        }
        assertTrue(runCatching { CommandBus(Project(), validationExtensions = listOf(malformed)) }.isFailure)
    }
}
