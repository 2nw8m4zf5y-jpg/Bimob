package com.bimob.app.core.dependency

import com.bimob.app.core.model.Project

/** Small portable value vocabulary for derived state; avoids arbitrary JVM object graphs. */
sealed interface DerivedValue {
    data class NumberValue(val value: Double) : DerivedValue {
        init { require(value.isFinite()) }
    }
    data class BooleanValue(val value: Boolean) : DerivedValue
    data class TextValue(val value: String) : DerivedValue
    data class IdValue(val value: String) : DerivedValue
    data class NumberList(val values: List<Double>) : DerivedValue {
        init { require(values.all(Double::isFinite)) }
    }
}

data class EvaluationFailure(val node: DependencyNodeKey, val message: String)

sealed interface EvaluationResult {
    data class Success(val values: Map<DependencyNodeKey, DerivedValue>, val order: List<DependencyNodeKey>) : EvaluationResult
    data class Failure(val failure: EvaluationFailure, val completedOrder: List<DependencyNodeKey>) : EvaluationResult
    data class Cancelled(val completedOrder: List<DependencyNodeKey>) : EvaluationResult
}

fun interface RecomputeCancellation {
    fun isCancelled(): Boolean
    companion object { val NEVER = RecomputeCancellation { false } }
}

fun interface DependencyEvaluator {
    /** Receives only direct dependency inputs; map is immutable and valid for this call. */
    fun evaluate(project: Project, currentValues: Map<DependencyNodeKey, DerivedValue>): DerivedValue
}

data class RecomputePlan(val dirtyNodes: List<DependencyNodeKey>, val order: List<DependencyNodeKey>, val inputSources: Map<DependencyNodeKey, List<DependencyNodeKey>> = emptyMap())

enum class EngineBudget { DIRTY_NODES, EVALUATIONS, FAN_OUT, GRAPH_NODES, GRAPH_EDGES, DEPENDENCY_DEPTH }
data class EngineLimits(
    val maxDirtyNodesPerTransaction: Int = 100_000,
    val maxEvaluationsPerTransaction: Int = 1_000_000,
    val maxFanOutPerNode: Int = 10_000,
    val maxGraphNodes: Int = 250_000,
    val maxGraphEdges: Int = 1_000_000,
    val maxDependencyDepth: Int = 4096
) {
    init { require(maxDirtyNodesPerTransaction > 0 && maxEvaluationsPerTransaction >= 0 && maxFanOutPerNode >= 0 && maxGraphNodes > 0 && maxGraphEdges >= 0 && maxDependencyDepth > 0) { "Engine limits must be non-negative; dirty nodes, graph nodes, and depth must be positive." } }
}
class EngineBudgetExceeded(val budget: EngineBudget, val node: DependencyNodeKey?, val actual: Int, val maximum: Int) :
    RuntimeException("Engine budget $budget exceeded at ${node?.stableKey() ?: "graph"}: $actual > $maximum.")

/** Deterministic dirty-closure planning and topological execution. Each reachable node appears once. */
object RecomputeEngine {
    fun plan(graph: DependencyGraph, seeds: Set<DependencyNodeKey>, limits: EngineLimits = EngineLimits()): RecomputePlan {
        if (graph.nodeCount > limits.maxGraphNodes) throw EngineBudgetExceeded(EngineBudget.GRAPH_NODES, null, graph.nodeCount, limits.maxGraphNodes)
        if (graph.edgeCount > limits.maxGraphEdges) throw EngineBudgetExceeded(EngineBudget.GRAPH_EDGES, null, graph.edgeCount, limits.maxGraphEdges)
        val depth = graph.longestDependencyDepth()
        if (depth > limits.maxDependencyDepth) throw EngineBudgetExceeded(EngineBudget.DEPENDENCY_DEPTH, null, depth, limits.maxDependencyDepth)
        if (seeds.isEmpty()) return RecomputePlan(emptyList(), emptyList())
        val dirty = linkedSetOf<DependencyNodeKey>()
        val queue = ArrayDeque<DependencyNodeKey>()
        seeds.sortedBy { it.stableKey() }.forEach { if (dirty.add(it)) { if (dirty.size > limits.maxDirtyNodesPerTransaction) throw EngineBudgetExceeded(EngineBudget.DIRTY_NODES, it, dirty.size, limits.maxDirtyNodesPerTransaction); queue.addLast(it) } }
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            val fanOut = graph.outgoingEdges(node).map { it.dependent }.distinct().size
            if (fanOut > limits.maxFanOutPerNode) throw EngineBudgetExceeded(EngineBudget.FAN_OUT, node, fanOut, limits.maxFanOutPerNode)
            graph.outgoingEdges(node).map { it.dependent }.distinct()
                .forEach { dependent ->
                    if (dirty.add(dependent)) { if (dirty.size > limits.maxDirtyNodesPerTransaction) throw EngineBudgetExceeded(EngineBudget.DIRTY_NODES, dependent, dirty.size, limits.maxDirtyNodesPerTransaction); queue.addLast(dependent) }
                }
        }

