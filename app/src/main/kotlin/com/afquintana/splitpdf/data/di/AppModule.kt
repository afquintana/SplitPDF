package com.afquintana.splitpdf.data.di

import com.afquintana.splitpdf.core.analytics.AppAnalytics
import com.afquintana.splitpdf.core.analytics.FirebaseAppAnalytics
import com.afquintana.splitpdf.data.pdf.AndroidPdfRepository
import com.afquintana.splitpdf.domain.repository.PdfRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BindModule {
    @Binds
    @Singleton
    abstract fun bindPdfRepository(repository: AndroidPdfRepository): PdfRepository

    @Binds
    @Singleton
    abstract fun bindAnalytics(analytics: FirebaseAppAnalytics): AppAnalytics
}
