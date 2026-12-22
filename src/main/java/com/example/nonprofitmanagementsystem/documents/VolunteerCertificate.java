package com.example.nonprofitmanagementsystem.documents;
import com.example.nonprofitmanagementsystem.user.Volunteer;
import java.time.LocalDate;

public class VolunteerCertificate extends Document {
    private Volunteer volunteer;
    private double totalHours;
    private LocalDate issueDate;

    public VolunteerCertificate(int documentId, Volunteer volunteer, double totalHours) {
        super(documentId);
        this.volunteer = volunteer;
        this.totalHours = totalHours;
        this.issueDate = LocalDate.now();
    }

    public Volunteer getVolunteer() {return volunteer;}

    public double getTotalHours() {return totalHours;}

    @Override
    protected boolean validateData() {
        return volunteer != null && totalHours > 0;
    }

    @Override
    protected String buildBody() {
        return "Volunteer Certificate\n"
                + "Volunteer: " + volunteer.getFullName() + "\n"
                + "Total hours: " + totalHours + "\n"
                + "Issue date: " + issueDate;
    }

    @Override
    public String getDocumentType() {return "VolunteerCertificate";}
}