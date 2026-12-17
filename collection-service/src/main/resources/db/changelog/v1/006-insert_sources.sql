insert into sources (code, name, source_type, enabled, description)
values
    (
        'rss',
        'RSS / Atom',
        'FEED',
        TRUE,
        'Collection of publications from RSS and Atom feeds'
    ),
    (
        'web_search',
        'Web Search',
        'SEARCH_API',
        TRUE,
        'Search for brand mentions through external search APIs'
    ),
    (
        'telegram',
        'Telegram',
        'SOCIAL_API',
        FALSE,
        'Collection of public Telegram channel publications'
    ),
    (
        'vk',
        'VK',
        'SOCIAL_API',
        FALSE,
        'Collection of publications from VK communities'
    ),
    (
        'web_scraping',
        'Web Scraping',
        'SCRAPER',
        FALSE,
        'Direct extraction of publications from websites'
    )
    on conflict (code) do nothing;
