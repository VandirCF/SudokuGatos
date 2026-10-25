package com.vandircavalheiro.sudokugatos.billing

import com.vandircavalheiro.sudokugatos.economy.ComparisonCounter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BillingModule {
    @Binds
    @Singleton
    abstract fun bindBillingProvider(impl: RoutingBillingProvider): BillingProvider

    @Binds
    @Singleton
    abstract fun bindComparisonCounter(impl: EntitlementStore): ComparisonCounter

    @Binds
    @Singleton
    abstract fun bindAccessProvider(impl: RoutingAccessProvider): AccessBillingProvider
}
