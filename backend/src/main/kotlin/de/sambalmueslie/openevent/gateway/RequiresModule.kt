package de.sambalmueslie.openevent.gateway

@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class RequiresModule(vararg val value: String)
