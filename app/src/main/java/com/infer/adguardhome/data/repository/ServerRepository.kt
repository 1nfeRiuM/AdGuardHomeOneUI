package com.infer.adguardhome.data.repository

import com.infer.adguardhome.core.network.AdGuardClientFactory
import com.infer.adguardhome.core.security.CredentialCipher
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.local.ServerDao
import com.infer.adguardhome.data.local.ServerEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ServerRepository @Inject constructor(
    private val dao: ServerDao,
    private val cipher: CredentialCipher,
    private val clientFactory: AdGuardClientFactory,
) {
    val servers: Flow<List<ServerConfig>> = dao.observeAll().map { list ->
        list.map { it.toConfig() }
    }.distinctUntilChanged()

    val activeServer: Flow<ServerConfig?> = dao.observeActive()
        .map { it?.toConfig() }
        .distinctUntilChanged { old, new ->
            old?.id == new?.id &&
                old?.buildBaseUrl() == new?.buildBaseUrl() &&
                old?.username == new?.username &&
                old?.password == new?.password &&
                old?.trustSelfSigned == new?.trustSelfSigned &&
                old?.isDemo == new?.isDemo &&
                old?.name == new?.name
        }

    suspend fun getActiveServer(): ServerConfig? = dao.getActive()?.toConfig()

    suspend fun ensureDefaultDemoIfEmpty() {
        if (dao.getAll().isEmpty()) {
            dao.insert(
                ServerEntity(
                    name = "Demo AdGuard Home",
                    protocol = "http",
                    host = "demo.local",
                    port = 3000,
                    isDemo = true,
                    isActive = true,
                    lastKnownVersion = "v0.107.56",
                )
            )
        }
    }

    suspend fun saveServer(config: ServerConfig, makeActive: Boolean = true): Long {
        if (makeActive) {
            dao.clearActive()
        }
        val entity = ServerEntity(
            id = config.id,
            name = config.name.ifBlank { config.host },
            protocol = config.protocol,
            host = config.host.trim(),
            port = config.port,
            basePath = config.basePath.trim(),
            username = config.username.trim(),
            encryptedPassword = cipher.encrypt(config.password),
            trustSelfSigned = config.trustSelfSigned,
            isDemo = config.isDemo,
            isActive = makeActive || config.isActive,
            lastKnownVersion = config.lastKnownVersion,
        )
        return dao.insert(entity)
    }

    suspend fun setActiveServer(id: Long) {
        dao.clearActive()
        dao.markActive(id)
    }

    suspend fun deleteServer(config: ServerConfig) {
        val existing = dao.getById(config.id) ?: return
        dao.delete(existing)
        if (existing.isActive) {
            dao.getAll().firstOrNull()?.let { next ->
                dao.markActive(next.id)
            }
        }
    }

    suspend fun updateVersion(serverId: Long, version: String) {
        if (version.isNotBlank()) {
            dao.updateVersion(serverId, version)
        }
    }

    suspend fun testConnection(config: ServerConfig): Result<String> {
        if (config.isDemo) return Result.success("v0.107.56 (Demo)")
        return runCatching {
            val api = clientFactory.buildService(config)
            val status = api.getStatus()
            status.version.ifBlank { "OK" }
        }
    }

    private fun ServerEntity.toConfig(): ServerConfig = ServerConfig(
        id = id,
        name = name,
        protocol = protocol,
        host = host,
        port = port,
        basePath = basePath,
        username = username,
        password = cipher.decrypt(encryptedPassword),
        trustSelfSigned = trustSelfSigned,
        isDemo = isDemo,
        isActive = isActive,
        lastKnownVersion = lastKnownVersion,
    )
}
