package com.nunziotech.koradest.ai

import com.nunziotech.koradest.core.ai.api.AiContextProvider
import com.nunziotech.koradest.module.schoollaws.SchoolLawsAiContextProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class SchoolLawsAiBindingModule {

    @Binds
    @IntoSet
    abstract fun bindSchoolLawsProvider(impl: SchoolLawsAiContextProvider): AiContextProvider
}
