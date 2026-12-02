export const APP_SETTINGS = {
    debounceDelayMs: 300,
    pagination: {
        defaultPageSize: 6,
        defaultPageLoaded: 5,
        // Spring Boot cursor endpoints cap pageSize at 100; 16 * 6 stays below that limit.
        maxPageLoaded: 16
    },
} as const
