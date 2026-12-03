# ASOSpy Free Public ASO Toolkit (Java + XML)

Native Android application built with **Java** and **XML** (`ViewBinding` + Material Components 3 + Room SQLite) that fetches **100% free, publicly available ASO data** without Firebase, logins, API keys, or paid subscriptions.

## Public (Free) Data Sources Integrated
1. **Apple iTunes Search & Lookup API** (`itunes.apple.com/search`, `/lookup`): Live ratings, review counts, icons, versions, file sizes, languages, and descriptions.
2. **Apple Top Charts RSS Feeds** (`rss.applemarketingtools.com`, `itunes.apple.com/rss`): Live Top Free, Top Paid, and Top Grossing charts across US, IN, GB, DE, and JP.
3. **Google Play Public Store Parser** (`play.google.com/store/apps/details`, `/search`): Extracts public titles, developers, ratings, review counts, icons, and descriptions from JSON-LD and meta tags.
4. **ASOSpy Public Search Index** (`asospy.com/.well-known/search?q={query}`): Open endpoint discovered in ASOSpy metadata.
5. **Google Keyword Suggest & On-Device Analyzers** (`suggestqueries.google.com`): Long-tail keyword ideas, competitor difficulty scoring, 30/80/4000 metadata character-limit & keyword density audit, and cross-country localization checks.

## Excluded Paid / Auth-Gated Items
- No Firebase, no user login/account gates, no paid ad-spy networks, and no proprietary paid revenue estimation paywalls.