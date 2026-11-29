package com.bimob.app.core.extensions

import com.bimob.app.core.model.CommandBus
import com.bimob.app.core.model.CommandFailureCode
import com.bimob.app.core.model.ModelMutation
import com.bimob.app.core.model.Project
import com.bimob.app.core.model.ValidationIssue
import com.bimob.app.core.model.ValidationSeverity
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtensionValidatorAdapterTest {
    private val api = KernelApiVersion(1, 2, 0)
    private val range = KernelApiVersionRange(KernelApiVersion(1, 0, 0), KernelApiVersion(2, 0, 0))
    private val contract = KernelApiVersion(1, 0, 0)

    @Test
    fun adapterUsesAdmissionSnapshotAndFeedsCommandBusValidation() {
        val manifest = ExtensionManifest(
            "com.example.architecture",
            KernelApiVersion(1, 0, 0),
            range,
            contributions = listOf(ExtensionContributionDescriptor(ExtensionPoint.VALIDATOR, "project-name", contract))
        )
        val manifests = (ExtensionRegistry.empty(api).register(manifest) as ExtensionRegistryResult.Accepted).registry
        val provider = MutableValidator(
            ProviderIdentity("com.example.architecture", "project-name", ExtensionPoint.VALIDATOR, contract)
        )
        val registry = ExtensionProviderRegistry.empty<ValidatorProvider>(ExtensionPoint.VALIDATOR, manifests)
        val admitted = (registry.register(provider) as ProviderRegistryResult.Accepted).registry
        val validators = admitted.asModelValidatorExtensions()
        provider.identity = ProviderIdentity("com.example.other", "renamed", ExtensionPoint.VALIDATOR, contract)

        assertEquals("com.example.architecture:project-name", validators.single().id)
        val bus = CommandBus(Project(name = "initial"), validationExtensions = validators)
        val mutation = object : ModelMutation {
            override val label = "Rename"
            override fun apply(before: Project) = before.copy(name = "blocked")
        }
        val result = bus.execute(mutation) as CommandResult.Rejected

        assertEquals(CommandFailureCode.VALIDATION_FAILED, result.code)
        assertEquals("provider.project_name.blocked", result.issues.single().code)
        assertEquals(0L, bus.snapshot().number)
    }

    private class MutableValidator(override var identity: ProviderIdentity) : ValidatorProvider {
        override fun validate(project: Project): List<ValidationIssue> =
            if (project.name == "blocked") listOf(
                ValidationIssue("provider.project_name.blocked", ValidationSeverity.ERROR, "Blocked by extension.")
            ) else emptyList()
    }
}
