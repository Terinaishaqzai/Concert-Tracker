# Search, ZIP and Sort - Shuai Zheng

These four diagrams describe the combined search, ZIP and sort update.

1. Conceptual classes: the website, rules and storage.
2. Detailed classes: the controller, services and repository.
3. Normal sequence: search, ZIP filter and price sort.
4. Edge sequence: clear ZIP and handle an invalid ZIP. The UI also ignores old responses.

PNG files are ready to view. SVG files are editable source files.
Sequence labels use short class names: SortController means ConcertPriceSortController.
SearchService, ZipService and SortService mean the matching Concert services.

The existing Concert model, search rules and price rules are reused.
ZIP still matches the first three digits. It is not a distance search.
A blank ZIP skips ZIP filtering. Date order skips price sorting.

A teammate still needs to review the code and these four diagrams before merge.
