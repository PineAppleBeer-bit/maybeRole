package org.example.maybeRole.Service;

import org.example.maybeRole.entity.ApiInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * API元数据本地缓存服务类
 * 提供本地内存缓存功能，用于存储服务的API元数据信息
 *
 * 功能特性：
 * 1. 支持LRU（最近最少使用）缓存淘汰策略
 * 2. 支持设置缓存大小上限
 * 3. 支持定时清除缓存（每小时执行一次）
 * 4. 线程安全的缓存操作
 *
 * @author maybe-role
 */
@Service
public class ApiMetadataCacheService {

    private static final Logger logger = LoggerFactory.getLogger(ApiMetadataCacheService.class);

    /**
     * 默认缓存大小上限
     * 当缓存条目数量超过此值时，将按照LRU策略淘汰最久未使用的条目
     */
    private static final int DEFAULT_MAX_CACHE_SIZE = 1000;

    /**
     * 缓存存储结构
     * Key: 服务名称（如：order-service）
     * Value: 该服务的API信息列表
     */
    private final Map<String, CacheEntry> cache;

    /**
     * 读写锁，保证线程安全
     * 读操作使用读锁（共享锁），写操作使用写锁（独占锁）
     */
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    /**
     * 当前缓存大小上限
     * 可通过构造函数或setter方法动态调整
     */
    private int maxCacheSize;

    /**
     * 构造函数，初始化缓存
     * 使用默认的缓存大小上限
     */
    public ApiMetadataCacheService() {
        this(DEFAULT_MAX_CACHE_SIZE);
    }

    /**
     * 构造函数，初始化缓存
     *
     * @param maxCacheSize 缓存大小上限，必须大于0
     */
    public ApiMetadataCacheService(int maxCacheSize) {
        if (maxCacheSize <= 0) {
            throw new IllegalArgumentException("缓存大小上限必须大于0");
        }
        this.maxCacheSize = maxCacheSize;
        // 使用ConcurrentHashMap保证线程安全
        // 使用LinkedHashMap的accessOrder=true实现LRU特性
        this.cache = Collections.synchronizedMap(
                new LinkedHashMap<String, CacheEntry>(16, 0.75f, true) {
                    @Override
                    protected boolean removeEldestEntry(Map.Entry<String, CacheEntry> eldest) {
                        // 当缓存大小超过上限时，自动删除最久未使用的条目
                        boolean shouldRemove = size() > ApiMetadataCacheService.this.maxCacheSize;
                        if (shouldRemove) {
                            logger.debug("缓存已满，移除最久未使用的条目：{}", eldest.getKey());
                        }
                        return shouldRemove;
                    }
                }
        );
        logger.info("API元数据缓存服务初始化完成，缓存大小上限：{}", maxCacheSize);
    }

    /**
     * 缓存条目内部类
     * 包含API信息列表和缓存时间戳
     */
    private static class CacheEntry {
        /**
         * API信息列表
         */
        private final List<ApiInfo> apiInfos;

        /**
         * 缓存时间戳（毫秒）
         * 用于记录数据缓存的时间，便于监控和调试
         */
        private final long cacheTime;

        /**
         * 构造函数
         *
         * @param apiInfos API信息列表
         */
        public CacheEntry(List<ApiInfo> apiInfos) {
            this.apiInfos = apiInfos != null ? new ArrayList<>(apiInfos) : new ArrayList<>();
            this.cacheTime = System.currentTimeMillis();
        }

        /**
         * 获取API信息列表
         * 
         * @return API信息列表副本
         */
        public List<ApiInfo> getApiInfos() {
            return new ArrayList<>(apiInfos); // 返回副本，防止外部修改
        }

        /**
         * 获取缓存时间戳
         * 
         * @return 缓存时间戳（毫秒）
         */
        public long getCacheTime() {
            return cacheTime;
        }
    }