        val indegree = dirty.associateWith { node ->
            graph.incomingEdges(node).map { it.source }.distinct().count { it in dirty }
        }.toMutableMap()
        val ready = ArrayDeque<DependencyNodeKey>()
        indegree.filterValues { it == 0 }.keys.forEach(ready::addLast)
        val order = mutableListOf<DependencyNodeKey>()
        while (ready.isNotEmpty()) {
            val node = ready.removeFirst()
            order += node
            graph.outgoingEdges(node).map { it.dependent }.distinct().filter { it in dirty }
                .forEach { child ->
                    val next = indegree.getValue(child) - 1
                    indegree[child] = next
                    if (next == 0) ready.addLast(child)
                }
        }
        check(order.size == dirty.size) { "Dirty subgraph contains a cycle; graph admission invariant was violated." }
        val inputSources = dirty.associateWith { node -> graph.incomingEdges(node).map { it.source }.distinct() }
        return RecomputePlan(dirty.toList(), order, inputSources)
    }

    fun execute(
        plan: RecomputePlan,
        project: Project,
        initialValues: Map<DependencyNodeKey, DerivedValue>,
        evaluators: Map<DependencyNodeKey, DependencyEvaluator>,
        cancellation: RecomputeCancellation = RecomputeCancellation.NEVER,
        limits: EngineLimits = EngineLimits()
    ): EvaluationResult {
        val staged = initialValues.toMutableMap().apply { plan.dirtyNodes.forEach(::remove) }
        val completed = mutableListOf<DependencyNodeKey>()
        var evaluations = 0
        for (node in plan.order) {
            if (cancellation.isCancelled()) return EvaluationResult.Cancelled(completed.toList())
            // A dirty graph node without an evaluator is invalidated but not materialized.
            // If a downstream evaluator requires its value, strict input resolution below fails.
            val evaluator = evaluators[node] ?: continue
            evaluations++
            if (evaluations > limits.maxEvaluationsPerTransaction) throw EngineBudgetExceeded(EngineBudget.EVALUATIONS, node, evaluations, limits.maxEvaluationsPerTransaction)
            try {
                val inputs = linkedMapOf<DependencyNodeKey, DerivedValue>()
                for (source in plan.inputSources[node].orEmpty()) {
                    val value = staged[source] ?: return EvaluationResult.Failure(
                        EvaluationFailure(node, "Missing dependency input ${source.stableKey()} required by ${node.stableKey()}."),
                        completed.toList()
                    )
                    inputs[source] = value
                }
                staged[node] = evaluator.evaluate(project, java.util.Collections.unmodifiableMap(inputs))
                completed += node
                if (cancellation.isCancelled()) return EvaluationResult.Cancelled(completed.toList())
            } catch (e: Exception) {
                return EvaluationResult.Failure(
                    EvaluationFailure(node, e.message ?: e::class.java.simpleName),
                    completed.toList()
                )
            }
        }
        return EvaluationResult.Success(staged.toMap(), plan.order)
    }
}
