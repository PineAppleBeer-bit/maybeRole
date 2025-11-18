# MaybeRole Project Documentation

## Project Overview
MaybeRole is a microservice API metadata management service built on Spring Boot, offering core functionalities such as service discovery, API metadata retrieval, cache management, and providing a unified API information structure. This project is designed for centralized management and querying of APIs within a microservices architecture.

## Core Features
- **Service Discovery**: Supports retrieving service lists and instance information from a service registry.
- **API Metadata Retrieval**: Dynamically fetches API information from services via OpenAPI/Swagger integration.
- **Cache Management**: Provides a high-performance API metadata caching mechanism with support for scheduled cleanup and manual refresh.
- **API Query Interface**: Exposes RESTful endpoints for external systems to query service API information.

## Technology Stack
- Spring Boot
- Spring Cloud
- OpenAPI 3.0
- RestTemplate
- ReentrantReadWriteLock (for thread-safe caching)
- Gitee + Maven (project hosting and build)

## Module Description
- **ApiMetadataCacheService**: Cache service responsible for storing and managing API metadata.
- **ApiMetadataService**: Metadata service responsible for fetching API metadata from service instances and caching it.
- **ParseOpenApi**: Parses OpenAPI documents to extract API information.
- **ServiceDiscoveryController**: Exposes REST endpoints for querying services and APIs, and for cache refresh operations.
- **ApiInfo / ParamInfo**: Data models representing API details and their parameters.

## Quick Start
1. Ensure JDK 1.8+ and Maven are installed.
2. Clone the project:
   ```bash
   git clone https://gitee.com/BINEAPPLE/maybeRole.git
   ```
3. Build the project:
   ```bash
   mvn clean package
   ```
4. Start the application:
   ```bash
   java -jar target/maybeRole-0.0.1-SNAPSHOT.jar
   ```

## Usage Examples
- Retrieve all services:
  ```
  GET /api/discovery/services
  ```
- Retrieve the API list for a specific service:
  ```
  GET /api/discovery/services/{serviceName}/apis
  ```
- Refresh cache for a specific service:
  ```
  POST /api/discovery/cache/refresh/{serviceName}
  ```
- Retrieve cache statistics:
  ```
  GET /api/discovery/cache/stats
  ```

## Configuration
- Configure service discovery, security authentication, cache size, and other parameters in `bootstrap.yml`.
- The default maximum cache capacity is 100; this can be adjusted via configuration.

## Contribution Guidelines
Issues and Pull Requests are welcome. Please ensure your code style aligns with the project and include relevant test cases.

## License
This project is licensed under the MIT License. See the LICENSE file for details.