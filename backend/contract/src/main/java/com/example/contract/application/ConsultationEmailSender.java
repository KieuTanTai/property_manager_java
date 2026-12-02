package com.example.contract.application;

public interface ConsultationEmailSender {

    String send(String senderEmail, String subject, String body);
}
