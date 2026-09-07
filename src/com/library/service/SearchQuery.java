package com.library.service;

/** The set of criteria the catalogue search understands. */
public class SearchQuery {

    public enum Sort { RELEVANCE, TITLE, NEWEST, POPULARITY, AVAILABILITY }

    private String text = "";
    private String genreId = "";
    private String authorId = "";
    private String language = "";
    private boolean availableOnly;
    private boolean includeReference = true;
    private int yearFrom;
    private int yearTo;
    private Sort sort = Sort.RELEVANCE;
    private int page = 1;
    private int pageSize = 12;

    public String getText() { return text; }
    public SearchQuery setText(String text) { this.text = text == null ? "" : text.trim(); return this; }

    public String getGenreId() { return genreId; }
    public SearchQuery setGenreId(String genreId) { this.genreId = genreId == null ? "" : genreId; return this; }

    public String getAuthorId() { return authorId; }
    public SearchQuery setAuthorId(String authorId) { this.authorId = authorId == null ? "" : authorId; return this; }

    public String getLanguage() { return language; }
    public SearchQuery setLanguage(String language) { this.language = language == null ? "" : language; return this; }

    public boolean isAvailableOnly() { return availableOnly; }
    public SearchQuery setAvailableOnly(boolean availableOnly) { this.availableOnly = availableOnly; return this; }

    public boolean isIncludeReference() { return includeReference; }
    public SearchQuery setIncludeReference(boolean includeReference) { this.includeReference = includeReference; return this; }

    public int getYearFrom() { return yearFrom; }
    public SearchQuery setYearFrom(int yearFrom) { this.yearFrom = yearFrom; return this; }

    public int getYearTo() { return yearTo; }
    public SearchQuery setYearTo(int yearTo) { this.yearTo = yearTo; return this; }

    public Sort getSort() { return sort; }
    public SearchQuery setSort(Sort sort) { this.sort = sort == null ? Sort.RELEVANCE : sort; return this; }

    public int getPage() { return page; }
    public SearchQuery setPage(int page) { this.page = Math.max(1, page); return this; }

    public int getPageSize() { return pageSize; }
    public SearchQuery setPageSize(int pageSize) { this.pageSize = Math.max(1, pageSize); return this; }
}
