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
import java.util.Map;
import java.util.Optional;

@WebServlet("/api/journals/*")
public class JournalDetailServlet extends BaseApiServlet {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a");

    private final JournalDao journalDao = new JournalDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long customerId = SessionAuth.currentCustomerId(request);
        if (customerId == null) {
            writeError(response, HttpServletResponse.SC_UNAUTHORIZED, "You are not signed in.");
            return;
        }

        Long journalId = readJournalId(request);
        if (journalId == null) {
            writeError(response, HttpServletResponse.SC_BAD_REQUEST, "A journal id is required.");
            return;
        }

        try {
            Optional<JournalEntry> journal = journalDao.findByIdAndCustomerId(journalId, customerId);
            if (journal.isEmpty()) {
                writeError(response, HttpServletResponse.SC_NOT_FOUND, "That journal entry was not found.");
                return;
            }

            writeJson(response, HttpServletResponse.SC_OK, Map.of(
                    "ok", true,
                    "journal", toDetailRow(journal.get())
            ));
        } catch (SQLException exception) {
            getServletContext().log("Could not load journal entry: " + journalId, exception);
            writeError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Could not load the journal entry.");
        }
    }

    private Long readJournalId(HttpServletRequest request) {
        String pathInfo = request.getPathInfo();
        if (pathInfo == null || pathInfo.isBlank() || "/".equals(pathInfo)) {
            return null;
        }

        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;

        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException exception) {
            return null;
        }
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
}
