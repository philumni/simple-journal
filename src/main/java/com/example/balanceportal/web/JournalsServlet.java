package com.example.balanceportal.web;

import com.example.balanceportal.dao.JournalDao;
import com.example.balanceportal.model.JournalEntry;
import com.example.balanceportal.security.SessionAuth;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/journals")
public class JournalsServlet extends BaseApiServlet {
    private static final int DEFAULT_PAGE_SIZE = 4;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    private final JournalDao journalDao = new JournalDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long customerId = SessionAuth.currentCustomerId(request);
        if (customerId == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "You are not signed in.");
            return;
        }

        int page = readPositiveNumber(request.getParameter("page"), 1);
        int pageSize = readPositiveNumber(request.getParameter("pageSize"), DEFAULT_PAGE_SIZE);
        int offset = (page - 1) * pageSize;

        try {
            List<JournalEntry> journals = journalDao.findPageByCustomerId(customerId, pageSize, offset);
            int totalEntries = journalDao.countByCustomerId(customerId);
            int totalPages = Math.max(1, (int) Math.ceil((double) totalEntries / pageSize));

            List<Map<String, Object>> rows = journals.stream()
                    .map(this::toPreviewRow)
                    .toList();

            writeJson(response, HttpServletResponse.SC_OK, Map.of(
                    "ok", true,
                    "pagination", Map.of(
                            "page", page,
                            "pageSize", pageSize,
                            "totalEntries", totalEntries,
                            "totalPages", totalPages
                    ),
                    "journals", rows
            ));
        } catch (SQLException exception) {
            getServletContext().log("Could not load journals for customer: " + customerId, exception);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Could not load journal entries.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long customerId = SessionAuth.currentCustomerId(request);
        if (customerId == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "You are not signed in.");
            return;
        }

        CreateJournalPayload payload = readJson(request, CreateJournalPayload.class);
        if (payload == null) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "Request body is required.");
            return;
        }

        String title = clean(payload.title());
        String content = clean(payload.content());

        if (title.isBlank() || content.isBlank()) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "A title and journal text are required.");
            return;
        }

        try {
            JournalEntry journal = journalDao.createJournal(customerId, title, content);
            writeJson(response, HttpServletResponse.SC_CREATED, Map.of(
                    "ok", true,
                    "journal", toDetailRow(journal)
            ));
        } catch (SQLException exception) {
            getServletContext().log("Could not create a journal entry for customer: " + customerId, exception);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Could not save the journal entry.");
        }
    }

    private Map<String, Object> toPreviewRow(JournalEntry journal) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", journal.id());
        row.put("title", journal.title());
        row.put("preview", buildPreview(journal.content()));
        row.put("createdAt", journal.createdAt().format(DATE_FORMAT));
        row.put("updatedAt", journal.updatedAt().format(DATE_FORMAT));
        return row;
    }

    private Map<String, Object> toDetailRow(JournalEntry journal) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", journal.id());
        row.put("title", journal.title());
        row.put("content", journal.content());
        row.put("createdAt", journal.createdAt().format(DATE_FORMAT));
        row.put("updatedAt", journal.updatedAt().format(DATE_FORMAT));
        return row;
    }

    private String buildPreview(String content) {
        String singleLine = content.replace("\r", " ").replace("\n", " ").trim();
        if (singleLine.length() <= 180) {
            return singleLine;
        }

        return singleLine.substring(0, 177) + "...";
    }

    private int readPositiveNumber(String rawValue, int fallback) {
        if (rawValue == null || rawValue.isBlank()) {
            return fallback;
        }

        try {
            int value = Integer.parseInt(rawValue);
            return value > 0 ? value : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }

    private record CreateJournalPayload(String title, String content) {
    }
}
