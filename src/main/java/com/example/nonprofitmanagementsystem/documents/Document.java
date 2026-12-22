package com.example.nonprofitmanagementsystem.documents;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.time.LocalDateTime;

// Template Method pattern: Document defines the fixed steps of generating a document.
public abstract class Document {
    private int documentId;
    private LocalDateTime createdDate;
    private String content;
    private String filePath;

    public Document(int documentId) {
        this.documentId = documentId;
        this.createdDate = LocalDateTime.now();
    }

    // Rebuilds a document that was saved in the database
    protected Document(int documentId, LocalDateTime createdDate, String content, String filePath) {
        if (createdDate == null) {
            throw new IllegalArgumentException("Created date is required");
        }
        this.documentId = documentId;
        this.createdDate = createdDate;
        this.content = content;
        this.filePath = filePath;
    }

    public int getDocumentId() {return documentId;}
    public LocalDateTime getCreatedDate() {return createdDate;}
    public String getContent() {return content;}

    // Template method: final so subclasses cannot change the order of the steps.
    public final String generate() {
        if (!validateData()) {
            throw new IllegalStateException("Invalid data for " + getDocumentType());
        }
        return buildHeader() + buildBody() + buildFooter();
    }

    // Fixed step: final so every document has the same header.
    protected final String buildHeader() {
        return "NonProfit Management System\n"
                + "Document ID: " + documentId + "\n"
                + "Created: " + createdDate + "\n"
                + "----------------------------\n";
    }

    // Steps every subclass must implement.
    protected abstract boolean validateData();
    protected abstract String buildBody();

    // Hook: has a default implementation, subclasses may override it.
    protected String buildFooter() {
        return "\n----------------------------\n"
                + "Thank you for supporting our organization.";
    }

    public boolean saveDocument(String filePath) {
        try {
            this.content = generate();
            Files.writeString(Path.of(filePath), content);
            this.filePath = filePath;
            return true;
        } catch (IOException e) {
            return false;
        }
    }
    public String getFilePath() {return filePath;}
    public abstract String getDocumentType();
}
