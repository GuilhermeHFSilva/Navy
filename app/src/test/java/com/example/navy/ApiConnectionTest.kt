package com.example.navy

import com.example.navy.data.local.InMemoryServerSettingsStore
import com.example.navy.data.model.RegisteredVessel
import com.example.navy.data.remote.ApiConnectionState
import com.example.navy.data.remote.HttpConnectionTester
import com.example.navy.data.remote.normalizeBaseUrl
import com.example.navy.ui.MainViewModel
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.net.ServerSocket
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiConnectionTest {

    @Test
    fun normalizeBaseUrl_trimsAndRejectsInvalidAddresses() {
        assertEquals("http://10.0.2.2:8080", normalizeBaseUrl("  http://10.0.2.2:8080/ ").getOrNull())
        listOf("10.0.2.2:8080", "ftp://x", "", "abc", "http://", "http://host:99999").forEach {
            assertTrue("Deveria rejeitar '$it'", normalizeBaseUrl(it).isFailure)
        }
    }

    @Test
    fun tester_reportsOnline_forAnyHttpResponse() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            exchange.sendResponseHeaders(404, -1)
            exchange.close()
        }
        server.start()
        try {
            val state = runBlocking { HttpConnectionTester().test("http://127.0.0.1:${server.address.port}") }
            assertEquals(404, (state as ApiConnectionState.Online).httpCode)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun tester_reportsOffline_whenPortIsClosed() {
        val closedPort = ServerSocket(0).use { it.localPort }
        val state = runBlocking { HttpConnectionTester().test("http://127.0.0.1:$closedPort") }
        assertEquals(ApiConnectionState.Offline("Conexão recusada"), state)
    }

    @Test
    fun viewModel_persistsValidUrl_andKeepsPreviousOnInvalid() {
        val store = InMemoryServerSettingsStore()
        val vm = MainViewModel(store)

        assertTrue(vm.saveServerUrl("http://192.168.0.10:9000/").isSuccess)
        assertEquals("http://192.168.0.10:9000", store.loadBaseUrl())

        assertTrue(vm.saveServerUrl("abc").isFailure)
        assertEquals("http://192.168.0.10:9000", vm.serverBaseUrl)
        assertEquals("http://192.168.0.10:9000", MainViewModel(store).serverBaseUrl)
    }

    @Test
    fun rn007_imoRequiresSevenDigits() {
        val vessel = RegisteredVessel("IMO-123", "MV Teste", "Panamax", 12.0, 1000, "A", "B")
        assertTrue(MainViewModel().addOrUpdateVessel(vessel).isFailure)
    }
}
