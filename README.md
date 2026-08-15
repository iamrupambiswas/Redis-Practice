# Redis Caching with Spring Boot

A practical **Spring Boot + Redis caching** project demonstrating how Redis can be used as a cache layer in front of a MySQL database.

The project explores both **Spring Cache abstraction** and **direct Redis operations** using `RedisTemplate`.

The main focus is understanding how caching improves read performance, how Spring manages cache operations through annotations, and how cache consistency can be maintained when data is created, updated, or deleted.

---

# 🧠 What This Project Demonstrates

This project covers:

* Redis caching
* Spring Cache abstraction
* `@Cacheable`
* `@CachePut`
* `@CacheEvict`
* `@Caching`
* Cache keys
* Cache hit and cache miss concepts
* Cache invalidation
* Cache synchronization after updates
* Cache eviction after deletes
* Caching collections
* Caching individual entities
* Redis `RedisTemplate`
* Redis `opsForValue()`
* Redis TTL / expiration
* Manual Redis caching
* Spring Data Redis
* Redis serialization
* JPA + MySQL + Redis integration
* Database vs cache access
* Cache consistency
* Cache-aside pattern concepts

---

# 🏗️ Architecture

```text
                    HTTP Request
                         |
                         v
                +----------------+
                | BookController |
                +-------+--------+
                        |
                        v
                +----------------+
                |   BookService  |
                +-------+--------+
                        |
                +-------+-------+
                |               |
                v               v
             Redis            MySQL
             Cache           Database
                |
          Cache Hit / Miss
```

The application uses:

```text
Spring Boot
    |
    +-- Spring Cache
    |
    +-- Redis
    |
    +-- JPA / Hibernate
    |
    +-- MySQL
```

Redis acts as the fast-access cache layer, while MySQL remains the primary persistent data store.

---

# 🚀 Why Caching?

A typical request without caching looks like:

```text
Client
  |
  v
Spring Boot
  |
  v
MySQL
  |
  v
Response
```

Every request requires a database query.

With caching:

```text
Client
  |
  v
Spring Boot
  |
  v
Redis
  |
  +---- Cache Hit ----> Response
  |
  +---- Cache Miss
           |
           v
         MySQL
           |
           v
         Redis
           |
           v
        Response
```

Redis is an in-memory data store, so reading frequently requested data from Redis can significantly reduce database load and improve response latency.

---

# 📦 Technologies

* Java
* Spring Boot
* Spring Data Redis
* Spring Cache
* Redis
* MySQL
* Spring Data JPA
* Hibernate
* Lombok
* Maven

---

# 📂 Project Structure

```text
src
└── main
    ├── java
    │   └── com.rupambiswas.redis_demo
    │       │
    │       ├── controller
    │       │   └── BookController.java
    │       │
    │       ├── entity
    │       │   └── Book.java
    │       │
    │       ├── repository
    │       │   └── BookRepository.java
    │       │
    │       └── service
    │           ├── BookService.java
    │           └── RedisService.java
    │
    └── resources
        └── application.properties
```

---

# ⚙️ Configuration

The application uses MySQL as the primary database and Redis as the caching layer.

## MySQL

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/redis_demo
spring.datasource.username=root
spring.datasource.password=root
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

## JPA

```properties
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
```

SQL logging is enabled so that cache behavior can be observed by checking when the application actually queries MySQL.

## Redis

```properties
spring.data.redis.host=localhost
spring.data.redis.port=6379
```

The application runs on:

```text
http://localhost:9090
```

---

# ▶️ Running the Project

## 1. Start MySQL

Create the database:

```sql
CREATE DATABASE redis_demo;
```

Update the username and password in `application.properties` if required.

---

## 2. Start Redis

If Redis is installed locally:

```bash
redis-server
```

Or run Redis using Docker:

```bash
docker run --name redis -p 6379:6379 -d redis
```

Verify Redis:

```bash
redis-cli ping
```

Expected:

```text
PONG
```

---

## 3. Start Spring Boot

Using Maven:

```bash
./mvnw spring-boot:run
```

On Windows:

```bash
mvnw.cmd spring-boot:run
```

The application will start on:

```text
http://localhost:9090
```

---

# 🔌 API Endpoints

## Get All Books

```http
GET /books
```

Example:

```bash
curl http://localhost:9090/books
```

This endpoint uses:

```java
@Cacheable(value = "allBooks")
```

