# MaybeRole 项目说明文档

## 项目简介
MaybeRole 是一个基于 Spring Boot 的微服务 API 元数据管理服务，主要功能包括服务发现、API 元数据获取、缓存管理以及提供统一的 API 信息结构。该项目可用于微服务架构中对服务的 API 进行统一管理与查询。

## 核心功能
- **服务发现**：支持从服务注册中心获取服务列表及其实例信息。
- **API 元数据获取**：通过集成 OpenAPI/Swagger，动态获取服务的 API 信息。
- **缓存管理**：提供高性能的 API 元数据缓存机制，并支持定时清理和手动刷新。
- **API 查询接口**：提供 RESTful 接口供外部系统查询服务 API 信息。

## 技术栈
- Spring Boot
- Spring Cloud
- OpenAPI 3.0
- RestTemplate
- ReentrantReadWriteLock（用于缓存线程安全）
- Gitee + Maven（项目托管与构建）

## 模块说明
- **ApiMetadataCacheService**：缓存服务，负责 API 元数据的存储与管理。
- **ApiMetadataService**：元数据服务，负责从服务实例获取 API 元数据并缓存。
- **ParseOpenApi**：解析 OpenAPI 文档，提取 API 信息。
- **ServiceDiscoveryController**：对外暴露的 REST 接口，用于服务和 API 查询、缓存刷新等。
- **ApiInfo / ParamInfo**：数据模型，用于描述 API 及其参数信息。

## 快速启动
1. 确保已安装 JDK 1.8+ 和 Maven。
2. 克隆项目：
   ```bash
   git clone https://gitee.com/BINEAPPLE/maybeRole.git
   ```
3. 构建项目：
   ```bash
   mvn clean package
   ```
4. 启动应用：
   ```bash
   java -jar target/maybeRole-0.0.1-SNAPSHOT.jar
   ```

## 使用示例
- 获取所有服务：
  ```
  GET /api/discovery/services
  ```
- 获取服务的 API 列表：
  ```
  GET /api/discovery/services/{serviceName}/apis
  ```
- 刷新指定服务的缓存：
  ```
  POST /api/discovery/cache/refresh/{serviceName}
  ```
- 获取缓存统计信息：
  ```
  GET /api/discovery/cache/stats
  ```

## 配置说明
- 可在 `bootstrap.yml` 中配置服务发现、安全认证、缓存大小等参数。
- 缓存默认最大容量为 100，可通过配置修改。

## 贡献指南
欢迎提交 Issue 和 Pull Request。请确保代码风格与项目一致，并提供必要的测试用例。

## 许可证
本项目采用 MIT 许可证。详情请查看 LICENSE 文件。