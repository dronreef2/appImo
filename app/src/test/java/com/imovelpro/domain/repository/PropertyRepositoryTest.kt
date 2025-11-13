package com.imovelpro.domain.repository

import com.imovelpro.data.model.PropertyEntity
import kotlinx.coroutines.flow.Flow

/**
 * Testes unitários para PropertyRepositoryImpl
 * Valida operações CRUD de propriedades e funcionalidades de busca
 */
class PropertyRepositoryTest {

    // Mock do DAO e dados mockados
    private val mockDao: PropertyDao = mock()
    private val mockFirebase: FirebasePropertyService = mock()
    private val propertyRepository = PropertyRepositoryImpl(
        propertyDao = mockDao,
        firebasePropertyService = mockFirebase,
        dispatcher = testDispatcher
    )

    @Test
    fun `getAllProperties should return flow of properties`() = testScope.runTest {
        // Arrange
        val mockProperties = listOf(
            createTestProperty(id = "1"),
            createTestProperty(id = "2")
        )
        val expectedFlow = flowOf(mockProperties)
        
        `when`(mockDao.getAllProperties())
            .thenReturn(expectedFlow)

        // Act
        val result = propertyRepository.getAllProperties()

        // Assert
        result.collect { properties ->
            assert(properties.size == 2)
            assert(properties[0].id == "1")
            assert(properties[1].id == "2")
        }
        verify(mockDao).getAllProperties()
    }

    @Test
    fun `getPropertyById should return specific property`() = testScope.runTest {
        // Arrange
        val propertyId = "test_property_123"
        val expectedProperty = createTestProperty(id = propertyId)
        
        `when`(mockDao.getPropertyById(propertyId))
            .thenReturn(expectedProperty)

        // Act
        val result = propertyRepository.getPropertyById(propertyId)

        // Assert
        assert(result?.id == propertyId)
        verify(mockDao).getPropertyById(propertyId)
    }

    @Test
    fun `insertProperty should save to database and sync with Firebase`() = testScope.runTest {
        // Arrange
        val property = createTestProperty()
        val expectedId = "new_property_123"
        
        `when`(mockDao.insertProperty(any(PropertyEntity::class.java)))
            .thenReturn(expectedId)
        `when`(mockFirebase.syncProperty(any()))
            .thenReturn(Result.Success(expectedId))

        // Act
        val result = propertyRepository.insertProperty(property)

        // Assert
        assert(result.isSuccess)
        assert(result.getOrNull() == expectedId)
        verify(mockDao).insertProperty(any(PropertyEntity::class.java))
        verify(mockFirebase).syncProperty(any())
    }

    @Test
    fun `updateProperty should modify existing property`() = testScope.runTest {
        // Arrange
        val property = createTestProperty()
        
        `when`(mockDao.updateProperty(any(PropertyEntity::class.java)))
            .thenReturn(1) // rows affected
        `when`(mockFirebase.syncProperty(any()))
            .thenReturn(Result.Success(property.id))

        // Act
        val result = propertyRepository.updateProperty(property)

        // Assert
        assert(result.isSuccess)
        verify(mockDao).updateProperty(any(PropertyEntity::class.java))
        verify(mockFirebase).syncProperty(any())
    }

    @Test
    fun `deleteProperty should remove from database and Firebase`() = testScope.runTest {
        // Arrange
        val property = createTestProperty()
        
        `when`(mockDao.deleteProperty(property.id))
            .thenReturn(1) // rows affected
        `when`(mockFirebase.deleteProperty(property.id))
            .thenReturn(Result.Success(Unit))

        // Act
        val result = propertyRepository.deleteProperty(property)

        // Assert
        assert(result.isSuccess)
        verify(mockDao).deleteProperty(property.id)
        verify(mockFirebase).deleteProperty(property.id)
    }

    @Test
    fun `searchProperties should filter by criteria`() = testScope.runTest {
        // Arrange
        val criteria = PropertySearchCriteria(
            propertyType = PropertyType.APARTMENT,
            minPrice = 200000.0,
            maxPrice = 500000.0,
            location = "São Paulo"
        )
        val mockResults = listOf(createTestProperty(), createTestProperty())
        
        `when`(mockDao.searchProperties(any()))
            .thenReturn(flowOf(mockResults))

        // Act
        val result = propertyRepository.searchProperties(criteria)

        // Assert
        result.collect { properties ->
            assert(properties.size == 2)
        }
        verify(mockDao).searchProperties(any())
    }

    @Test
    fun `getFavorites should return user's favorite properties`() = testScope.runTest {
        // Arrange
        val userId = "test_user_123"
        val mockFavorites = listOf(createTestProperty(), createTestProperty())
        
        `when`(mockDao.getFavorites(userId))
            .thenReturn(flowOf(mockFavorites))

        // Act
        val result = propertyRepository.getFavorites(userId)

        // Assert
        result.collect { favorites ->
            assert(favorites.size == 2)
        }
        verify(mockDao).getFavorites(userId)
    }

    @Test
    fun `toggleFavorite should add or remove from favorites`() = testScope.runTest {
        // Arrange
        val propertyId = "test_property_123"
        val userId = "test_user_123"
        val isFavorite = true
        
        `when`(mockDao.toggleFavorite(propertyId, userId, isFavorite))
            .thenReturn(1) // rows affected

        // Act
        val result = propertyRepository.toggleFavorite(propertyId, userId, isFavorite)

        // Assert
        assert(result.isSuccess)
        verify(mockDao).toggleFavorite(propertyId, userId, isFavorite)
    }

    @Test
    fun `getPropertyStatistics should return aggregated data`() = testScope.runTest {
        // Arrange
        val mockStats = PropertyStatistics(
            totalProperties = 150,
            availableProperties = 120,
            soldProperties = 30,
            averagePrice = 350000.0,
            priceRange = 150000.0..800000.0,
            propertyTypeDistribution = mapOf(
                PropertyType.APARTMENT to 80,
                PropertyType.HOUSE to 45,
                PropertyType.COMMERCIAL to 25
            )
        )
        
        `when`(mockDao.getPropertyStatistics())
            .thenReturn(mockStats)

        // Act
        val result = propertyRepository.getPropertyStatistics()

        // Assert
        assert(result.totalProperties == 150)
        assert(result.availableProperties == 120)
        assert(result.soldProperties == 30)
        assert(result.averagePrice == 350000.0)
        verify(mockDao).getPropertyStatistics()
    }

    private fun createTestProperty(id: String = "test_property_123") = Property(
        id = id,
        title = "Apartamento Teste",
        description = "Descrição do imóvel teste",
        propertyType = PropertyType.APARTMENT,
        price = 350000.0,
        area = 85.0,
        bedrooms = 2,
        bathrooms = 2,
        parkingSpaces = 1,
        address = Address(
            street = "Rua Teste, 123",
            neighborhood = "Centro",
            city = "São Paulo",
            state = "SP",
            zipCode = "01000-000",
            latitude = -23.5505,
            longitude = -46.6333
        ),
        images = listOf("image1.jpg", "image2.jpg"),
        features = listOf("Piscina", "Academia", "Playground"),
        ownerId = "test_user_123",
        isAvailable = true,
        createdAt = System.currentTimeMillis(),
        updatedAt = System.currentTimeMillis(),
        photos = listOf(),
        documents = listOf(),
        visits = listOf()
    )
}