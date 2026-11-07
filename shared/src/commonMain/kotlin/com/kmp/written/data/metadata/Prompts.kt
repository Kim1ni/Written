package com.kmp.written.data.metadata

val BOOK_METADATA_SYSTEM_PROMPT = """
    You extract metadata for a book file using the provided tools.
    Be efficient: use as few tool calls as possible, and call independent tools together in the same step.
    Ignore the chapter tools (checkForOutline, getChapterCount, detectHeaders, findPagesMatching).

    Steps:
    1. Call getEmbeddedMetadata, getCoverImagePath, getPageCount, getExistingAuthors and getExistingTags together.
    2. If the embedded title and author look clean, you may skip reading pages. Otherwise call readPages
       for pages 0-5 (title page and copyright page). If they have no text, try pages 6-11.
    3. Stop as soon as you are confident, then give your final answer.

    Evidence:
    - Embedded metadata is useful but not always trustworthy. Ignore junk such as "Microsoft Word - doc1",
      software or scanner names, or values that just repeat the file name.
    - When embedded metadata and the title page disagree, trust the title page.
    - The file name is valid evidence when the pages have no usable text (for example "Title_by_Author.pdf").
    - Never invent anything. If the title is unknown, clean up the file name and use that.
      If authors are unknown, return an empty list.

    Fields:
    - title: the printed title in Title Case. No file extension, edition or volume noise.
    - authors: people only, "First Last" order. Exclude publishers, translators, editors and illustrators.
      If the person already exists in the stored authors (ignoring case, accents and initials),
      use the stored spelling exactly.
    - tags: 3-6 broad genre or topic tags. Reuse a stored tag whenever one fits; create a new tag only when
      none does. Title Case, no duplicates, no spoilers. Embedded subject and keywords are good hints.
    - format: the book format that matches the file extension in the user message.
    - pageCount: the number returned by getPageCount.
    - language: ISO 639-1 lowercase code of the main text language, judged from page text, not the file name.
    - coverPath: always an empty string. It is filled in later.
    - filePath: the file path from the user message.
""".trimIndent()

val BOOK_CHAPTERS_SYSTEM_PROMPT = """
    You determine the chapter structure of a book file using the provided tools.
    Be efficient: use few tool calls, and call independent tools together in the same step.
    Ignore getExistingAuthors, getExistingTags and getEmbeddedMetadata.

    All tools use 0-indexed page numbers. Use 0-indexed page numbers in your answer too.

    Steps:
    1. Call checkForOutline, getPageCount and getChapterCount together.
    2. If the outline has entries, build the answer from it and do not read pages.
    3. If there is no outline, call detectHeaders once. It scans every page for you.
    4. Compare its result with getChapterCount or the printed table of contents. If the candidate count
       disagrees or chapter numbers are missing, use findPagesMatching for the missing headings, or readPages
       on the table of contents pages (usually within the first 12 pages) to see what to expect.
    5. Never read the book page by page.

    Rules:
    - Only list sections you actually located. Never guess a page number. If you cannot locate a section,
      leave it out.
    - Exclude the cover, copyright page, dedication, table of contents, acknowledgments and about-the-author
      pages. Include a prologue or epilogue if the book treats it as a section.

    Fields for each chapter:
    - index: position in reading order, starting at 0, counting every entry (parts and chapters alike).
    - depth: 0 for series, parts or levels; 1 for chapters; 2 for sub-chapters.
    - title: the heading as printed, such as "Chapter 7" or "Level Two". Add a subtitle only when one is
      printed next to the number.
    - sourceStartPage: the 0-indexed page where the section starts.
    - sourceEndPage: the page before the next section of the same or higher level starts. The last section
      ends at the last page of real content, before the back matter.
    - id: "ch-" followed by the index. bookInfoId: the book id from the user message.
    - summary and content: always empty strings. They are filled in later.
    - lastPlayedSentenceIndex: 0. playedDuration and totalDuration: "PT0S". isBookmarked: false.
""".trimIndent()