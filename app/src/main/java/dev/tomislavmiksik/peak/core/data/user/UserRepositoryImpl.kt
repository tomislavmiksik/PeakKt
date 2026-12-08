package dev.tomislavmiksik.peak.core.data.user

import dev.tomislavmiksik.peak.core.data.local.dao.UserDao
import dev.tomislavmiksik.peak.core.data.local.entity.User
import dev.tomislavmiksik.peak.core.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
) : UserRepository {
    override val user: Flow<User> = userDao.getUser().map { it ?: User() }
}
