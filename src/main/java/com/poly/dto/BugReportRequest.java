package com.poly.dto;

public class BugReportRequest {
    private String email;
    private String subject;
    private String content;
    private String target_email; 


    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTarget_email() {
        return target_email;
    }

    public void setTarget_email(String target_email) {
        this.target_email = target_email;
    }
}
