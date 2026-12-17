package com.ellellsee.ladybug.di

import android.content.Context
import androidx.room.Room
import com.ellellsee.ladybug.data.local.LadybugDatabase
import com.ellellsee.ladybug.data.local.dao.CyclePhaseEventDao
import com.ellellsee.ladybug.data.local.dao.DailyLogDao
import com.ellellsee.ladybug.data.local.dao.MealEntryDao
import com.ellellsee.ladybug.data.repository.LocalNutritionRepository
import com.ellellsee.ladybug.data.repository.NutritionRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideLadybugDatabase(@ApplicationContext context: Context): LadybugDatabase =
        Room.databaseBuilder(
            context,
            LadybugDatabase::class.java,
            "ladybug.db"
        )
            .addMigrations(
                LadybugDatabase.MIGRATION_1_2,
                LadybugDatabase.MIGRATION_2_3,
                LadybugDatabase.MIGRATION_3_4,
                LadybugDatabase.MIGRATION_4_5
            )
            .build()

    @Provides
    fun provideDailyLogDao(database: LadybugDatabase): DailyLogDao = database.dailyLogDao()

    @Provides
    fun provideMealEntryDao(database: LadybugDatabase): MealEntryDao = database.mealEntryDao()

    @Provides
    fun provideCyclePhaseEventDao(database: LadybugDatabase): CyclePhaseEventDao =
        database.cyclePhaseEventDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindNutritionRepository(
        impl: LocalNutritionRepository
    ): NutritionRepository
}
