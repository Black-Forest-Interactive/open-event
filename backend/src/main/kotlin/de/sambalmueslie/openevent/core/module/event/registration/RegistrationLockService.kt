package de.sambalmueslie.openevent.core.module.event.registration

import jakarta.inject.Singleton
import java.util.concurrent.locks.Lock
import java.util.concurrent.locks.ReentrantLock

@Singleton
class RegistrationLockService {

    companion object {
        private const val AMOUNT = 64
    }

    private val locks = List(AMOUNT) { ReentrantLock() }

    fun get(registrationId: Long): Lock = locks[Math.floorMod(registrationId, AMOUNT)]
}