The first request retrieves the books from MySQL and stores the result in Redis.

Subsequent requests can retrieve the result from Redis instead of querying MySQL.

---

# 📖 Get Book by ID

```http
GET /books/{id}
```

Example:

```bash
curl http://localhost:9090/books/1
```

The service uses:

```java
@Cacheable(value = "books", key = "#id")
```

This creates cache entries conceptually similar to:

```text
books::1
books::2
books::3
```

The first request for a book results in a database lookup.

Subsequent requests can be served from Redis.

---

# ➕ Create a Book

```http
POST /books
```

Example:

```bash
curl -X POST http://localhost:9090/books \
-H "Content-Type: application/json" \
-d "{\"title\":\"Clean Code\",\"price\":499.0}"
```

The create operation uses:

```java
@CacheEvict(value = "allBooks", allEntries = true)
```

Why?

Suppose the cache contains:

```text
allBooks
```

and the database contains:

```text
Book 1
Book 2
```

After creating:

```text
Book 3
```

the existing `allBooks` cache would become stale.

Therefore:

```text
Create Book
     |
     v
Save to MySQL
     |
     v
Evict allBooks cache
```

The next `GET /books` request retrieves the updated list from MySQL and caches it again.

---

# ✏️ Update a Book

```http
PUT /books/{id}
```

Example:

```bash
curl -X PUT http://localhost:9090/books/1 \
-H "Content-Type: application/json" \
-d "{\"title\":\"Effective Java\",\"price\":599.0}"
```

The implementation uses:

```java
@Caching(
    put = @CachePut(value = "books", key = "#id"),
    evict = @CacheEvict(value = "allBooks", allEntries = true)
)
```

This demonstrates using multiple cache operations for one database operation.

Two things happen.

### 1. Update the individual book cache

```java
@CachePut(value = "books", key = "#id")
```

`@CachePut` executes the method and then places the returned value into the cache.

Conceptually:

```text
PUT /books/1
      |
      v
Update MySQL
      |
      v
Updated Book
      |
      v
Redis: books::1 = Updated Book
```

This keeps the individual book cache synchronized with the database.

---

### 2. Evict the list cache

```java
@CacheEvict(value = "allBooks", allEntries = true)
```

The cached list is removed because the list may now contain outdated information.

```text
books::1
   |
   | updated
   v
New Book

allBooks
   |
   | invalidated
   v
Removed
```

---

# 🗑️ Delete a Book

```http
DELETE /books/{id}
```

Example:

```bash
curl -X DELETE http://localhost:9090/books/1
```

The implementation uses:

```java
@Caching(
    evict = {
        @CacheEvict(value = "books", key = "#id"),
        @CacheEvict(value = "allBooks", allEntries = true)
    }
)
```

Two caches need to be invalidated.

### Individual book cache

```text
books::1
```

is removed.

### All-books cache

```text
allBooks
```

is also removed because the cached list still contains the deleted book.

Conceptually:

```text
Delete Book
     |
     +---- Delete from MySQL
     |
     +---- Evict books::1
     |
     +---- Evict allBooks
```

---

# 🧩 Spring Cache Annotations

This project specifically practices four important annotations.

---

## `@Cacheable`

Used when reading data.

```java
@Cacheable(value = "books", key = "#id")
public Book getBookById(Long id) {
    return bookRepository.findById(id)
            .orElseThrow();
}
```

Behavior:

```text
Request
   |
   v
Check Redis
   |
   +---- HIT ----> Return cached value
   |
   +---- MISS
            |
            v
         MySQL
            |
            v
      Store in Redis
            |
            v
         Return
```

The method is not executed when a valid cached value already exists.

---

# 🔄 `@CachePut`

Used when the database should be updated and the returned value should also be placed into the cache.

```java
@CachePut(value = "books", key = "#id")
```

Unlike `@Cacheable`, `@CachePut` does **not** skip the method execution.

The method always executes.

Then its returned value is placed into the cache.

---

# 🧹 `@CacheEvict`

Used to remove stale data from the cache.

Example:

```java
@CacheEvict(
    value = "allBooks",
    allEntries = true
)
```

This is important because modifying the database without invalidating related cache entries can result in stale data being returned.

---

# 🔗 `@Caching`

`@Caching` allows multiple cache operations to be combined.

For example:

```java
@Caching(
    put = @CachePut(value = "books", key = "#id"),
    evict = @CacheEvict(value = "allBooks", allEntries = true)
)
```

