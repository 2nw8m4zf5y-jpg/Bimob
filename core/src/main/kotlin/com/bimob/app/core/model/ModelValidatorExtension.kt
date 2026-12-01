package com.bimob.app.core.model

/**
 * Pure project-validation hook injected into the kernel.
 *
 * Implementations must be deterministic and side-effect-free. The CommandBus snapshots
 * validator IDs and invokes them in stable ID order before publishing a revision.
 */
interface ModelValidatorExtension {
    val id: String
    fun validate(project: Project): List<ValidationIssue>
}
