package com.bimob.app.core.dependency

import com.bimob.app.core.model.ModelId
import com.bimob.app.core.model.Project
import org.junit.Assert.*
import org.junit.Test

class RecomputeEngineTest {
    private fun key(id: String) = EntityProperty(ModelId(id), PropertyAspect.PARAMETERS)
    private fun project() = Project(name = "test")

    @Test fun missingEvaluatorFailsInsteadOfSilentlyDroppingDirtyValue() {
        val node = key("dirty")
        val plan = RecomputePlan(
            dirtyNodes = listOf(node),
            order = listOf(node),
            inputSources = mapOf(node to emptyList())
        )

        val result = RecomputeEngine.execute(
            plan = plan,
            project = project(),
            initialValues = mapOf(node to DerivedValue.TextValue("stale")),
            evaluators = emptyMap()
        )

        assertTrue(result is EvaluationResult.Failure)
        val failure = (result as EvaluationResult.Failure).failure
        assertEquals(node, failure.node)
        assertTrue(failure.message.contains("Missing evaluator"))
    }

    @Test fun missingDependencyInputFailsBeforeCallingEvaluator() {
        val source = key("source")
        val dependent = key("dependent")
        val plan = RecomputePlan(
            dirtyNodes = listOf(dependent),
            order = listOf(dependent),
            inputSources = mapOf(dependent to listOf(source))
        )
        var evaluatorCalled = false
        val evaluators = mapOf<DependencyNodeKey, DependencyEvaluator>(
            dependent to DependencyEvaluator { _, _ ->
                evaluatorCalled = true
                DerivedValue.TextValue("invalid")
            }
        )

        val result = RecomputeEngine.execute(
            plan = plan,
            project = project(),
            initialValues = emptyMap(),
            evaluators = evaluators
        )

        assertTrue(result is EvaluationResult.Failure)
        val failure = (result as EvaluationResult.Failure).failure
        assertEquals(dependent, failure.node)
        assertTrue(failure.message.contains("Missing dependency input"))
        assertTrue(failure.message.contains(source.stableKey()))
        assertFalse(evaluatorCalled)
    }

    @Test fun missingEvaluatorAfterEarlierEvaluationReturnsFailureNotSuccess() {
        val first = key("first")
        val second = key("second")
        val plan = RecomputePlan(
            dirtyNodes = listOf(first, second),
            order = listOf(first, second),
            inputSources = mapOf(first to emptyList(), second to listOf(first))
        )
        val evaluators = mapOf<DependencyNodeKey, DependencyEvaluator>(
            first to DependencyEvaluator { _, _ -> DerivedValue.TextValue("computed") }
        )

        val result = RecomputeEngine.execute(
            plan = plan,
            project = project(),
            initialValues = emptyMap(),
            evaluators = evaluators
        )

        assertTrue(result is EvaluationResult.Failure)
        val failure = (result as EvaluationResult.Failure).failure
        assertEquals(second, failure.node)
        assertTrue(failure.message.contains("Missing evaluator"))
        assertEquals(listOf(first), (result as EvaluationResult.Failure).completedOrder)
    }
}
