package com.bimob.app.core.extensions

import com.bimob.app.core.model.ModelValidatorExtension
import com.bimob.app.core.model.Project
import com.bimob.app.core.model.ValidationIssue
import java.util.Collections

/**
 * Adapts admitted validator providers to the kernel validation hook.
 * IDs come from immutable registry bindings, not live provider identity getters.
 */
fun ExtensionProviderRegistry<ValidatorProvider>.asModelValidatorExtensions(): List<ModelValidatorExtension> =
    Collections.unmodifiableList(bindings.map { binding ->
        val capturedId = "${binding.identity.extensionId}:${binding.identity.contributionId}"
        object : ModelValidatorExtension {
            override val id: String = capturedId
            override fun validate(project: Project): List<ValidationIssue> =
                binding.provider.validate(project)
        }
    })