This allows one operation to:

```text
Update individual cache
+
Invalidate collection cache
```

This is one of the main cache consistency patterns practiced in this project.

---

# 🧠 Cache Hit vs Cache Miss

A **cache hit** occurs when the requested data already exists in Redis.

```text
Request
   |
   v
Redis
   |
   v
Found
   |
   v
Return cached data
```

A **cache miss** occurs when Redis does not contain the requested data.

```text
Request
   |
   v
Redis
   |
   v
Not Found
   |
   v
MySQL
   |
   v
Store in Redis
   |
   v
Return data
```

The project logs database access:

```java
System.out.println("DATABASE HIT");
```

This makes it easy to observe whether the method is actually executing.

---

# 🔑 Cache Keys

Two cache regions are used.

### Individual books

```text
books
```

with:

```java
key = "#id"
```

Resulting conceptually in:

```text
books::1
books::2
books::3
```

### All books

```text
allBooks
```

This represents the cached result of:

```java
bookRepository.findAll()
```

---

# 🛠️ Manual Redis Operations

In addition to Spring Cache, the project contains a `RedisService` demonstrating direct Redis interaction through `RedisTemplate`.

Examples:

```java
redisTemplate.opsForValue().set(key, value);
```

```java
redisTemplate.opsForValue().get(key);
```

```java
redisTemplate.delete(key);
```

This demonstrates the lower-level Redis approach compared with Spring's cache abstraction.

---

# ⏳ Redis TTL

The `RedisService` also demonstrates setting a TTL manually:

```java
redisTemplate.opsForValue()
    .set(key, value, timeout, unit);
```

For example:

```java
redisService.set(
    key,
    book,
    5,
    TimeUnit.MINUTES
);
```

This means the cached value automatically expires after five minutes.

The manually implemented caching code is retained in the project as a learning reference.

---

# 📊 Spring Cache vs Manual Redis

This project intentionally explores two approaches.

| Approach     | Example         | Responsibility                      |
| ------------ | --------------- | ----------------------------------- |
| Spring Cache | `@Cacheable`    | Spring manages cache operations     |
| Manual Redis | `RedisTemplate` | Application directly controls Redis |

### Spring Cache

```java
@Cacheable(value = "books", key = "#id")
```

Advantages:

* Less code
* Declarative
* Easy integration with Spring
* Cache behavior expressed through annotations

### Manual Redis

```java
redisTemplate.opsForValue().get(key);
redisTemplate.opsForValue().set(key, value);
```

Advantages:

* Full control over Redis
* Useful for custom caching logic
* Direct access to Redis features
* Useful when implementing custom cache behavior

---

# 🔬 Testing the Cache

The easiest way to understand the project is to watch the SQL logs.

Because:

```properties
spring.jpa.show-sql=true
```

Hibernate prints database queries.

---

## Test 1 — Cache Miss

Call:

```bash
curl http://localhost:9090/books/1
```

You should see a database query.

The result is then stored in Redis.

---

## Test 2 — Cache Hit

Call the same endpoint again:

```bash
curl http://localhost:9090/books/1
```

The cached value should be returned without executing the repository method again.

You can verify this by observing the SQL logs.

---

## Test 3 — Update

Update the book:

```bash
curl -X PUT http://localhost:9090/books/1 \
-H "Content-Type: application/json" \
-d "{\"title\":\"Updated Book\",\"price\":699.0}"
```

The individual cache:

```text
books::1
```

is updated using `@CachePut`.

The `allBooks` cache is evicted.

---

## Test 4 — Delete

Delete the book:

```bash
curl -X DELETE http://localhost:9090/books/1
```

The following caches are invalidated:

```text
books::1
allBooks
```

---

# 🔍 Inspect Redis

Start the Redis CLI:

```bash
redis-cli
```

List keys:

```bash
KEYS *
```

Depending on the configured Redis cache key prefix, you may see keys similar to:

```text
books::1
books::2
allBooks
```

You can inspect a cached value with:

```bash
GET <key>
```

The exact representation depends on the Redis serializer configured by the application.

---

# ⚠️ Cache Consistency

One of the important concepts practiced in this project is **cache invalidation**.

Simply caching database results is not enough.

Consider:

```text
MySQL
Book 1 → "Clean Code"
```

Redis contains:

```text
Book 1 → "Clean Code"
```

