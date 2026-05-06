package com.team45.mysustainablecity.utils

import com.team45.mysustainablecity.reps.PostRep

/**
 * Manual dependency injection container for the application.
 *
 * Creates and holds singleton repository instances that are shared
 * across ViewModels. Instantiated once in [com.team45.mysustainablecity.MainActivity].
 */
class AppContainer {
    val postRepository = PostRep()
}