package com.imovelpro.domain.usecase

import com.imovelpro.domain.repository.AuthenticationRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.mockito.Mock
import org.mockito.Mockito.*
import org.mockito.MockitoAnnotations

/**
 * Testes unitários para AuthenticationUseCase
 * Valida login, registro, logout e gerenciamento de sessão
 */
@ExperimentalCoroutinesApi
class AuthenticationUseCaseTest {

    @Mock
    private lateinit var authRepository: AuthenticationRepository

    private lateinit var authenticationUseCase: AuthenticationUseCase
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        MockitoAnnotations.openMocks(this)
        authenticationUseCase = AuthenticationUseCase(
            authRepository = authRepository,
            dispatcher = testDispatcher
        )
    }

    @Test
    fun `loginWithEmail should call repository and return success`() = testScope.runTest {
        // Arrange
        val email = "test@imovelpro.com"
        val password = "senha123"
        val expectedUser = createTestUser()
        
        `when`(authRepository.signInWithEmail(email, password))
            .thenReturn(Result.Success(expectedUser))

        // Act
        val result = authenticationUseCase.loginWithEmail(email, password)

        // Assert
        assert(result.isSuccess)
        assert(result.getOrNull() == expectedUser)
        verify(authRepository).signInWithEmail(email, password)
    }

    @Test
    fun `loginWithEmail should handle repository errors`() = testScope.runTest {
        // Arrange
        val email = "test@imovelpro.com"
        val password = "senha123"
        val errorMessage = "Credenciais inválidas"
        val expectedException = Exception(errorMessage)
        
        `when`(authRepository.signInWithEmail(email, password))
            .thenReturn(Result.Error(expectedException))

        // Act
        val result = authenticationUseCase.loginWithEmail(email, password)

        // Assert
        assert(result.isFailure)
        assert(result.exceptionOrNull() == expectedException)
        verify(authRepository).signInWithEmail(email, password)
    }

    @Test
    fun `registerWithEmail should call repository and return success`() = testScope.runTest {
        // Arrange
        val email = "novo@imovelpro.com"
        val password = "senha123"
        val name = "Novo Usuário"
        val phone = "+5511999999999"
        val creci = "123456-F"
        val expectedUser = createTestUser()

        `when`(authRepository.signUpWithEmail(email, password, name, phone, creci))
            .thenReturn(Result.Success(expectedUser))

        // Act
        val result = authenticationUseCase.registerWithEmail(
            email = email,
            password = password,
            name = name,
            phone = phone,
            creci = creci
        )

        // Assert
        assert(result.isSuccess)
        assert(result.getOrNull() == expectedUser)
        verify(authRepository).signUpWithEmail(email, password, name, phone, creci)
    }

    @Test
    fun `resetPassword should call repository`() = testScope.runTest {
        // Arrange
        val email = "test@imovelpro.com"
        `when`(authRepository.resetPassword(email))
            .thenReturn(Result.Success(Unit))

        // Act
        val result = authenticationUseCase.resetPassword(email)

        // Assert
        assert(result.isSuccess)
        verify(authRepository).resetPassword(email)
    }

    @Test
    fun `getCurrentUser should return current user from repository`() = testScope.runTest {
        // Arrange
        val expectedUser = createTestUser()
        `when`(authRepository.getCurrentUser())
            .thenReturn(expectedUser)

        // Act
        val result = authenticationUseCase.getCurrentUser()

        // Assert
        assert(result == expectedUser)
        verify(authRepository).getCurrentUser()
    }

    @Test
    fun `logout should call repository and clear cache`() = testScope.runTest {
        // Arrange
        `when`(authRepository.signOut())
            .thenReturn(Result.Success(Unit))

        // Act
        val result = authenticationUseCase.logout()

        // Assert
        assert(result.isSuccess)
        verify(authRepository).signOut()
    }

    @Test
    fun `isLoggedIn should return correct authentication state`() = testScope.runTest {
        // Arrange
        `when`(authRepository.isLoggedIn())
            .thenReturn(true)

        // Act
        val isLoggedIn = authenticationUseCase.isLoggedIn()

        // Assert
        assert(isLoggedIn)
        verify(authRepository).isLoggedIn()
    }

    @Test
    fun `updateProfile should call repository`() = testScope.runTest {
        // Arrange
        val name = "Nome Atualizado"
        val phone = "+5511988888888"
        val creci = "654321-F"
        val updatedUser = createTestUser()

        `when`(authRepository.updateProfile(name, phone, creci))
            .thenReturn(Result.Success(updatedUser))

        // Act
        val result = authenticationUseCase.updateProfile(name, phone, creci)

        // Assert
        assert(result.isSuccess)
        assert(result.getOrNull() == updatedUser)
        verify(authRepository).updateProfile(name, phone, creci)
    }

    private fun createTestUser() = User(
        id = "test_user_123",
        email = "test@imovelpro.com",
        name = "Usuário Teste",
        phone = "+5511999999999",
        creci = "123456-F",
        createdAt = System.currentTimeMillis(),
        lastLogin = System.currentTimeMillis()
    )
}