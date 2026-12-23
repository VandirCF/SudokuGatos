package com.vandircavalheiro.sudokugatos.ads

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AdsModule {
    @Binds
    @Singleton
    abstract fun bindAdProvider(impl: AdMobProvider): AdProvider

    @Binds
    @Singleton
    abstract fun bindAdAudience(impl: AgeGateStore): AdAudience
}