Now the database changes:

```text
MySQL
Book 1 → "Effective Java"
```

If Redis is not updated or invalidated, the application may continue returning:

```text
"Clean Code"
```

even though the database contains:

```text
"Effective Java"
```

Therefore, write operations need an appropriate cache strategy.

This project demonstrates:

```text
CREATE
   ↓
Evict collection cache

UPDATE
   ↓
Update individual cache
   +
Evict collection cache

DELETE
   ↓
Evict individual cache
   +
Evict collection cache
```

---

# 🧠 Cache-Aside Pattern

The read behavior demonstrated by `@Cacheable` follows the general idea of the **cache-aside pattern**.

```text
             Read Request
                  |
                  v
             Check Cache
             /         \
           HIT         MISS
            |            |
            v            v
          Return       Database
                         |
                         v
                    Store Cache
                         |
                         v
                       Return
```

The database remains the source of truth while Redis provides a faster access layer.

---

# 📈 Benefits of Caching

Caching can provide:

* Reduced database load
* Lower response latency
* Better throughput
* Improved scalability
* Reduced repeated database queries
* Better performance for frequently accessed data

However, caching also introduces additional complexity around:

* Cache invalidation
* Stale data
* Memory usage
* Serialization
* TTL management
* Redis availability
* Cache consistency

---

# 🧪 Concepts Practiced

This project was built to practice the following Redis and backend concepts:

### Redis Fundamentals

* Redis as an in-memory data store
* Redis keys and values
* Redis `RedisTemplate`
* Redis `opsForValue()`
* Redis `GET`
* Redis `SET`
* Redis `DELETE`
* TTL and expiration

### Spring Cache

* `@Cacheable`
* `@CachePut`
* `@CacheEvict`
* `@Caching`
* Cache names
* Cache keys
* Cache hit/miss behavior

### Database Integration

* MySQL
* Spring Data JPA
* Hibernate
* Repository pattern
* Database as source of truth

### Cache Management

* Cache invalidation
* Cache consistency
* Collection cache invalidation
* Individual entity cache updates
* Cache-aside pattern
* Manual caching vs Spring Cache abstraction

### Serialization

* Storing Java objects in Redis
* `Serializable`
* Redis serialization/deserialization concepts

---

# 🚀 Possible Future Improvements

This project can be extended with:

* Redis TTL configuration for Spring Cache
* JSON serialization using Jackson
* Redis cache configuration class
* Custom `CacheManager`
* Cache statistics
* Cache hit/miss metrics
* Redis connection pooling
* Docker Compose
* Redis Cluster
* Distributed caching
* Cache warming
* Cache penetration protection
* Cache stampede protection
* Cache breakdown protection
* `@CacheConfig`
* Custom cache key generators
* Caffeine + Redis two-level caching
* Integration testing with Testcontainers
* Load testing
* Prometheus metrics
* Grafana dashboards

---

# 🎯 Learning Progression

The project follows this progression:

```text
Direct Redis Operations
          ↓
RedisTemplate
          ↓
Manual GET / SET / DELETE
          ↓
TTL-based Caching
          ↓
Spring Cache Abstraction
          ↓
@Cacheable
          ↓
@CachePut
          ↓
@CacheEvict
          ↓
@Caching
          ↓
Cache Invalidation
          ↓
Cache Consistency
```

The goal was to understand not only **how to cache data**, but also how to manage the cache correctly when the underlying database changes.

---

# 📌 Key Takeaways

Through this project, I practiced:

* Integrating Redis with Spring Boot
* Using Redis as a caching layer
* Implementing cache-aside behavior
* Understanding cache hits and misses
* Using Spring's cache abstraction
* Using `@Cacheable` for read-heavy operations
* Using `@CachePut` to synchronize updated cache entries
* Using `@CacheEvict` to invalidate stale data
* Combining multiple cache operations with `@Caching`
* Working with Redis TTL
* Using `RedisTemplate` for direct Redis operations
* Understanding serialization of cached Java objects
* Managing individual and collection caches
* Understanding cache consistency and invalidation
* Integrating Redis, MySQL, JPA, and Spring Boot

---

## ⭐ Project Goal

The goal of this project was to gain hands-on experience with **Redis caching in a Spring Boot application** and understand the practical problems that appear when introducing a cache layer between an application and its database.

The project focuses on both the implementation and the underlying concepts required to build reliable cache-backed backend services.