    /**
     * 将服务的API元数据存储到缓存中
     *
     * @param serviceName 服务名称
     * @param apiInfos API信息列表
     */
    public void put(String serviceName, List<ApiInfo> apiInfos) {
        if (serviceName == null || serviceName.trim().isEmpty()) {
            logger.warn("服务名称为空，无法缓存");
            return;
        }

        if (apiInfos == null) {
            logger.warn("API信息列表为空，无法缓存服务[{}]的数据", serviceName);
            return;
        }

        lock.writeLock().lock();
        try {
            cache.put(serviceName, new CacheEntry(apiInfos));
            logger.info("成功缓存服务[{}]的API元数据，共{}个接口", serviceName, apiInfos.size());
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 从缓存中获取服务的API元数据
     *
     * @param serviceName 服务名称
     * @return API信息列表，如果缓存中不存在则返回null
     */
    public List<ApiInfo> get(String serviceName) {
        if (serviceName == null || serviceName.trim().isEmpty()) {
            return null;
        }

        lock.readLock().lock();
        try {
            CacheEntry entry = cache.get(serviceName);
            if (entry != null) {
                logger.debug("从缓存中获取服务[{}]的API元数据，缓存时间：{}",
                        serviceName, new Date(entry.getCacheTime()));
                return entry.getApiInfos();
            }
            logger.debug("缓存中不存在服务[{}]的API元数据", serviceName);
            return null;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 检查缓存中是否存在指定服务的API元数据
     *
     * @param serviceName 服务名称
     * @return 如果存在返回true，否则返回false
     */
    public boolean contains(String serviceName) {
        if (serviceName == null || serviceName.trim().isEmpty()) {
            return false;
        }

        lock.readLock().lock();
        try {
            return cache.containsKey(serviceName);
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 从缓存中移除指定服务的API元数据
     *
     * @param serviceName 服务名称
     * @return 如果移除成功返回true，否则返回false
     */
    public boolean remove(String serviceName) {
        if (serviceName == null || serviceName.trim().isEmpty()) {
            return false;
        }

        lock.writeLock().lock();
        try {
            CacheEntry removed = cache.remove(serviceName);
            if (removed != null) {
                logger.info("从缓存中移除服务[{}]的API元数据", serviceName);
                return true;
            }
            return false;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 清除所有缓存数据
     * 定时任务会每小时调用一次此方法
     */
    public void clear() {
        lock.writeLock().lock();
        try {
            int size = cache.size();
            cache.clear();
            logger.info("已清除所有缓存数据，共清除{}条记录", size);
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 获取当前缓存大小
     *
     * @return 当前缓存中的条目数量
     */
    public int size() {
        lock.readLock().lock();
        try {
            return cache.size();
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 获取缓存大小上限
     *
     * @return 缓存大小上限
     */
    public int getMaxCacheSize() {
        return maxCacheSize;
    }

    /**
     * 设置缓存大小上限
     *
     * @param maxCacheSize 新的缓存大小上限，必须大于0
     */
    public void setMaxCacheSize(int maxCacheSize) {
        if (maxCacheSize <= 0) {
            throw new IllegalArgumentException("缓存大小上限必须大于0");
        }
        lock.writeLock().lock();
        try {
            this.maxCacheSize = maxCacheSize;
            logger.info("缓存大小上限已更新为：{}", maxCacheSize);

            // 如果当前缓存大小超过新的上限，需要清理多余的条目
            while (cache.size() > maxCacheSize) {
                // LinkedHashMap的accessOrder=true保证了LRU顺序
                // 移除第一个（最久未使用的）条目
                String firstKey = cache.keySet().iterator().next();
                cache.remove(firstKey);
                logger.debug("因缓存大小上限调整，移除条目：{}", firstKey);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * 获取缓存统计信息
     *
     * @return 包含缓存统计信息的Map
     */
    public Map<String, Object> getCacheStats() {
        lock.readLock().lock();
        try {
            Map<String, Object> stats = new HashMap<>();
            stats.put("currentSize", cache.size());
            stats.put("maxSize", maxCacheSize);
            stats.put("usageRate", cache.size() * 100.0 / maxCacheSize);

            // 计算缓存中所有服务的接口总数
            int totalApis = cache.values().stream()
                    .mapToInt(entry -> entry.getApiInfos().size())
                    .sum();
            stats.put("totalApis", totalApis);

            return stats;
        } finally {
            lock.readLock().unlock();
        }
    }

    /**
     * 定时任务：每小时清除一次缓存
     *
     * Cron表达式说明：
     * - 0 0 * * * ? 表示每小时的第0分0秒执行
     * - 也可以使用 0 0 0/1 * * ? 表示每1小时执行一次
     *
     * 注意：需要在主应用类上添加@EnableScheduling注解以启用定时任务
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void scheduledClearCache() {
        logger.info("定时任务触发：开始清除API元数据缓存");
        clear();
        logger.info("定时任务完成：已清除所有API元数据缓存");
    }

    /**
     * 刷新指定服务的缓存
     * 从缓存中移除该服务的数据，下次获取时会重新加载
     *
     * @param serviceName 服务名称
     * @return 如果刷新成功返回true，否则返回false
     */
    public boolean refresh(String serviceName) {
        return remove(serviceName);
    }

    /**
     * 刷新所有服务的缓存
     * 清除所有缓存数据
     */
    public void refreshAll() {
        clear();
    }
}