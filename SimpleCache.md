## Code Review

You are reviewing the following code submitted as part of a task to implement an item cache in a highly concurrent application. The anticipated load includes: thousands of reads per second, hundreds of writes per second, tens of concurrent threads.
Your objective is to identify and explain the issues in the implementation that must be addressed before deploying the code to production. Please provide a clear explanation of each issue and its potential impact on production behaviour.

---

**Review (numbered list of issues):**

1. **Expired entries are never removed.** The cache only checks TTL when you call `get()`. If a key is never requested again after it expires, that entry stays in the map forever. At hundreds of writes/sec with a 1‑minute TTL you’ll keep adding entries and only ever remove them on the rare re-get. So the map grows without bound and you’ll eventually hit OOM. This is the main thing that would bite us in production—we’ve seen similar caches blow up in prod when there’s no background cleanup or size limit.

2. **`size()` is misleading.** It returns the total number of entries in the map, including expired ones. So callers can’t rely on it for “how many live entries” or for metrics. Under load, size will drift upward and not reflect what’s actually usable.

3. **No way to configure TTL.** The 60-second TTL is hardcoded. Different use cases need different expiry (e.g. short for session data, longer for reference data). Right now you’d have to duplicate the class or fork it to change behaviour.

4. **No cap on how many keys we hold.** Even if we fixed expiry cleanup, a burst of distinct keys could still grow the cache until we run out of memory. For a high-concurrency system we’d want either a max size (with an eviction policy) or at least the ability to plug one in.

5. **Null value vs “not present” ambiguity.** If someone does `put(key, null)`, we store a `CacheEntry` with a null value. Then `get(key)` returns null and there’s no way to tell whether the key is missing or was explicitly cached as null. That can lead to bugs in callers that use null to mean “not found” and then refresh or fallback.

6. **Small race on expiry.** Between the `getTimestamp()` check and `getValue()` another thread could consider the entry expired and do something that invalidates it. In practice this is usually acceptable for a cache (you might return something that just expired), but it’s worth being aware that the “valid at get” check isn’t atomic with the use of the value.

7. **No removal API.** Once an entry is in the cache, the only way it disappears is by expiring (and even then it’s only logically “gone” until we fix point 1). For invalidation on events (e.g. “user X updated, drop all keys for X”) we’d need at least a `remove(K)` or clear-by-pattern; otherwise the cache can serve stale data after updates.

---

**Code under review:**

```java
import java.util.concurrent.ConcurrentHashMap;

public class SimpleCache<K, V> {
    private final ConcurrentHashMap<K, CacheEntry<V>> cache = new ConcurrentHashMap<>();
    private final long ttlMs = 60000; // 1 minute

    public static class CacheEntry<V> {
        private final V value;
        private final long timestamp;

        public CacheEntry(V value, long timestamp) {
            this.value = value;
            this.timestamp = timestamp;
        }

        public V getValue() {
            return value;
        }

        public long getTimestamp() {
            return timestamp;
        }
    }

    public void put(K key, V value) {
        cache.put(key, new CacheEntry<>(value, System.currentTimeMillis()));
    }

    public V get(K key) {
        CacheEntry<V> entry = cache.get(key);
        if (entry != null) {
            if (System.currentTimeMillis() - entry.getTimestamp() < ttlMs) {
                return entry.getValue();
            }
        }
        return null;
    }

    public int size() {
        return cache.size();
    }
}
```
