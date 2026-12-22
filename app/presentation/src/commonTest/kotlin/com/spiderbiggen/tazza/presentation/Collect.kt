package com.spiderbiggen.tazza.presentation

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher

/** Collects [flow] the way a shown screen does. Cancel the job to leave the screen. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.show(flow: Flow<*>): Job =
    backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { flow.collect {} }
