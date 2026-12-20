package com.bimob.app.core.dependency

import com.bimob.app.core.model.ModelId
import com.bimob.app.core.model.Project
import org.junit.Assert.*
import org.junit.Test

class RecomputeEngineTest {
    private fun key(id: String) = EntityProperty(ModelId(id), PropertyAspect.PARAMETERS)
    private fun project() = Project(name = "test")

    @Test fun dirtyNodeWithoutEvaluatorIsInvalidatedWithoutBlockingGraphOnlyCommit() {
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

        assertTrue(result is EvaluationResult.Success)
        assertFalse((result as EvaluationResult.Success).values.containsKey(node))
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

    @Test fun missingEvaluatorInvalidatesIntermediateAndRequiredDownstreamInputFails() {
        val source = key("source")
        val intermediate = key("intermediate")
        val consumer = key("consumer")
        val plan = RecomputePlan(
            dirtyNodes = listOf(source, intermediate, consumer),
            order = listOf(source, intermediate, consumer),
            inputSources = mapOf(
                source to emptyList(),
                intermediate to listOf(source),
                consumer to listOf(intermediate)
            )
        )
        val evaluators = mapOf<DependencyNodeKey, DependencyEvaluator>(
            source to DependencyEvaluator { _, _ -> DerivedValue.TextValue("fresh") },
            consumer to DependencyEvaluator { _, values ->
                DerivedValue.TextValue(values.getValue(intermediate).toString())
            }
        )

        val result = RecomputeEngine.execute(
            plan = plan,
            project = project(),
            initialValues = mapOf(intermediate to DerivedValue.TextValue("stale")),
            evaluators = evaluators
        )

        assertTrue(result is EvaluationResult.Failure)
        val failure = (result as EvaluationResult.Failure).failure
        assertEquals(consumer, failure.node)
        assertTrue(failure.message.contains(intermediate.stableKey()))
        assertEquals(listOf(source), (result as EvaluationResult.Failure).completedOrder)
    }
}
